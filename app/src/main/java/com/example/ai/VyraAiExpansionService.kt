package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AiAuditIssue
import com.example.model.AiTransitionDesign
import com.example.model.EffectsCatalog
import com.example.model.FootageAnalysisResult
import com.example.model.MediaAsset
import com.example.model.MusicIntelReport
import com.example.model.StyleProfile
import com.example.model.SubtitleCue
import com.example.model.VyraProject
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
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "VyraAiExpansion"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

/**
 * Advanced Gemini-backed capabilities via Firebase AI Logic (no API key needed):
 * - Bilingual (Romanian & English) project audit, critique & tech issue detection
 * - AI Reference-Based Editing plan generator combining Style DNA + user footage + music intel
 * - AI Transition Designer (editable transitions)
 * - AI Subtitle Translator
 * - AI Footage Intelligence (multimodal tagging & quality scoring)
 */
class VyraAiExpansionService {

    private val auditSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(),
            "summary" to Schema.string(),
            "issues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "severity" to Schema.enumeration(listOf("CRITICAL", "WARNING", "TIP")),
                        "title" to Schema.string(),
                        "detail" to Schema.string(),
                        "fixSuggestion" to Schema.string()
                    )
                )
            )
        )
    )

    private val transitionSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(),
            "category" to Schema.string(),
            "durationMs" to Schema.integer(),
            "easing" to Schema.string(),
            "effectIds" to Schema.array(items = Schema.string()),
            "description" to Schema.string(),
            "beatSynced" to Schema.boolean()
        )
    )

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "lines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "index" to Schema.integer(),
                        "translated" to Schema.string()
                    )
                )
            )
        )
    )

    private val footageSchema = Schema.obj(
        properties = mapOf(
            "qualityScore" to Schema.integer(),
            "motionLevel" to Schema.enumeration(listOf("Low", "Medium", "High")),
            "sceneCount" to Schema.integer(),
            "category" to Schema.string(),
            "subjectTags" to Schema.array(items = Schema.string()),
            "notes" to Schema.string()
        )
    )

    private val refEditSchema = Schema.obj(
        properties = mapOf(
            "assistantSummary" to Schema.string(),
            "styleTag" to Schema.string(),
            "commands" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "action" to Schema.enumeration(
                            listOf(
                                "ADD_TEXT", "ADD_SHAPE", "ADD_SOLID", "ADD_ADJUSTMENT",
                                "ADD_EFFECT", "APPLY_VELOCITY", "APPLY_CAMERA_SHAKE",
                                "SET_COLOR_GRADE", "SYNC_BEATS", "ADD_KEYFRAME_ZOOM",
                                "ADD_KEYFRAME_FADE", "ADD_3D_OBJECT"
                            )
                        ),
                        "targetLayerName" to Schema.string(),
                        "layerType" to Schema.string(),
                        "effectId" to Schema.string(),
                        "textContent" to Schema.string(),
                        "colorHex" to Schema.string(),
                        "startMs" to Schema.integer(),
                        "durationMs" to Schema.integer(),
                        "valueA" to Schema.double(),
                        "valueB" to Schema.double(),
                        "easing" to Schema.string(),
                        "note" to Schema.string()
                    ),
                    optionalProperties = listOf("layerType", "effectId", "textContent", "colorHex", "startMs", "durationMs", "valueA", "valueB", "easing")
                )
            )
        )
    )

    private fun buildModel(name: String, level: ThinkingLevel, schema: Schema, sys: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            systemInstruction = content { text(sys) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 6144
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private suspend fun runWithFailover(
        schema: Schema,
        sys: String,
        req: Content
    ): String {
        val primary = buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, schema, sys)
        val fallback = buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema, sys)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                val res = primary.generateContent(req)
                res.text.orEmpty()
            }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            fallback.generateContent(req).text.orEmpty()
        }
    }

    suspend fun auditProject(project: VyraProject, language: String = "en"): Result<Pair<String, List<AiAuditIssue>>> = runCatching {
        val comp = project.activeComposition
        val langNote = if (language == "ro") "Respond strictly in Romanian." else "Respond strictly in English."
        val sys = "You are VYRA AI Senior Editor & QC Specialist. Detect technical problems (missing media, silent audio, zero keyframes, abrupt cuts, missing color grade, duration imbalance) and creative opportunities. $langNote"
        val layerText = comp.layers.joinToString("\n") {
            "- ${it.name} [${it.type.name}] ${it.startMs}..${it.endMs}ms, fx=${it.effects.size}, kfs=${it.keyframes.size}, visible=${it.visible}"
        }
        val missing = project.mediaAssets.count { it.isMissing }
        val raw = runWithFailover(
            auditSchema, sys,
            content {
                text(
                    "Project: ${project.name} (${comp.width}x${comp.height} @ ${comp.fps}fps, ${comp.durationMs}ms)\n" +
                        "Missing media count: $missing, Beat markers: ${project.beatMarkersMs.size}\nLayers:\n$layerText"
                )
            }
        )
        val obj = JSONObject(raw)
        val score = obj.optInt("overallScore", 78)
        val summary = "Score $score/100 · ${obj.optString("summary", "")}"
        val arr = obj.optJSONArray("issues") ?: JSONArray()
        val issues = (0 until arr.length()).map { i ->
            val it = arr.getJSONObject(i)
            AiAuditIssue(
                severity = it.optString("severity", "TIP"),
                title = it.optString("title", "Suggestion"),
                detail = it.optString("detail", ""),
                fixSuggestion = it.optString("fixSuggestion", "")
            )
        }
        summary to issues
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun designTransition(
        prompt: String,
        bpm: Int,
        language: String = "en"
    ): Result<AiTransitionDesign> = runCatching {
        val langNote = if (language == "ro") "Write description in Romanian." else "Write description in English."
        val validFx = EffectsCatalog.allEffects.joinToString(", ") { it.id }
        val sys = "You are VYRA AI Transition Designer. Design one editable, beat-synced motion graphics transition using valid VYRA effectIds: $validFx. $langNote"
        val raw = runWithFailover(
            transitionSchema, sys,
            content { text("BPM: $bpm\nUser transition request: $prompt") }
        )
        val o = JSONObject(raw)
        val fxArr = o.optJSONArray("effectIds") ?: JSONArray()
        val validIds = (0 until fxArr.length()).map { fxArr.getString(it) }.filter { EffectsCatalog.findById(it) != null }
            .ifEmpty { listOf("directional_blur", "flash_hit") }
        AiTransitionDesign(
            name = o.optString("name", "AI Kinetic Wipe"),
            category = o.optString("category", "Motion"),
            durationMs = o.optLong("durationMs", 420L).coerceIn(150L, 1800L),
            easing = o.optString("easing", "BEZIER"),
            effectIds = validIds,
            description = o.optString("description", "Beat-synced kinetic transition."),
            beatSynced = o.optBoolean("beatSynced", true)
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun translateSubtitles(cues: List<SubtitleCue>, targetLang: String): Result<Map<Int, String>> = runCatching {
        val langName = if (targetLang == "ro") "Romanian" else "English"
        val sys = "You are a precise subtitle translator. Translate each cue concisely to $langName while preserving pacing and tone."
        val payload = cues.joinToString("\n") { "${it.index}: ${it.text}" }
        val raw = runWithFailover(translationSchema, sys, content { text(payload) })
        val arr = JSONObject(raw).optJSONArray("lines") ?: JSONArray()
        buildMap {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                put(o.optInt("index"), o.optString("translated"))
            }
        }
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun analyzeFootageFrame(asset: MediaAsset, frame: Bitmap?): Result<FootageAnalysisResult> = runCatching {
        val sys = "You are VYRA Footage Intelligence. Analyze the supplied video/image frame and metadata, returning quality score (0-100), motionLevel (Low/Medium/High), category, subjectTags, and concise notes."
        val req = content {
            frame?.let { image(it) }
            text("Asset: ${asset.name}, type=${asset.assetType.name}, res=${asset.width}x${asset.height}, dur=${asset.durationMs}ms")
        }
        val raw = runWithFailover(footageSchema, sys, req)
        val o = JSONObject(raw)
        val tagsArr = o.optJSONArray("subjectTags") ?: JSONArray()
        FootageAnalysisResult(
            assetId = asset.id,
            assetName = asset.name,
            qualityScore = o.optInt("qualityScore", 80).coerceIn(10, 100),
            motionLevel = o.optString("motionLevel", "Medium"),
            sceneCount = o.optInt("sceneCount", 1).coerceAtLeast(1),
            category = o.optString("category", asset.assetType.label),
            subjectTags = (0 until tagsArr.length()).map { tagsArr.getString(it) },
            bestMomentsMs = listOf(0L, (asset.durationMs / 2).coerceAtLeast(500L)),
            notes = o.optString("notes", "")
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun buildReferenceEditPlan(
        project: VyraProject,
        styleProfile: StyleProfile,
        musicIntel: MusicIntelReport?,
        notes: String,
        language: String = "en"
    ): Result<AiEditPlan> = runCatching {
        val validFx = EffectsCatalog.allEffects.joinToString(", ") { it.id }
        val langNote = if (language == "ro") "Write assistantSummary in Romanian." else "Write assistantSummary in English."
        val sys = "You are VYRA Reference-Based Editing Director. Reference Style DNA controls HOW the edit looks; User Footage controls WHAT appears; User Music controls BEAT TIMING. Valid effects: $validFx. $langNote"
        val musicText = musicIntel?.let {
            "User Music: ${it.sourceName}, BPM=${it.bpm}, drops=${it.dropsMs.take(6)}, beats=${it.beatsMs.take(12)}"
        } ?: "No analyzed audio yet; use project BPM ${styleProfile.bpmTarget}."
        val layersText = project.activeComposition.layers.joinToString("\n") { "- ${it.name} (${it.type.name})" }
        val raw = runWithFailover(
            refEditSchema, sys,
            content {
                text(
                    "Reference Style DNA: ${styleProfile.name}, transitions=${styleProfile.transitionStyle}, " +
                        "shake=${styleProfile.cameraShakeIntensity}, zoom=${styleProfile.zoomPunchScale}, " +
                        "effects=${styleProfile.effectIds.joinToString()}, grade=${styleProfile.colorGradeNotes}\n" +
                        "$musicText\nUser Footage Layers:\n$layersText\nExtra Direction: $notes"
                )
            }
        )
        val obj = JSONObject(raw)
        val arr = obj.optJSONArray("commands") ?: JSONArray()
        val cmds = (0 until arr.length()).map { i ->
            val c = arr.getJSONObject(i)
            AiEditCommand(
                action = c.optString("action", "ADD_EFFECT"),
                targetLayerName = c.optString("targetLayerName", "Hero Title"),
                layerType = c.optString("layerType", "ADJUSTMENT"),
                effectId = c.optString("effectId", "deep_glow"),
                textContent = c.optString("textContent", "VYRA"),
                colorHex = c.optString("colorHex", "#00E5FF"),
                startMs = c.optLong("startMs", 0L).coerceAtLeast(0L),
                durationMs = c.optLong("durationMs", 2500L).coerceAtLeast(300L),
                valueA = c.optDouble("valueA", 1.0).toFloat(),
                valueB = c.optDouble("valueB", 0.0).toFloat(),
                easing = c.optString("easing", "BEZIER"),
                note = c.optString("note", "")
            )
        }
        AiEditPlan(
            assistantSummary = obj.optString("assistantSummary", "Built editable reference-matched timeline plan."),
            styleTag = obj.optString("styleTag", styleProfile.name),
            commands = cmds
        )
    }.onFailure { if (it is CancellationException) throw it }
}
