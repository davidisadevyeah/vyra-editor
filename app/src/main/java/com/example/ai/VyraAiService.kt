package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.EasingCurve
import com.example.model.EffectsCatalog
import com.example.model.InterpolationType
import com.example.model.PanzoidCameraPreset
import com.example.model.PanzoidMaterialType
import com.example.model.PanzoidProject
import com.example.model.ReferenceAnalysisStatus
import com.example.model.StyleProfile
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
import java.util.UUID

private const val TAG = "VyraAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiEditPlan(
    val assistantSummary: String,
    val styleTag: String,
    val commands: List<AiEditCommand>
)

data class AiEditCommand(
    val action: String,
    val targetLayerName: String,
    val layerType: String,
    val effectId: String,
    val textContent: String,
    val colorHex: String,
    val startMs: Long,
    val durationMs: Long,
    val valueA: Float,
    val valueB: Float,
    val easing: String,
    val note: String
)

data class PanzoidAiEditPlan(
    val assistantSummary: String,
    val commands: List<PanzoidAiEditCommand>
)

data class PanzoidAiEditCommand(
    val action: String,
    val targetObjectName: String,
    val stringValue: String,
    val hexColor: String,
    val numericValue: Float,
    val boolValue: Boolean,
    val secondaryHex: String
)

/**
 * Live Gemini-backed VYRA AI & Style Lab service via Firebase AI Logic (no API key needed).
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with split-timeout failover to gemini-3.5-flash-lite (MINIMAL).
 */
class VyraAiService {

    private val editPlanSchema = Schema.obj(
        properties = mapOf(
            "assistantSummary" to Schema.string(description = "Concise explanation of the edits applied to the timeline."),
            "styleTag" to Schema.string(description = "Short style name or editing theme."),
            "commands" to Schema.array(
                description = "Concrete ordered editing commands to execute on the VYRA Studio project.",
                items = Schema.obj(
                    properties = mapOf(
                        "action" to Schema.enumeration(
                            listOf(
                                "ADD_TEXT", "ADD_SHAPE", "ADD_SOLID", "ADD_ADJUSTMENT",
                                "ADD_EFFECT", "APPLY_VELOCITY", "APPLY_CAMERA_SHAKE",
                                "SET_COLOR_GRADE", "SYNC_BEATS", "ADD_KEYFRAME_ZOOM",
                                "ADD_KEYFRAME_FADE", "ADD_3D_OBJECT", "MOVE_LAYER",
                                "TRIM_LAYER", "DELETE_LAYER"
                            )
                        ),
                        "targetLayerName" to Schema.string(description = "Target existing layer name or new layer label."),
                        "layerType" to Schema.string(description = "TEXT, SHAPE, SOLID, ADJUSTMENT, MODEL_3D, etc."),
                        "effectId" to Schema.string(description = "Effect ID from catalog such as deep_glow, camera_shake, rgb_split, radial_blur, directional_blur, flash_hit, motion_blur, chromatic_aberration, halation, film_glow, vignette, grain, vhs, glitch, color_correction, exposure, hue_saturation, lens_flare, light_leaks, saber, speed_ramp."),
                        "textContent" to Schema.string(description = "Text string when action is ADD_TEXT."),
                        "colorHex" to Schema.string(description = "Hex color such as #00E5FF, #8B5CF6, #EF4444."),
                        "startMs" to Schema.integer(description = "Layer or keyframe start time in milliseconds."),
                        "durationMs" to Schema.integer(description = "Duration in milliseconds."),
                        "valueA" to Schema.double(description = "Primary numeric parameter (scale, intensity, BPM, exposure, etc)."),
                        "valueB" to Schema.double(description = "Secondary numeric parameter (rotation, frequency, end value, etc)."),
                        "easing" to Schema.string(description = "BEZIER, LINEAR, EASE_IN_OUT, OVERSHOOT, or HOLD."),
                        "note" to Schema.string(description = "Brief reason for this edit command.")
                    ),
                    optionalProperties = listOf("layerType", "effectId", "textContent", "colorHex", "startMs", "durationMs", "valueA", "valueB", "easing")
                )
            )
        )
    )

    private val styleProfileSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Descriptive style profile name."),
            "subtitle" to Schema.string(description = "Short technical summary."),
            "category" to Schema.string(description = "Category like Kinetic Edit, Flow Edit, Funk Edit, Cinematic."),
            "bpmTarget" to Schema.integer(description = "Estimated BPM 80-180."),
            "cutIntervalMs" to Schema.integer(description = "Average cut duration in milliseconds."),
            "bezierX1" to Schema.double(description = "Velocity curve cubic bezier x1 0..1."),
            "bezierY1" to Schema.double(description = "Velocity curve cubic bezier y1 0..1."),
            "bezierX2" to Schema.double(description = "Velocity curve cubic bezier x2 0..1."),
            "bezierY2" to Schema.double(description = "Velocity curve cubic bezier y2 0..1."),
            "transitionStyle" to Schema.string(),
            "cameraShakeIntensity" to Schema.double(),
            "zoomPunchScale" to Schema.double(),
            "panBias" to Schema.string(),
            "motionBlurStrength" to Schema.double(),
            "colorGradeNotes" to Schema.string(),
            "exposureOffset" to Schema.double(),
            "contrastLevel" to Schema.double(),
            "saturationLevel" to Schema.double(),
            "glowStyle" to Schema.string(),
            "glowIntensity" to Schema.double(),
            "distortionStyle" to Schema.string(),
            "typographyStyle" to Schema.string(),
            "accentHex" to Schema.string(),
            "overlayNotes" to Schema.string(),
            "effectIds" to Schema.array(items = Schema.string(), description = "2 to 6 valid VYRA effect IDs.")
        )
    )

    private val editSystemInstruction = content {
        text(
            "You are VYRA AI, an expert motion graphics director inside VYRA Studio (an Android video editor inspired by After Effects and Alight Motion). " +
                "Translate the user's editing request into executable structured timeline commands that directly modify the real project JSON. " +
                "Always reference existing layer names when adding effects or keyframes to existing layers. " +
                "Use only valid VYRA effectIds: ${EffectsCatalog.allEffects.joinToString(", ") { it.id }}."
        )
    }

    private val styleSystemInstruction = content {
        text(
            "You are VYRA Style Lab's visual editing analyst. Inspect the ACTUAL provided reference images/video frames and telemetry carefully. " +
                "Infer distinct cut rhythm, color grading, glow/halation, transition energy, camera movement, and typography independently for each supplied reference. " +
                "Never generalize unrelated styles into one preset. Return valid VYRA effectIds only."
        )
    }

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        sysInst: Content,
        maxTokens: Int = 8192
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = sysInst,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryEditModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, editPlanSchema, editSystemInstruction)
    }
    private val fallbackEditModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, editPlanSchema, editSystemInstruction)
    }

    private val primaryStyleModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, styleProfileSchema, styleSystemInstruction)
    }
    private val fallbackStyleModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, styleProfileSchema, styleSystemInstruction)
    }

    private val editPanzoidSchema = Schema.obj(
        properties = mapOf(
            "assistantSummary" to Schema.string(description = "Brief summary of changes applied to the 3D Panzoid scene."),
            "commands" to Schema.array(
                description = "Concrete ordered mutations to apply directly to the editable Panzoid project JSON.",
                items = Schema.obj(
                    properties = mapOf(
                        "action" to Schema.enumeration(
                            listOf(
                                "SET_TEXT", "SET_MATERIAL", "SET_COLOR", "SET_EXTRUSION",
                                "SET_GLOW", "SET_SPIN_SPEED", "SET_CAMERA_PRESET",
                                "SET_TRANSPARENT_BG", "SET_PARTICLES", "SET_LIGHTING",
                                "SET_SCALE", "SET_ROTATION", "SET_FONT", "SET_BEVEL"
                            )
                        ),
                        "targetObjectName" to Schema.string(description = "Target object name or ALL."),
                        "stringValue" to Schema.string(description = "Text string, material type (CHROME/GOLD/GLASS/NEON/HOLOGRAPHIC/METALLIC/MATTE/EMISSIVE), camera preset (STATIC/ORBIT_SLOW/CINEMATIC_PUSH/WHIP_INTRO/DRIFT_TILT/PULSE_ZOOM), font (Space Grotesk/Inter/JetBrains Mono), or particle style (SPARKS/EMBERS/STARS/BOKEH)."),
                        "hexColor" to Schema.string(description = "Primary hex color like #3B82F6, #00E5FF, #F59E0B, #FFFFFF."),
                        "secondaryHex" to Schema.string(description = "Optional secondary/rim hex color."),
                        "numericValue" to Schema.double(description = "Numeric value (extrusion 0..32, glow 0..1.5, spinSpeedY deg/s, scale 0.3..2.5, rotation deg, lighting intensity 0.2..2.0)."),
                        "boolValue" to Schema.boolean(description = "Boolean toggle for transparent bg, particles enabled, or bevel.")
                    ),
                    optionalProperties = listOf("targetObjectName", "stringValue", "hexColor", "secondaryHex", "numericValue", "boolValue")
                )
            )
        )
    )

    private val panzoidSystemInstruction = content {
        text(
            "You are VYRA AI modifying an editable 3D Panzoid scene (text, materials, glow, extrusion, lighting, camera, particles, background transparency, animation spin/scale/rotation). " +
                "Translate the user's natural language request into exact structured commands that modify the real scene data directly. " +
                "Preserve existing animation timing/motion unless the user asks to change it. Use valid enum names for materials and camera presets."
        )
    }

    private val primaryPanzoidModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW, editPanzoidSchema, panzoidSystemInstruction)
    }
    private val fallbackPanzoidModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, editPanzoidSchema, panzoidSystemInstruction)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateEditPlan(
        prompt: String,
        project: VyraProject,
        activeStyle: StyleProfile?,
        attachedImages: List<Bitmap> = emptyList(),
        onPartialStatus: (String) -> Unit = {}
    ): Result<AiEditPlan> = runCatching {
        val comp = project.activeComposition
        val layerSummary = comp.layers.joinToString("\n") { l ->
            "- ${l.name} (${l.type.name}, ${l.startMs}ms..${l.endMs}ms, effects=${l.effects.joinToString { it.effectId }})"
        }
        val styleCtx = activeStyle?.let {
            "\nActive Style Profile: ${it.name} (BPM=${it.bpmTarget}, cuts=${it.cutIntervalMs}ms, shake=${it.cameraShakeIntensity}, zoom=${it.zoomPunchScale}, effects=${it.effectIds.joinToString()})"
        }.orEmpty()

        val reqContent = content {
            attachedImages.take(4).forEach { bmp -> image(bmp) }
            text(
                """
                Current Project: ${project.name} (${comp.width}x${comp.height} @ ${comp.fps}fps, duration ${comp.durationMs}ms)
                Existing Beat Markers (ms): ${project.beatMarkersMs.take(16).joinToString()}
                Layers:
                $layerSummary
                $styleCtx

                User Request:
                $prompt

                Return concrete executable editing commands to fulfill this request on the actual timeline.
                """.trimIndent()
            )
        }

        val jsonStr = runWithFallback(primaryEditModel, fallbackEditModel) { model ->
            onPartialStatus("Generating editing plan...")
            val buffer = StringBuilder()
            model.generateContentStream(reqContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialStatus("Building commands (${buffer.length} chars)...")
                }
            }
            buffer.toString()
        }

        if (jsonStr.isBlank()) error("VYRA AI returned an empty response.")
        parseEditPlan(jsonStr)
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "generateEditPlan failed", e)
    }

    suspend fun analyzeStyleReferences(
        profileName: String,
        roleNotes: String,
        telemetrySummary: String,
        frames: List<Bitmap>,
        referenceUrl: String = "",
        fromVideo: Boolean = true,
        onStatus: (String) -> Unit = {}
    ): Result<StyleProfile> = runCatching {
        val reqContent = content {
            frames.take(8).forEach { bmp -> image(bmp) }
            text(
                """
                Create a detailed, reusable VYRA Studio Style Profile named "$profileName".
                Reference assignments / instructions: $roleNotes
                Measured video telemetry: $telemetrySummary

                Inspect the actual supplied frames closely for color grading, contrast, highlights, glow, visual rhythm, distortion, typography, and motion energy.
                Do not invent details unsupported by the images/telemetry.
                """.trimIndent()
            )
        }

        val jsonStr = runWithFallback(primaryStyleModel, fallbackStyleModel) { model ->
            onStatus("Analyzing ${frames.size} reference frames...")
            val buffer = StringBuilder()
            model.generateContentStream(reqContent).collect { chunk ->
                chunk.text?.let {
                    buffer.append(it)
                    onStatus("Extracting motion & color profile (${buffer.length} chars)...")
                }
            }
            buffer.toString()
        }

        if (jsonStr.isBlank()) error("Style Lab returned an empty analysis.")
        parseStyleProfile(
            jsonStr = jsonStr,
            fallbackName = profileName,
            referenceUrl = referenceUrl,
            status = if (fromVideo) ReferenceAnalysisStatus.ANALYZED_FROM_LOCAL_VIDEO else ReferenceAnalysisStatus.ANALYZED_FROM_IMAGES
        )
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "analyzeStyleReferences failed", e)
    }

    suspend fun editPanzoidProject(
        prompt: String,
        project: PanzoidProject,
        onPartialStatus: (String) -> Unit = {}
    ): Result<PanzoidAiEditPlan> = runCatching {
        val objectsSummary = project.objects.joinToString("\n") { o ->
            "- ${o.name} (${o.type.name}): text=\"${o.text}\", font=${o.fontFamily}, material=${o.material.type.name}, color=${o.material.primaryColorHex}, extrude=${o.extrudeDepth}, glow=${o.material.glowIntensity}, spinY=${o.spinSpeedY}, scale=${o.scale}, rotY=${o.rotY}"
        }
        val reqContent = content {
            text(
                """
                Current Panzoid Scene: "${project.name}" (${project.width}x${project.height} @ ${project.fps}fps, duration ${project.durationMs}ms)
                Background: transparent=${project.background.transparent}, color=${project.background.colorHex}, gradientEnd=${project.background.gradientEndHex}
                Camera: preset=${project.camera.preset.name}, motionIntensity=${project.camera.motionIntensity}, posZ=${project.camera.posZ}
                Particles: enabled=${project.particles.enabled}, style=${project.particles.style}, color=${project.particles.colorHex}
                Lighting: keyIntensity=${project.lighting.keyLightIntensity}, rimColor=${project.lighting.rimLightColorHex}
                Objects:
                $objectsSummary

                User Request:
                $prompt

                Return structured edit commands modifying the actual 3D scene properties.
                """.trimIndent()
            )
        }

        val jsonStr = runWithFallback(primaryPanzoidModel, fallbackPanzoidModel) { model ->
            onPartialStatus("VYRA AI is updating 3D scene...")
            val buffer = StringBuilder()
            model.generateContentStream(reqContent).collect { chunk ->
                chunk.text?.let {
                    buffer.append(it)
                    onPartialStatus("Building 3D scene commands (${buffer.length} chars)...")
                }
            }
            buffer.toString()
        }

        if (jsonStr.isBlank()) error("VYRA AI returned an empty response for this 3D edit.")
        parsePanzoidEditPlan(jsonStr)
    }.onFailure { e ->
        if (e is CancellationException) throw e
        Log.e(TAG, "editPanzoidProject failed", e)
    }

    private fun parsePanzoidEditPlan(jsonStr: String): PanzoidAiEditPlan {
        val root = JSONObject(jsonStr)
        val summary = root.optString("assistantSummary", "Applied AI changes to 3D scene.")
        val arr = root.optJSONArray("commands") ?: JSONArray()
        val cmds = mutableListOf<PanzoidAiEditCommand>()
        for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            cmds.add(
                PanzoidAiEditCommand(
                    action = c.optString("action", "SET_COLOR"),
                    targetObjectName = c.optString("targetObjectName", "ALL"),
                    stringValue = c.optString("stringValue", ""),
                    hexColor = c.optString("hexColor", ""),
                    numericValue = c.optDouble("numericValue", Double.NaN).let { if (it.isNaN()) -9999f else it.toFloat() },
                    boolValue = c.optBoolean("boolValue", false),
                    secondaryHex = c.optString("secondaryHex", "")
                )
            )
        }
        return PanzoidAiEditPlan(summary, cmds)
    }

    private fun parseEditPlan(jsonStr: String): AiEditPlan {
        val obj = JSONObject(jsonStr)
        val summary = obj.optString("assistantSummary", "Applied AI edits to the timeline.")
        val styleTag = obj.optString("styleTag", "Custom AI Edit")
        val arr = obj.optJSONArray("commands") ?: JSONArray()
        val commands = mutableListOf<AiEditCommand>()
        for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            commands.add(
                AiEditCommand(
                    action = c.optString("action", "ADD_EFFECT"),
                    targetLayerName = c.optString("targetLayerName", "Hero Title"),
                    layerType = c.optString("layerType", "SHAPE"),
                    effectId = c.optString("effectId", "deep_glow"),
                    textContent = c.optString("textContent", "VYRA EDIT"),
                    colorHex = c.optString("colorHex", "#00E5FF"),
                    startMs = c.optLong("startMs", 0L).coerceAtLeast(0L),
                    durationMs = c.optLong("durationMs", 3000L).coerceAtLeast(300L),
                    valueA = c.optDouble("valueA", 1.0).toFloat(),
                    valueB = c.optDouble("valueB", 0.0).toFloat(),
                    easing = c.optString("easing", "BEZIER"),
                    note = c.optString("note", "")
                )
            )
        }
        return AiEditPlan(summary, styleTag, commands)
    }

    private fun parseStyleProfile(
        jsonStr: String,
        fallbackName: String,
        referenceUrl: String,
        status: ReferenceAnalysisStatus
    ): StyleProfile {
        val obj = JSONObject(jsonStr)
        val fxArr = obj.optJSONArray("effectIds") ?: JSONArray()
        val validIds = (0 until fxArr.length())
            .map { fxArr.getString(it) }
            .filter { EffectsCatalog.findById(it) != null }
            .ifEmpty { listOf("deep_glow", "motion_blur", "color_correction") }

        return StyleProfile(
            id = "style_${UUID.randomUUID().toString().take(8)}",
            name = obj.optString("name", fallbackName).ifBlank { fallbackName },
            subtitle = obj.optString("subtitle", "Analyzed by VYRA Style Lab"),
            category = obj.optString("category", "Custom Style"),
            referenceUrl = referenceUrl,
            analysisStatus = status,
            bpmTarget = obj.optInt("bpmTarget", 130).coerceIn(70, 190),
            cutIntervalMs = obj.optLong("cutIntervalMs", 450L).coerceIn(180L, 2500L),
            velocityCurve = EasingCurve(
                type = InterpolationType.BEZIER,
                x1 = obj.optDouble("bezierX1", 0.2).toFloat().coerceIn(0f, 1f),
                y1 = obj.optDouble("bezierY1", 0.9).toFloat().coerceIn(0f, 1f),
                x2 = obj.optDouble("bezierX2", 0.25).toFloat().coerceIn(0f, 1f),
                y2 = obj.optDouble("bezierY2", 1.0).toFloat().coerceIn(0f, 1f)
            ),
            transitionStyle = obj.optString("transitionStyle", "Zoom Punch + Directional Blur"),
            cameraShakeIntensity = obj.optDouble("cameraShakeIntensity", 0.45).toFloat().coerceIn(0f, 1.5f),
            zoomPunchScale = obj.optDouble("zoomPunchScale", 1.18).toFloat().coerceIn(1.0f, 1.6f),
            panBias = obj.optString("panBias", "Horizontal Whip"),
            motionBlurStrength = obj.optDouble("motionBlurStrength", 0.65).toFloat().coerceIn(0f, 1f),
            colorGradeNotes = obj.optString("colorGradeNotes", "High contrast dark shadows"),
            exposureOffset = obj.optDouble("exposureOffset", 0.1).toFloat().coerceIn(-1f, 1f),
            contrastLevel = obj.optDouble("contrastLevel", 1.2).toFloat().coerceIn(0.6f, 2f),
            saturationLevel = obj.optDouble("saturationLevel", 1.15).toFloat().coerceIn(0f, 2f),
            glowStyle = obj.optString("glowStyle", "Deep Glow"),
            glowIntensity = obj.optDouble("glowIntensity", 0.6).toFloat().coerceIn(0f, 1.5f),
            distortionStyle = obj.optString("distortionStyle", "Chromatic Aberration"),
            typographyStyle = obj.optString("typographyStyle", "Bold Kinetic Caps"),
            accentHex = obj.optString("accentHex", "#00E5FF"),
            overlayNotes = obj.optString("overlayNotes", "Drop flash hits & grain"),
            effectIds = validIds,
            isBuiltIn = false
        )
    }

    companion object {
        private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

        fun applyPanzoidAiPlan(project: PanzoidProject, plan: PanzoidAiEditPlan): PanzoidProject {
            var current = project
            for (cmd in plan.commands) {
                val targetAll = cmd.targetObjectName.isBlank() ||
                    cmd.targetObjectName.equals("ALL", ignoreCase = true) ||
                    current.objects.size <= 1
                val matchesTarget: (String) -> Boolean = { name ->
                    targetAll || name.equals(cmd.targetObjectName, ignoreCase = true) ||
                        name.contains(cmd.targetObjectName, ignoreCase = true)
                }

                current = when (cmd.action.uppercase()) {
                    "SET_TEXT" -> if (cmd.stringValue.isNotBlank()) {
                        current.copy(objects = current.objects.map { o ->
                            if (matchesTarget(o.name)) o.copy(text = cmd.stringValue) else o
                        })
                    } else current

                    "SET_MATERIAL" -> {
                        val matType = PanzoidMaterialType.entries.firstOrNull {
                            it.name.equals(cmd.stringValue, true) || cmd.stringValue.contains(it.name, true)
                        }
                        if (matType != null) {
                            current.copy(objects = current.objects.map { o ->
                                if (matchesTarget(o.name)) {
                                    o.copy(
                                        material = o.material.copy(
                                            type = matType,
                                            metalness = when (matType) {
                                                PanzoidMaterialType.CHROME, PanzoidMaterialType.GOLD -> 0.96f
                                                PanzoidMaterialType.MATTE -> 0.1f
                                                else -> o.material.metalness
                                            },
                                            reflectionStrength = when (matType) {
                                                PanzoidMaterialType.CHROME, PanzoidMaterialType.GLASS -> 0.94f
                                                PanzoidMaterialType.MATTE -> 0.2f
                                                else -> o.material.reflectionStrength
                                            }
                                        )
                                    )
                                } else o
                            })
                        } else current
                    }

                    "SET_COLOR" -> {
                        val validPrimary = cmd.hexColor.takeIf { HEX_REGEX.matches(it) }
                        val validSecondary = cmd.secondaryHex.takeIf { HEX_REGEX.matches(it) }
                        if (validPrimary != null || validSecondary != null) {
                            current.copy(
                                objects = current.objects.map { o ->
                                    if (matchesTarget(o.name)) {
                                        o.copy(
                                            material = o.material.copy(
                                                primaryColorHex = validPrimary ?: o.material.primaryColorHex,
                                                secondaryColorHex = validSecondary ?: o.material.secondaryColorHex
                                            )
                                        )
                                    } else o
                                },
                                lighting = current.lighting.copy(
                                    rimLightColorHex = validPrimary ?: current.lighting.rimLightColorHex
                                ),
                                particles = current.particles.copy(
                                    colorHex = validPrimary ?: current.particles.colorHex
                                )
                            )
                        } else current
                    }

                    "SET_EXTRUSION" -> if (cmd.numericValue > -9000f) {
                        current.copy(objects = current.objects.map { o ->
                            if (matchesTarget(o.name)) o.copy(extrudeDepth = cmd.numericValue.coerceIn(0f, 32f)) else o
                        })
                    } else current

                    "SET_GLOW" -> if (cmd.numericValue > -9000f) {
                        current.copy(objects = current.objects.map { o ->
                            if (matchesTarget(o.name)) o.copy(material = o.material.copy(glowIntensity = cmd.numericValue.coerceIn(0f, 1.5f))) else o
                        })
                    } else current

                    "SET_SPIN_SPEED" -> if (cmd.numericValue > -9000f) {
                        current.copy(objects = current.objects.map { o ->
                            if (matchesTarget(o.name)) o.copy(spinSpeedY = cmd.numericValue.coerceIn(-180f, 180f)) else o
                        })
                    } else current

                    "SET_CAMERA_PRESET" -> {
                        val preset = PanzoidCameraPreset.entries.firstOrNull {
                            it.name.equals(cmd.stringValue, true) || cmd.stringValue.contains(it.name, true)
                        } ?: PanzoidCameraPreset.CINEMATIC_PUSH
                        current.copy(
                            camera = current.camera.copy(
                                preset = preset,
                                motionIntensity = if (cmd.numericValue > -9000f) cmd.numericValue.coerceIn(0.1f, 1.5f) else current.camera.motionIntensity.coerceAtLeast(0.7f)
                            )
                        )
                    }

                    "SET_TRANSPARENT_BG" -> {
                        val isTransparent = cmd.boolValue
                        current.copy(
                            background = current.background.copy(
                                transparent = isTransparent,
                                vignetteAmount = if (isTransparent) 0f else current.background.vignetteAmount.coerceAtLeast(0.4f),
                                lensFlareIntensity = if (isTransparent) 0f else current.background.lensFlareIntensity
                            )
                        )
                    }

                    "SET_PARTICLES" -> current.copy(
                        particles = current.particles.copy(
                            enabled = cmd.boolValue,
                            style = cmd.stringValue.takeIf { it in listOf("SPARKS", "EMBERS", "STARS", "BOKEH") } ?: current.particles.style,
                            colorHex = cmd.hexColor.takeIf { HEX_REGEX.matches(it) } ?: current.particles.colorHex
                        )
                    )

                    "SET_LIGHTING" -> current.copy(
                        lighting = current.lighting.copy(
                            keyLightIntensity = if (cmd.numericValue > -9000f) cmd.numericValue.coerceIn(0.2f, 2.0f) else current.lighting.keyLightIntensity,
                            rimLightColorHex = cmd.hexColor.takeIf { HEX_REGEX.matches(it) } ?: current.lighting.rimLightColorHex,
                            floorReflection = if (cmd.boolValue) 0.7f else current.lighting.floorReflection
                        )
                    )

                    "SET_SCALE" -> if (cmd.numericValue > -9000f) {
                        current.copy(objects = current.objects.map { o ->
                            if (matchesTarget(o.name)) o.copy(scale = cmd.numericValue.coerceIn(0.3f, 2.5f)) else o
                        })
                    } else current

                    "SET_ROTATION" -> if (cmd.numericValue > -9000f) {
                        current.copy(objects = current.objects.map { o ->
                            if (matchesTarget(o.name)) o.copy(rotY = cmd.numericValue.coerceIn(-180f, 180f)) else o
                        })
                    } else current

                    "SET_FONT" -> if (cmd.stringValue.isNotBlank()) {
                        current.copy(objects = current.objects.map { o ->
                            if (matchesTarget(o.name)) o.copy(fontFamily = cmd.stringValue) else o
                        })
                    } else current

                    "SET_BEVEL" -> current.copy(objects = current.objects.map { o ->
                        if (matchesTarget(o.name)) o.copy(material = o.material.copy(bevelEnabled = cmd.boolValue)) else o
                    })

                    else -> current
                }
            }
            return current.copy(updatedAtMs = System.currentTimeMillis())
        }
    }
}
