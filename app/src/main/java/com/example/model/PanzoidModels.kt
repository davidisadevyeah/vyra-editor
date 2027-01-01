package com.example.model

import com.squareup.moshi.JsonClass
import java.util.UUID

enum class PanzoidMaterialType(val label: String) {
    CHROME("Chrome"),
    GOLD("Gold"),
    GLASS("Glass"),
    NEON("Neon Glow"),
    HOLOGRAPHIC("Holographic"),
    METALLIC("Metallic"),
    MATTE("Matte"),
    EMISSIVE("Emissive")
}

enum class PanzoidObjectType(val label: String) {
    TEXT_3D("3D Text"),
    LOGO_3D("3D Logo"),
    SHAPE_3D("3D Shape"),
    PARTICLE_SYSTEM("Particles"),
    WATERMARK_BADGE("Watermark")
}

enum class PanzoidCameraPreset(val label: String) {
    STATIC("Static"),
    ORBIT_SLOW("Slow Orbit"),
    CINEMATIC_PUSH("Cinematic Push"),
    WHIP_INTRO("Whip Intro"),
    DRIFT_TILT("Tilt Drift"),
    PULSE_ZOOM("Beat Zoom")
}

enum class PanzoidCategory(val label: String) {
    ALL("All"),
    TEXT_3D("3D Text"),
    WATERMARK("Watermarks"),
    LOGO("Logos"),
    INTRO_OUTRO("Intros & Outros"),
    GAMING("Gaming")
}

enum class PanzoidExportFormat(val label: String, val supportsAlpha: Boolean) {
    TRANSPARENT_PNG("PNG (Alpha)", true),
    PNG_SEQUENCE("PNG Sequence (Alpha)", true),
    MP4_VIDEO("MP4 (H.264)", false),
    WEBM_ALPHA("WebM (VP8/VP9)", true)
}

@JsonClass(generateAdapter = true)
data class PanzoidKeyframe(
    val id: String = UUID.randomUUID().toString(),
    val property: String, // "rotY", "rotX", "rotZ", "posX", "posY", "posZ", "scale", "glow"
    val timeMs: Long,
    val value: Float,
    val easing: String = "BEZIER" // LINEAR, BEZIER, EASE_IN_OUT, OVERSHOOT
)

@JsonClass(generateAdapter = true)
data class PanzoidMaterial(
    val type: PanzoidMaterialType = PanzoidMaterialType.CHROME,
    val primaryColorHex: String = "#00E5FF",
    val secondaryColorHex: String = "#8B5CF6",
    val metalness: Float = 0.85f,
    val roughness: Float = 0.18f,
    val reflectionStrength: Float = 0.75f,
    val glowIntensity: Float = 0.6f,
    val opacity: Float = 1.0f,
    val bevelEnabled: Boolean = true
)

@JsonClass(generateAdapter = true)
data class PanzoidObject(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: PanzoidObjectType = PanzoidObjectType.TEXT_3D,
    val text: String = "VYRA",
    val fontFamily: String = "Space Grotesk",
    val fontSize: Float = 56f,
    val letterSpacing: Float = 4f,
    val extrudeDepth: Float = 14f,
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 0f,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f,
    val scale: Float = 1f,
    val spinSpeedY: Float = 28f, // degrees per second
    val material: PanzoidMaterial = PanzoidMaterial(),
    val visible: Boolean = true,
    val keyframes: List<PanzoidKeyframe> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PanzoidCamera(
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 4.2f,
    val pitchDeg: Float = 6f,
    val yawDeg: Float = -12f,
    val rollDeg: Float = 0f,
    val fovDeg: Float = 50f,
    val preset: PanzoidCameraPreset = PanzoidCameraPreset.CINEMATIC_PUSH,
    val motionIntensity: Float = 0.65f
)

@JsonClass(generateAdapter = true)
data class PanzoidLighting(
    val keyLightAzimuth: Float = 42f,
    val keyLightElevation: Float = 35f,
    val keyLightIntensity: Float = 1.2f,
    val keyLightColorHex: String = "#FFFFFF",
    val rimLightColorHex: String = "#00E5FF",
    val rimLightIntensity: Float = 0.85f,
    val ambientIntensity: Float = 0.35f,
    val floorReflection: Float = 0.45f
)

@JsonClass(generateAdapter = true)
data class PanzoidParticles(
    val enabled: Boolean = true,
    val style: String = "SPARKS", // SPARKS, EMBERS, STARS, BOKEH, SNOW
    val count: Int = 36,
    val colorHex: String = "#00E5FF",
    val speed: Float = 0.7f,
    val size: Float = 1.0f
)

@JsonClass(generateAdapter = true)
data class PanzoidBackground(
    val transparent: Boolean = false,
    val colorHex: String = "#07090F",
    val gradientEndHex: String = "#16102C",
    val useGradient: Boolean = true,
    val vignetteAmount: Float = 0.45f,
    val lensFlareIntensity: Float = 0.35f,
    val chromaticAberration: Float = 0.15f
)

@JsonClass(generateAdapter = true)
data class PanzoidProject(
    val id: String = UUID.randomUUID().toString(),
    val originalId: String? = null, // Links edited version back to untouched original
    val name: String,
    val author: String = "Creator",
    val category: PanzoidCategory = PanzoidCategory.TEXT_3D,
    val version: Int = 1,
    val isOriginal: Boolean = true,
    val sourceFormat: String = "PZ_TEMPLATE", // PZ_JSON, PZ_ZIP, GLB_ASSET, VYRA_PZ_TEMPLATE
    val attributionNote: String = "Built-in VYRA Panzoid-compatible template",
    val width: Int = 1280,
    val height: Int = 720,
    val fps: Int = 30,
    val durationMs: Long = 5000L,
    val objects: List<PanzoidObject> = emptyList(),
    val camera: PanzoidCamera = PanzoidCamera(),
    val lighting: PanzoidLighting = PanzoidLighting(),
    val particles: PanzoidParticles = PanzoidParticles(),
    val background: PanzoidBackground = PanzoidBackground(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val exportedWatermarkPath: String? = null
)

data class PanzoidImportReport(
    val fileName: String,
    val formatDetected: String,
    val parsedObjects: Int,
    val parsedKeyframes: Int,
    val warnings: List<String>,
    val preservedStructure: List<String>
)
