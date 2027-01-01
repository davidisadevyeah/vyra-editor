package com.example.model

import com.squareup.moshi.JsonClass
import java.util.UUID

enum class LayerType(val label: String, val badge: String) {
    VIDEO("Video", "VID"),
    AUDIO("Audio", "AUD"),
    IMAGE("Image", "IMG"),
    TEXT("Text", "TXT"),
    SHAPE("Shape", "SHP"),
    SOLID("Solid", "SLD"),
    ADJUSTMENT("Adjustment", "ADJ"),
    NULL("Null", "NUL"),
    GROUP("Group", "GRP"),
    MODEL_3D("3D Model", "3D"),
    CAMERA("Camera", "CAM")
}

enum class InterpolationType(val label: String) {
    LINEAR("Linear"),
    BEZIER("Bézier"),
    HOLD("Hold"),
    EASE_IN("Ease In"),
    EASE_OUT("Ease Out"),
    EASE_IN_OUT("Ease In-Out"),
    OVERSHOOT("Overshoot"),
    BOUNCE("Bounce")
}

enum class BlendModeType(val label: String) {
    NORMAL("Normal"),
    ADD("Add"),
    SCREEN("Screen"),
    MULTIPLY("Multiply"),
    OVERLAY("Overlay"),
    DARKEN("Darken"),
    LIGHTEN("Lighten"),
    DIFFERENCE("Difference"),
    HARD_LIGHT("Hard Light")
}

enum class AnimatedProperty(val label: String) {
    POSITION_X("Position X"),
    POSITION_Y("Position Y"),
    POSITION_Z("Position Z"),
    SCALE_X("Scale X"),
    SCALE_Y("Scale Y"),
    ROTATION("Rotation"),
    ROTATION_X("Rotation X"),
    ROTATION_Y("Rotation Y"),
    OPACITY("Opacity"),
    ANCHOR_X("Anchor X"),
    ANCHOR_Y("Anchor Y"),
    SKEW_X("Skew X"),
    SKEW_Y("Skew Y"),
    BLUR("Blur"),
    VOLUME("Volume"),
    SPEED("Speed / Velocity")
}

enum class EffectCategory(val label: String) {
    BLUR_SHARPEN("Blur & Sharpen"),
    GLOW_LIGHTING("Glow & Lighting"),
    DISTORTION("Distortion"),
    COLOR("Color"),
    STYLIZATION("Stylization"),
    MOTION("Motion Effects")
}

enum class ReferenceAnalysisStatus(val label: String) {
    URL_ATTACHED_NEEDS_VIDEO("URL Linked · Upload Video to Analyze"),
    ANALYZING("Analyzing Frames..."),
    ANALYZED_FROM_LOCAL_VIDEO("Analyzed from Video"),
    ANALYZED_FROM_IMAGES("Analyzed from Images"),
    MANUAL_PROFILE("Editable Profile")
}

enum class ExtensionType(val label: String) {
    CUSTOM_EFFECT("Effect Pack"),
    SCRIPT("Workflow Script"),
    PANEL("Custom Panel"),
    ANIMATION_TOOL("Animation Tool"),
    PRESET_PACK("Preset Pack"),
    SHADER_CONFIG("Shader Config")
}

@JsonClass(generateAdapter = true)
data class EasingCurve(
    val type: InterpolationType = InterpolationType.BEZIER,
    val x1: Float = 0.25f,
    val y1: Float = 0.1f,
    val x2: Float = 0.25f,
    val y2: Float = 1.0f
)

@JsonClass(generateAdapter = true)
data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val property: AnimatedProperty,
    val timeMs: Long,
    val value: Float,
    val easing: EasingCurve = EasingCurve(),
    val spatialTangentX: Float = 0f,
    val spatialTangentY: Float = 0f
)

@JsonClass(generateAdapter = true)
data class Transform(
    val positionX: Float = 0f,     // Normalized offset from comp center (-1..1 or px-scaled)
    val positionY: Float = 0f,
    val positionZ: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f,
    val rotation: Float = 0f,      // Degrees
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val opacity: Float = 1f,       // 0..1
    val anchorX: Float = 0.5f,     // 0..1
    val anchorY: Float = 0.5f,
    val skewX: Float = 0f,
    val skewY: Float = 0f
)

@JsonClass(generateAdapter = true)
data class EffectParamValue(
    val key: String,
    val value: Float
)

@JsonClass(generateAdapter = true)
data class LayerEffect(
    val id: String = UUID.randomUUID().toString(),
    val effectId: String,
    val name: String,
    val category: EffectCategory,
    val enabled: Boolean = true,
    val params: List<EffectParamValue> = emptyList(),
    val paramKeyframes: List<EffectKeyframe> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EffectKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val paramKey: String,
    val timeMs: Long,
    val value: Float,
    val easing: EasingCurve = EasingCurve()
)

@JsonClass(generateAdapter = true)
data class MaskShape(
    val id: String = UUID.randomUUID().toString(),
    val shapeType: String = "RECT", // RECT, ELLIPSE, POLYGON
    val feather: Float = 0f,
    val expansion: Float = 0f,
    val inverted: Boolean = false,
    val enabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class TextProperties(
    val text: String = "VYRA STUDIO",
    val fontFamily: String = "Space Grotesk",
    val fontSizeSp: Float = 44f,
    val fontWeight: Int = 700,
    val letterSpacing: Float = 2f,
    val lineSpacing: Float = 1.15f,
    val alignment: String = "CENTER", // LEFT, CENTER, RIGHT
    val fillColorHex: String = "#FFFFFF",
    val gradientEndHex: String = "#00E5FF",
    val useGradient: Boolean = false,
    val strokeColorHex: String = "#00E5FF",
    val strokeWidth: Float = 0f,
    val shadowColorHex: String = "#000000",
    val shadowRadius: Float = 12f,
    val glowIntensity: Float = 0.35f,
    val extrudeDepth: Float = 0f,
    val animatorType: String = "NONE" // NONE, TYPEWRITER, CHAR_POP, WORD_SLIDE, REVEAL_UP, GLITCH_TEXT
)

@JsonClass(generateAdapter = true)
data class ShapeProperties(
    val shapeId: String = "geo_rounded_rect",
    val category: String = "Geometric",
    val fillColorHex: String = "#00E5FF",
    val fillGradientEndHex: String = "#8B5CF6",
    val useGradient: Boolean = true,
    val strokeColorHex: String = "#FFFFFF",
    val strokeWidth: Float = 2f,
    val cornerRadius: Float = 0.16f,
    val points: Int = 5,
    val innerRadiusRatio: Float = 0.5f,
    val widthRatio: Float = 0.42f,
    val heightRatio: Float = 0.25f,
    val controlPointsX: List<Float> = emptyList(),
    val controlPointsY: List<Float> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PuppetPin(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Pin",
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val restX: Float = 0.5f,
    val restY: Float = 0.5f,
    val stiffness: Float = 0.65f,
    val locked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PhysicsConfig(
    val enabled: Boolean = false,
    val mode: String = "SPRING", // SPRING, HAIR, TAIL, PUPPET
    val gravity: Float = 9.8f,
    val stiffness: Float = 180f,
    val damping: Float = 14f,
    val wind: Float = 0f,
    val bounceFactor: Float = 0.45f,
    val boneCount: Int = 5,
    val collisionEnabled: Boolean = true,
    val pins: List<PuppetPin> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Model3DProperties(
    val primitiveType: String = "CUBE", // CUBE, PYRAMID, TORUS, SPHERE, PRISM, EXTERNAL_GLB
    val assetUri: String? = null,
    val assetName: String? = null,
    val primaryColorHex: String = "#00E5FF",
    val metallic: Float = 0.7f,
    val roughness: Float = 0.25f,
    val wireframe: Boolean = false,
    val lightAzimuth: Float = 45f,
    val lightIntensity: Float = 1.0f,
    val ambientOcclusion: Float = 0.4f,
    val reflectionStrength: Float = 0.5f
)

@JsonClass(generateAdapter = true)
data class CameraProperties(
    val fovDegrees: Float = 52f,
    val focusDistance: Float = 500f,
    val aperture: Float = 2.8f,
    val depthOfFieldEnabled: Boolean = false,
    val shakeIntensity: Float = 0f,
    val shakeFrequency: Float = 12f
)

@JsonClass(generateAdapter = true)
data class AudioProperties(
    val volume: Float = 1f,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val speed: Float = 1f,
    val muted: Boolean = false,
    val eqLowDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqHighDb: Float = 0f,
    val reverbAmount: Float = 0f,
    val bpm: Float = 128f,
    val waveformSamples: List<Float> = emptyList(),
    val beatMarkersMs: List<Long> = emptyList()
)

@JsonClass(generateAdapter = true)
data class Layer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: LayerType,
    val startMs: Long = 0L,
    val durationMs: Long = 4000L,
    val sourceStartMs: Long = 0L,
    val trackIndex: Int = 0,
    val zOrder: Int = 0,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val solo: Boolean = false,
    val selected: Boolean = false,
    val parentId: String? = null,
    val nestedCompId: String? = null,
    val mediaAssetId: String? = null,
    val solidColorHex: String = "#151926",
    val blendMode: BlendModeType = BlendModeType.NORMAL,
    val transform: Transform = Transform(),
    val keyframes: List<Keyframe> = emptyList(),
    val effects: List<LayerEffect> = emptyList(),
    val masks: List<MaskShape> = emptyList(),
    val textProps: TextProperties? = null,
    val shapeProps: ShapeProperties? = null,
    val physics: PhysicsConfig? = null,
    val model3D: Model3DProperties? = null,
    val camera: CameraProperties? = null,
    val audio: AudioProperties? = null
) {
    val endMs: Long get() = startMs + durationMs
}

@JsonClass(generateAdapter = true)
data class MediaAsset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val uriString: String,
    val mimeType: String,
    val assetType: LayerType,
    val durationMs: Long = 5000L,
    val width: Int = 1080,
    val height: Int = 1920,
    val sizeBytes: Long = 0L,
    val isMissing: Boolean = false,
    val addedAtMs: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class Composition(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Main Comp",
    val width: Int = 1080,
    val height: Int = 1920,
    val fps: Int = 60,
    val durationMs: Long = 12000L,
    val backgroundColorHex: String = "#0A0B0E",
    val layers: List<Layer> = emptyList()
)

@JsonClass(generateAdapter = true)
data class VyraProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val activeCompId: String = "",
    val compositions: List<Composition> = emptyList(),
    val mediaAssets: List<MediaAsset> = emptyList(),
    val beatMarkersMs: List<Long> = emptyList(),
    val appliedStyleId: String? = null,
    val importedFrom: String? = null, // "ALIGHT_MOTION_XML", "AFTER_EFFECTS_JSON", "AFTER_EFFECTS_AEP", etc.
    val thumbnailColorHex: String = "#00E5FF"
) {
    val activeComposition: Composition
        get() = compositions.firstOrNull { it.id == activeCompId } ?: compositions.first()
}

@JsonClass(generateAdapter = true)
data class StyleProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val subtitle: String,
    val category: String,
    val referenceUrl: String = "",
    val drawableName: String = "",
    val analysisStatus: ReferenceAnalysisStatus = ReferenceAnalysisStatus.MANUAL_PROFILE,
    val bpmTarget: Int = 130,
    val cutIntervalMs: Long = 450L,
    val velocityCurve: EasingCurve = EasingCurve(InterpolationType.BEZIER, 0.16f, 1f, 0.3f, 1f),
    val transitionStyle: String = "Zoom Punch + Flash",
    val cameraShakeIntensity: Float = 0.4f,
    val zoomPunchScale: Float = 1.18f,
    val panBias: String = "Horizontal Whip",
    val motionBlurStrength: Float = 0.6f,
    val colorGradeNotes: String = "High contrast obsidian shadows with cyan highlights",
    val exposureOffset: Float = 0.15f,
    val contrastLevel: Float = 1.25f,
    val saturationLevel: Float = 1.15f,
    val glowStyle: String = "Deep Glow",
    val glowIntensity: Float = 0.65f,
    val distortionStyle: String = "Chromatic Aberration + Wave Warp",
    val typographyStyle: String = "Bold Condensed Kinetic Caps",
    val accentHex: String = "#00E5FF",
    val overlayNotes: String = "Subtle grain + light streak hits on drops",
    val effectIds: List<String> = emptyList(),
    val keyframePresetJson: String = "",
    val isBuiltIn: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class VyraPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: String, // Effect, Animation, Transition, Text, Template
    val description: String,
    val author: String = "VYRA Studio",
    val isCommunity: Boolean = false,
    val isFavorite: Boolean = false,
    val accentHex: String = "#00E5FF",
    val effectIds: List<String> = emptyList(),
    val easingCurve: EasingCurve = EasingCurve(),
    val sampleText: String? = null
)

@JsonClass(generateAdapter = true)
data class VyraExtension(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val version: String,
    val author: String,
    val type: ExtensionType,
    val description: String,
    val compatibilityNote: String,
    val enabled: Boolean = true,
    val installedAtMs: Long = System.currentTimeMillis(),
    val manifestJson: String = "{}"
)

@JsonClass(generateAdapter = true)
data class AiActivityItem(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val prompt: String,
    val summary: String,
    val commandCount: Int,
    val status: String = "APPLIED", // APPLIED, ACCEPTED, REJECTED
    val beforeSnapshotJson: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

data class ImportCompatibilityReport(
    val sourceFormat: String,
    val fileName: String,
    val importedLayersCount: Int,
    val importedKeyframesCount: Int,
    val importedEffectsCount: Int,
    val importedFeatures: List<String>,
    val unsupportedEffects: List<String>,
    val missingMedia: List<String>,
    val warnings: List<String>,
    val alternatives: Map<String, String>
)
