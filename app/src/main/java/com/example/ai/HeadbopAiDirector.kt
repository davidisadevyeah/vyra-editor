package com.example.ai

import android.util.Log
import com.example.model.HeadbopCategory
import com.example.model.HeadbopClipMoment
import com.example.model.HeadbopConfig
import com.example.model.HeadbopPreset
import com.example.model.HeadbopPresetsCatalog
import com.example.model.HeadbopZoomPattern
import com.example.model.MusicIntelReport
import com.example.model.StyleProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "HeadbopAiDirector"
private const val PRIMARY_TIMEOUT_MS = 20_000L
private const val FALLBACK_TIMEOUT_MS = 30_000L

data class HeadbopAiDirection(
    val presetId: String,
    val recommendedIntensity: Float,
    val recommendedSmoothness: Float,
    val recommendedMovement: Float,
    val typographyHook: String,
    val bassSyncOnly: Boolean,
    val rationale: String
)

/**
 * Gemini-backed creative director for AUTO HEADBOP via Firebase AI Logic (no API key needed).
 * Chooses optimal preset, motion intensity, bass sync strategy, and viral hook text from real
 * audio telemetry, clip motion analysis, and optional Style Lab reference profile.
 */
class HeadbopAiDirector {

    private val schema = Schema.obj(
        properties = mapOf(
            "category" to Schema.enumeration(HeadbopCategory.entries.map { it.name }),
            "zoomPattern" to Schema.enumeration(HeadbopZoomPattern.entries.map { it.name }),
            "intensity" to Schema.double(description = "0.25 to 1.35"),
            "smoothness" to Schema.double(description = "0.15 to 0.95"),
            "movementScale" to Schema.double(description = "0.3 to 1.35"),
            "bassSyncOnly" to Schema.boolean(),
            "typographyHook" to Schema.string(description = "1 to 2 word punchy viral title hook."),
            "rationale" to Schema.string(description = "Brief 1-sentence creative editing explanation.")
        )
    )

    private val systemInst = content {
        text(
            "You are VYRA Headbop Director, a viral short-form editor expert in Phonk, Brazilian Funk, Velocity, and Cinematic beat-sync edits. " +
                "Inspect the real BPM, drop count, kick density, clip motion energy, and optional reference style to pick the most exciting headbop choreography."
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemInst,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private suspend fun runWithFailover(req: Content): String {
        val primary = buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
        val fallback = buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { primary.generateContent(req).text.orEmpty() }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary timeout -> fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val transient = e is RequestTimeoutException || e is QuotaExceededException ||
                (e is ServerException && ("429" in e.message.orEmpty() || "503" in e.message.orEmpty() || "unavailable" in e.message.orEmpty().lowercase()))
            if (!transient) throw e
            Log.w(TAG, "Primary transient -> fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { fallback.generateContent(req).text.orEmpty() }
    }

    suspend fun directHeadbop(
        music: MusicIntelReport,
        clips: List<HeadbopClipMoment>,
        referenceStyle: StyleProfile?,
        availablePresets: List<HeadbopPreset>
    ): Result<HeadbopAiDirection> = runCatching {
        val avgMotion = if (clips.isNotEmpty()) clips.map { it.motionEnergy }.average() else 0.5
        val clipSummary = clips.take(8).joinToString("; ") { "${it.assetName} (${it.tag}, score=${it.visualScore})" }
        val refText = referenceStyle?.let {
            "Reference Style: ${it.name}, category=${it.category}, shake=${it.cameraShakeIntensity}, zoom=${it.zoomPunchScale}, effects=${it.effectIds.joinToString()}"
        } ?: "No reference style locked; choose best auto match."

        val req = content {
            text(
                """
                Music: ${music.sourceName}, BPM=${music.bpm}, beats=${music.beatsMs.size}, kicks=${music.kicksMs.size}, snares=${music.snaresMs.size}, drops=${music.dropsMs.size}, avgRms=${"%.2f".format(music.averageRms)}
                Clips (${clips.size}): $clipSummary (avgMotion=${"%.2f".format(avgMotion)})
                $refText
                Choose the strongest viral headbop preset direction.
                """.trimIndent()
            )
        }

        val raw = runWithFailover(req)
        val obj = JSONObject(raw)
        val catName = obj.optString("category", "SMOOTH")
        val cat = HeadbopCategory.entries.firstOrNull { it.name.equals(catName, true) } ?: HeadbopCategory.SMOOTH
        val match = availablePresets.firstOrNull { it.category == cat }
            ?: HeadbopPresetsCatalog.builtInPresets.firstOrNull { it.category == cat }
            ?: availablePresets.first()

        HeadbopAiDirection(
            presetId = match.id,
            recommendedIntensity = obj.optDouble("intensity", 0.78).toFloat().coerceIn(0.25f, 1.4f),
            recommendedSmoothness = obj.optDouble("smoothness", 0.5).toFloat().coerceIn(0.15f, 0.95f),
            recommendedMovement = obj.optDouble("movementScale", 0.85).toFloat().coerceIn(0.25f, 1.4f),
            typographyHook = obj.optString("typographyHook", "DROP").take(18).ifBlank { "DROP" },
            bassSyncOnly = obj.optBoolean("bassSyncOnly", false),
            rationale = obj.optString("rationale", "Matched preset energy to ${music.bpm} BPM beat structure.")
        )
    }.onFailure { if (it is CancellationException) throw it }
}
