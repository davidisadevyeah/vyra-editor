package com.example.importers

import android.util.Xml
import com.example.model.AnimatedProperty
import com.example.model.BlendModeType
import com.example.model.Composition
import com.example.model.EasingCurve
import com.example.model.EffectParamValue
import com.example.model.EffectsCatalog
import com.example.model.ImportCompatibilityReport
import com.example.model.InterpolationType
import com.example.model.Keyframe
import com.example.model.Layer
import com.example.model.LayerEffect
import com.example.model.LayerType
import com.example.model.MaskShape
import com.example.model.MediaAsset
import com.example.model.ShapeProperties
import com.example.model.TextProperties
import com.example.model.Transform
import com.example.model.VyraProject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.UUID

data class XmlImportResult(
    val project: VyraProject,
    val report: ImportCompatibilityReport
)

/**
 * Genuine Alight Motion XML project parser & reconstructor.
 * Parses scenes, layers, transforms, keyframes, cubic Bézier easing curves,
 * effects, masks, shapes, parenting, and media references into an editable VyraProject.
 */
object AlightMotionXmlImporter {

    private val effectMap = mapOf(
        "com.alightcreative.effects.gaussianblur" to "gaussian_blur",
        "com.alightcreative.effects.motionblur" to "motion_blur",
        "com.alightcreative.effects.zoomblur" to "radial_blur",
        "com.alightcreative.effects.directionalblur" to "directional_blur",
        "com.alightcreative.effects.glow" to "deep_glow",
        "com.alightcreative.effects.swing" to "wave_warp",
        "com.alightcreative.effects.oscillate" to "camera_shake",
        "com.alightcreative.effects.tiles" to "warp",
        "com.alightcreative.effects.turbdisplace" to "turbulent_displace",
        "com.alightcreative.effects.wavewarp" to "wave_warp",
        "com.alightcreative.effects.exposure" to "exposure",
        "com.alightcreative.effects.hueshift" to "hue_saturation",
        "com.alightcreative.effects.rgbsplit" to "rgb_split",
        "com.alightcreative.effects.chromakey" to "color_correction",
        "com.alightcreative.effects.pinchbulge" to "fisheye",
        "com.alightcreative.effects.vignette" to "vignette",
        "com.alightcreative.effects.sharpen" to "sharpen",
        "com.alightcreative.effects.noise" to "noise",
        "com.alightcreative.effects.lensblur" to "lens_blur",
        "com.alightcreative.effects.glitch" to "glitch"
    )

    fun parse(xmlContent: String, fileName: String = "imported.xml"): XmlImportResult {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xmlContent))

        var sceneTitle = fileName.removeSuffix(".xml")
        var width = 1080
        var height = 1920
        var fps = 60
        var totalTimeMs = 10000L
        var bgHex = "#0A0B0E"

        val layers = mutableListOf<Layer>()
        val mediaAssets = mutableListOf<MediaAsset>()
        val importedFeatures = mutableSetOf<String>()
        val unsupportedEffects = mutableSetOf<String>()
        val missingMedia = mutableSetOf<String>()
        val warnings = mutableListOf<String>()
        val alternatives = mutableMapOf<String, String>()

        var currentLayerId: String? = null
        var currentLayerName = "Layer"
        var currentLayerType = LayerType.SHAPE
        var currentStartMs = 0L
        var currentEndMs = 4000L
        var currentParentId: String? = null
        var currentTransform = Transform()
        var currentText: TextProperties? = null
        var currentShape: ShapeProperties? = null
        var currentMediaUri: String? = null
        var currentBlend = BlendModeType.NORMAL
        val currentKeyframes = mutableListOf<Keyframe>()
        val currentEffects = mutableListOf<LayerEffect>()
        val currentMasks = mutableListOf<MaskShape>()

        var currentProp: AnimatedProperty? = null
        var currentEffectId: String? = null
        var currentEffectParams = mutableListOf<EffectParamValue>()
        var inLayer = false
        var textAccumulator = StringBuilder()
        var readingTextTag = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (val tag = parser.name.lowercase()) {
                        "scene" -> {
                            parser.getAttributeValue(null, "title")?.takeIf { it.isNotBlank() }?.let { sceneTitle = it }
                            parser.getAttributeValue(null, "width")?.toIntOrNull()?.let { width = it.coerceIn(240, 4096) }
                            parser.getAttributeValue(null, "height")?.toIntOrNull()?.let { height = it.coerceIn(240, 4096) }
                            parser.getAttributeValue(null, "fps")?.toIntOrNull()?.let { fps = it.coerceIn(12, 120) }
                            parser.getAttributeValue(null, "totaltime")?.toLongOrNull()?.let { totalTimeMs = it.coerceAtLeast(1000L) }
                            parser.getAttributeValue(null, "bgcolor")?.let { bgHex = normalizeHex(it, "#0A0B0E") }
                            importedFeatures.add("Composition settings (${width}×${height} @ ${fps}fps)")
                        }
                        "shape", "text", "image", "media", "video", "audio", "nullobj", "camera", "embedscene" -> {
                            inLayer = true
                            currentLayerId = parser.getAttributeValue(null, "id") ?: UUID.randomUUID().toString()
                            currentLayerName = parser.getAttributeValue(null, "label")?.takeIf { it.isNotBlank() }
                                ?: "${tag.replaceFirstChar { it.uppercase() }} ${layers.size + 1}"
                            currentStartMs = parser.getAttributeValue(null, "startTime")?.toLongOrNull() ?: 0L
                            currentEndMs = parser.getAttributeValue(null, "endTime")?.toLongOrNull() ?: (currentStartMs + 4000L)
                            currentParentId = parser.getAttributeValue(null, "parent")?.takeIf { it.isNotBlank() }
                            currentMediaUri = parser.getAttributeValue(null, "src")
                            currentBlend = when (parser.getAttributeValue(null, "blending")?.lowercase()) {
                                "add", "linear-dodge" -> BlendModeType.ADD
                                "screen" -> BlendModeType.SCREEN
                                "multiply" -> BlendModeType.MULTIPLY
                                "overlay" -> BlendModeType.OVERLAY
                                else -> BlendModeType.NORMAL
                            }
                            currentTransform = Transform()
                            currentKeyframes.clear()
                            currentEffects.clear()
                            currentMasks.clear()
                            currentText = null
                            currentShape = null

                            currentLayerType = when (tag) {
                                "text" -> {
                                    val size = parser.getAttributeValue(null, "size")?.toFloatOrNull() ?: 38f
                                    currentText = TextProperties(text = "Imported Text", fontSizeSp = size.coerceIn(12f, 120f))
                                    importedFeatures.add("Text layers")
                                    LayerType.TEXT
                                }
                                "image" -> LayerType.IMAGE
                                "video" -> LayerType.VIDEO
                                "media" -> {
                                    val isVid = currentMediaUri?.contains("mp4", true) == true || currentMediaUri?.contains("video", true) == true
                                    if (isVid) LayerType.VIDEO else LayerType.IMAGE
                                }
                                "audio" -> LayerType.AUDIO
                                "nullobj" -> {
                                    importedFeatures.add("Null parent objects")
                                    LayerType.NULL
                                }
                                "camera" -> {
                                    importedFeatures.add("Camera layers")
                                    LayerType.CAMERA
                                }
                                "embedscene" -> {
                                    importedFeatures.add("Nested compositions")
                                    LayerType.GROUP
                                }
                                else -> {
                                    val sType = parser.getAttributeValue(null, "s")?.lowercase() ?: "rect"
                                    val shapeId = when {
                                        sType.contains("circle") -> "geo_2"
                                        sType.contains("star") -> "star_0"
                                        sType.contains("heart") -> "hrt_0"
                                        sType.contains("triangle") -> "geo_6"
                                        else -> "geo_1"
                                    }
                                    currentShape = ShapeProperties(shapeId = shapeId, fillColorHex = "#00E5FF")
                                    importedFeatures.add("Vector shapes")
                                    LayerType.SHAPE
                                }
                            }
                            if (currentParentId != null) importedFeatures.add("Layer parenting")
                            if (currentLayerType == LayerType.VIDEO || currentLayerType == LayerType.IMAGE || currentLayerType == LayerType.AUDIO) {
                                val srcName = currentMediaUri ?: "${currentLayerName}.media"
                                val missing = currentMediaUri.isNullOrBlank() || !srcName.startsWith("content://")
                                if (missing) missingMedia.add(srcName)
                                mediaAssets.add(
                                    MediaAsset(
                                        id = "media_${currentLayerId}",
                                        name = srcName.substringAfterLast('/').ifBlank { currentLayerName },
                                        uriString = currentMediaUri.orEmpty(),
                                        mimeType = if (currentLayerType == LayerType.VIDEO) "video/mp4" else "image/*",
                                        assetType = currentLayerType,
                                        durationMs = (currentEndMs - currentStartMs).coerceAtLeast(1000L),
                                        isMissing = missing
                                    )
                                )
                            }
                        }
                        "content" -> {
                            readingTextTag = true
                            textAccumulator.clear()
                        }
                        "location" -> {
                            currentProp = AnimatedProperty.POSITION_X
                            val v = parser.getAttributeValue(null, "value")
                            parsePair(v)?.let { (x, y) ->
                                currentTransform = currentTransform.copy(
                                    positionX = (x - width / 2f) / width.toFloat(),
                                    positionY = (y - height / 2f) / height.toFloat()
                                )
                            }
                        }
                        "scale" -> {
                            currentProp = AnimatedProperty.SCALE_X
                            val v = parser.getAttributeValue(null, "value")
                            parsePair(v)?.let { (sx, sy) ->
                                currentTransform = currentTransform.copy(scaleX = sx, scaleY = sy)
                            } ?: v?.toFloatOrNull()?.let { s ->
                                currentTransform = currentTransform.copy(scaleX = s, scaleY = s)
                            }
                        }
                        "rotation" -> {
                            currentProp = AnimatedProperty.ROTATION
                            parser.getAttributeValue(null, "value")?.toFloatOrNull()?.let { r ->
                                currentTransform = currentTransform.copy(rotation = r)
                            }
                        }
                        "opacity" -> {
                            currentProp = AnimatedProperty.OPACITY
                            parser.getAttributeValue(null, "value")?.toFloatOrNull()?.let { o ->
                                currentTransform = currentTransform.copy(opacity = o.coerceIn(0f, 1f))
                            }
                        }
                        "skew" -> {
                            currentProp = AnimatedProperty.SKEW_X
                            parser.getAttributeValue(null, "value")?.toFloatOrNull()?.let { sk ->
                                currentTransform = currentTransform.copy(skewX = sk)
                            }
                        }
                        "kf" -> {
                            val tNorm = parser.getAttributeValue(null, "t")?.toFloatOrNull() ?: 0f
                            val absTime = currentStartMs + (tNorm * (currentEndMs - currentStartMs)).toLong()
                            val vStr = parser.getAttributeValue(null, "v")
                            val easingStr = parser.getAttributeValue(null, "e")
                            val easing = parseAmEasing(easingStr)
                            if (easingStr != null) importedFeatures.add("Cubic Bézier easing curves")
                            val prop = currentProp
                            if (prop != null && vStr != null) {
                                val pair = parsePair(vStr)
                                if (prop == AnimatedProperty.POSITION_X && pair != null) {
                                    currentKeyframes.add(Keyframe(property = AnimatedProperty.POSITION_X, timeMs = absTime, value = (pair.first - width / 2f) / width, easing = easing))
                                    currentKeyframes.add(Keyframe(property = AnimatedProperty.POSITION_Y, timeMs = absTime, value = (pair.second - height / 2f) / height, easing = easing))
                                } else if (prop == AnimatedProperty.SCALE_X && pair != null) {
                                    currentKeyframes.add(Keyframe(property = AnimatedProperty.SCALE_X, timeMs = absTime, value = pair.first, easing = easing))
                                    currentKeyframes.add(Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = absTime, value = pair.second, easing = easing))
                                } else {
                                    vStr.toFloatOrNull()?.let { fv ->
                                        currentKeyframes.add(Keyframe(property = prop, timeMs = absTime, value = fv, easing = easing))
                                    }
                                }
                                importedFeatures.add("Keyframes")
                            }
                        }
                        "effect" -> {
                            currentEffectId = parser.getAttributeValue(null, "id")
                            currentEffectParams.clear()
                        }
                        "property" -> {
                            val name = parser.getAttributeValue(null, "name")
                            val valStr = parser.getAttributeValue(null, "value")
                            if (name != null && valStr != null) {
                                valStr.toFloatOrNull()?.let { fv ->
                                    currentEffectParams.add(EffectParamValue(name, fv))
                                }
                            }
                        }
                        "mask" -> {
                            currentMasks.add(MaskShape(shapeType = "RECT"))
                            importedFeatures.add("Masks")
                        }
                        "fill" -> {
                            parser.getAttributeValue(null, "color")?.let { col ->
                                val hex = normalizeHex(col, "#00E5FF")
                                currentShape = currentShape?.copy(fillColorHex = hex, useGradient = false)
                                currentText = currentText?.copy(fillColorHex = hex, useGradient = false)
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (readingTextTag) textAccumulator.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.lowercase()
                    when (tag) {
                        "content" -> {
                            readingTextTag = false
                            val str = textAccumulator.toString().trim()
                            if (str.isNotEmpty()) {
                                currentText = (currentText ?: TextProperties()).copy(text = str)
                            }
                        }
                        "effect" -> {
                            val rawId = currentEffectId
                            if (rawId != null) {
                                val mapped = effectMap[rawId.lowercase()]
                                    ?: effectMap.entries.firstOrNull { rawId.contains(it.key.substringAfterLast('.'), true) }?.value
                                if (mapped != null) {
                                    EffectsCatalog.createLayerEffect(mapped)?.let { base ->
                                        val merged = base.copy(
                                            params = base.params.map { p ->
                                                currentEffectParams.firstOrNull { it.key.equals(p.key, true) } ?: p
                                            }
                                        )
                                        currentEffects.add(merged)
                                        importedFeatures.add("Effect: ${base.name}")
                                    }
                                } else {
                                    val cleanName = rawId.substringAfterLast('.')
                                    unsupportedEffects.add(cleanName)
                                    alternatives[cleanName] = suggestAlternative(cleanName)
                                }
                            }
                            currentEffectId = null
                        }
                        "shape", "text", "image", "media", "video", "audio", "nullobj", "camera", "embedscene" -> {
                            if (inLayer) {
                                val dur = (currentEndMs - currentStartMs).coerceAtLeast(300L)
                                layers.add(
                                    Layer(
                                        id = currentLayerId ?: UUID.randomUUID().toString(),
                                        name = currentLayerName,
                                        type = currentLayerType,
                                        startMs = currentStartMs.coerceAtLeast(0L),
                                        durationMs = dur,
                                        trackIndex = layers.size,
                                        zOrder = layers.size,
                                        parentId = currentParentId,
                                        mediaAssetId = if (currentLayerType in setOf(LayerType.VIDEO, LayerType.IMAGE, LayerType.AUDIO)) "media_${currentLayerId}" else null,
                                        blendMode = currentBlend,
                                        transform = currentTransform,
                                        keyframes = currentKeyframes.toList(),
                                        effects = currentEffects.toList(),
                                        masks = currentMasks.toList(),
                                        textProps = currentText,
                                        shapeProps = currentShape
                                    )
                                )
                                inLayer = false
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }

        if (layers.isEmpty()) {
            warnings.add("No Alight Motion layer tags were recognized; created an empty editable composition matching file metadata.")
        }
        if (missingMedia.isNotEmpty()) {
            warnings.add("${missingMedia.size} media reference(s) require relinking in the Media tab.")
        }

        val compId = UUID.randomUUID().toString()
        val comp = Composition(
            id = compId,
            name = sceneTitle,
            width = width,
            height = height,
            fps = fps,
            durationMs = maxOf(totalTimeMs, layers.maxOfOrNull { it.endMs } ?: 4000L),
            backgroundColorHex = bgHex,
            layers = layers
        )
        val project = VyraProject(
            id = UUID.randomUUID().toString(),
            name = sceneTitle,
            description = "Imported from Alight Motion XML ($fileName)",
            activeCompId = compId,
            compositions = listOf(comp),
            mediaAssets = mediaAssets,
            importedFrom = "ALIGHT_MOTION_XML",
            thumbnailColorHex = "#8B5CF6"
        )
        val report = ImportCompatibilityReport(
            sourceFormat = "Alight Motion XML",
            fileName = fileName,
            importedLayersCount = layers.size,
            importedKeyframesCount = layers.sumOf { it.keyframes.size },
            importedEffectsCount = layers.sumOf { it.effects.size },
            importedFeatures = importedFeatures.toList(),
            unsupportedEffects = unsupportedEffects.toList(),
            missingMedia = missingMedia.toList(),
            warnings = warnings,
            alternatives = alternatives
        )
        return XmlImportResult(project, report)
    }

    private fun parsePair(raw: String?): Pair<Float, Float>? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(',', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 2) return null
        val x = parts[0].toFloatOrNull() ?: return null
        val y = parts[1].toFloatOrNull() ?: return null
        return x to y
    }

    private fun parseAmEasing(raw: String?): EasingCurve {
        if (raw.isNullOrBlank()) return EasingCurve()
        val lower = raw.lowercase()
        return when {
            lower.contains("cubicbezier") -> {
                val nums = Regex("-?\\d*\\.?\\d+").findAll(raw).mapNotNull { it.value.toFloatOrNull() }.toList()
                if (nums.size >= 4) {
                    EasingCurve(InterpolationType.BEZIER, nums[0], nums[1], nums[2], nums[3])
                } else EasingCurve(InterpolationType.BEZIER)
            }
            lower.contains("hold") || lower.contains("step") -> EasingCurve(InterpolationType.HOLD)
            lower.contains("bounce") -> EasingCurve(InterpolationType.BOUNCE)
            else -> EasingCurve(InterpolationType.LINEAR)
        }
    }

    private fun normalizeHex(raw: String, fallback: String): String {
        val clean = raw.trim().removePrefix("#")
        return when (clean.length) {
            6 -> "#$clean"
            8 -> "#${clean.substring(2)}" // Drop ARGB alpha for base color
            else -> fallback
        }
    }

    private fun suggestAlternative(name: String): String = when {
        name.contains("blur", true) -> "Directional Blur / Radial Blur"
        name.contains("shake", true) || name.contains("osc", true) -> "Camera Shake"
        name.contains("glow", true) || name.contains("ray", true) -> "Deep Glow / Light Rays"
        name.contains("warp", true) || name.contains("disp", true) -> "Wave Warp / Turbulent Displace"
        name.contains("color", true) || name.contains("lut", true) -> "Color Correction / LUT Grade"
        else -> "Adjustment Layer + Custom Effect Stack"
    }
}
