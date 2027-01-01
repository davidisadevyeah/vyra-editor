package com.example.model

import com.squareup.moshi.JsonClass
import java.util.UUID

enum class HeadbopCategory(val label: String, val accentHex: String) {
    SOFT("Soft", "#38BDF8"),
    SMOOTH("Smooth", "#00E5FF"),
    AGGRESSIVE("Aggressive", "#EF4444"),
    FAST("Fast", "#F97316"),
    CINEMATIC("Cinematic", "#F59E0B"),
    FUNK("Funk", "#EC4899"),
    PHONK("Phonk", "#8B5CF6"),
    BRAZILIAN_FUNK("Brazilian Funk", "#10B981"),
    VELOCITY("Velocity", "#3B82F6"),
    GLITCH("Glitch", "#D946EF"),
    EXPERIMENTAL("Experimental", "#14B8A6")
}

enum class HeadbopZoomPattern(val label: String) {
    PULSE("Pulse Zoom"),
    ALTERNATING("Alternating In/Out"),
    STEP_IN("Step-In Build"),
    BREATH("Smooth Breath"),
    IMPACT_DROP("Drop Punch"),
    WHIP_ZOOM("Whip Snap"),
    DOUBLE_HIT("Double Bass Hit"),
    WAVE("Fluid Wave")
}

@JsonClass(generateAdapter = true)
data class HeadbopPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: HeadbopCategory,
    val description: String,
    val zoomPattern: HeadbopZoomPattern,
    val easing: EasingCurve = EasingCurve(InterpolationType.BEZIER, 0.16f, 0.96f, 0.25f, 1f),
    val zoomAmount: Float = 0.18f,           // 0.03 .. 0.48 extra scale punch
    val rotationDeg: Float = 4.5f,           // alternating hit tilt
    val shakeIntensity: Float = 0.45f,       // 0 .. 1.4
    val motionBlurStrength: Float = 0.55f,   // 0 .. 1
    val velocityMin: Float = 0.45f,
    val velocityMax: Float = 2.4f,
    val flashIntensity: Float = 0.65f,
    val rgbSplitOffset: Float = 8f,
    val glowIntensity: Float = 0.6f,
    val primaryEffects: List<String> = emptyList(),
    val dropEffects: List<String> = emptyList(),
    val transitionEffects: List<String> = emptyList(),
    val accentHex: String = "#00E5FF",
    val typographyStyle: String = "CHAR_POP",
    val isBuiltIn: Boolean = true
)

@JsonClass(generateAdapter = true)
data class HeadbopConfig(
    val intensity: Float = 0.72f,        // 0.15 .. 1.5
    val smoothness: Float = 0.55f,       // 0.1 .. 1.0
    val movementScale: Float = 0.78f,    // 0.1 .. 1.5
    val bassSyncOnly: Boolean = false,
    val flashOnDrops: Boolean = true,
    val rgbSplitOnHits: Boolean = true,
    val velocityEnabled: Boolean = true,
    val autoTransitions: Boolean = true,
    val includeTypography: Boolean = true,
    val typographyHook: String = "DROP",
    val targetDurationMs: Long = 15_000L
)

@JsonClass(generateAdapter = true)
data class HeadbopClipMoment(
    val assetId: String,
    val assetName: String,
    val bestStartMs: Long,
    val usableDurationMs: Long,
    val motionEnergy: Float,      // 0..1 measured inter-frame luminance delta
    val visualScore: Int,         // 0..100 sharpness/contrast/exposure heuristic
    val brightnessAvg: Float,     // 0..1
    val tag: String,              // "HIGH_ACTION", "BALANCED", "ATMOSPHERIC", "STILL"
    val isDuplicate: Boolean = false
)

data class HeadbopGenerationReport(
    val project: VyraProject,
    val presetUsed: HeadbopPreset,
    val bpm: Int,
    val totalBeatsSynced: Int,
    val kicksUsed: Int,
    val snaresUsed: Int,
    val dropsDetected: Int,
    val repeatedPatternCount: Int,
    val clipsSequenced: Int,
    val effectsScheduled: Int,
    val seed: Int,
    val summary: String
)

object HeadbopPresetsCatalog {

    val builtInPresets: List<HeadbopPreset> = listOf(
        // SOFT
        HeadbopPreset(
            id = "hb_soft_cloud", name = "Cloud Sway", category = HeadbopCategory.SOFT,
            description = "Gentle rhythmic breathing zoom with soft analog film glow and zero harsh flashes.",
            zoomPattern = HeadbopZoomPattern.BREATH,
            easing = EasingCurve(InterpolationType.EASE_IN_OUT, 0.42f, 0f, 0.58f, 1f),
            zoomAmount = 0.08f, rotationDeg = 1.5f, shakeIntensity = 0.12f, motionBlurStrength = 0.25f,
            velocityMin = 0.75f, velocityMax = 1.25f, flashIntensity = 0.15f, rgbSplitOffset = 2f, glowIntensity = 0.45f,
            primaryEffects = listOf("film_glow", "vignette"),
            dropEffects = listOf("halation", "light_leaks"),
            transitionEffects = listOf("gaussian_blur"),
            accentHex = "#38BDF8", typographyStyle = "REVEAL_UP"
        ),
        HeadbopPreset(
            id = "hb_soft_dream", name = "Velvet Dream", category = HeadbopCategory.SOFT,
            description = "Dreamy lens defocus pulse with gentle warm halation on chords and phrases.",
            zoomPattern = HeadbopZoomPattern.WAVE,
            easing = EasingCurve(InterpolationType.EASE_IN_OUT, 0.4f, 0f, 0.6f, 1f),
            zoomAmount = 0.10f, rotationDeg = 2f, shakeIntensity = 0.16f, motionBlurStrength = 0.35f,
            velocityMin = 0.7f, velocityMax = 1.4f, flashIntensity = 0.2f, rgbSplitOffset = 3f, glowIntensity = 0.55f,
            primaryEffects = listOf("lens_blur", "film_glow"),
            dropEffects = listOf("light_rays", "deep_glow"),
            transitionEffects = listOf("frame_blending"),
            accentHex = "#A78BFA", typographyStyle = "WORD_SLIDE"
        ),

        // SMOOTH
        HeadbopPreset(
            id = "hb_smooth_flow", name = "Liquid Flow", category = HeadbopCategory.SMOOTH,
            description = "Silky Bézier headbop flow with velocity curves, subtle tilt, and clean motion blur.",
            zoomPattern = HeadbopZoomPattern.WAVE,
            easing = EasingCurve(InterpolationType.BEZIER, 0.22f, 1f, 0.36f, 1f),
            zoomAmount = 0.15f, rotationDeg = 3.2f, shakeIntensity = 0.28f, motionBlurStrength = 0.65f,
            velocityMin = 0.45f, velocityMax = 1.9f, flashIntensity = 0.35f, rgbSplitOffset = 4f, glowIntensity = 0.5f,
            primaryEffects = listOf("motion_blur", "color_correction"),
            dropEffects = listOf("deep_glow", "radial_blur"),
            transitionEffects = listOf("directional_blur"),
            accentHex = "#00E5FF", typographyStyle = "WORD_SLIDE"
        ),
        HeadbopPreset(
            id = "hb_smooth_silk", name = "Silk Bounce", category = HeadbopCategory.SMOOTH,
            description = "Alternating smooth in-and-out zooms matched to clean snare/kick cadence.",
            zoomPattern = HeadbopZoomPattern.ALTERNATING,
            easing = EasingCurve(InterpolationType.BEZIER, 0.16f, 0.96f, 0.28f, 1f),
            zoomAmount = 0.16f, rotationDeg = 3.8f, shakeIntensity = 0.24f, motionBlurStrength = 0.6f,
            velocityMin = 0.5f, velocityMax = 1.85f, flashIntensity = 0.3f, rgbSplitOffset = 3f, glowIntensity = 0.48f,
            primaryEffects = listOf("motion_blur", "optical_flow"),
            dropEffects = listOf("film_glow", "lens_flare"),
            transitionEffects = listOf("directional_blur", "motion_blur"),
            accentHex = "#22D3EE", typographyStyle = "CHAR_POP"
        ),

        // AGGRESSIVE
        HeadbopPreset(
            id = "hb_agg_knock", name = "Bass Knockout", category = HeadbopCategory.AGGRESSIVE,
            description = "Hard bass-locked punch zooms, rotational slams, strobe flashes, and RGB tear.",
            zoomPattern = HeadbopZoomPattern.IMPACT_DROP,
            easing = EasingCurve(InterpolationType.OVERSHOOT, 0.12f, 1.15f, 0.22f, 1f),
            zoomAmount = 0.34f, rotationDeg = 8.5f, shakeIntensity = 0.95f, motionBlurStrength = 0.85f,
            velocityMin = 0.35f, velocityMax = 3.2f, flashIntensity = 0.95f, rgbSplitOffset = 18f, glowIntensity = 0.8f,
            primaryEffects = listOf("camera_shake", "sharpen", "motion_blur"),
            dropEffects = listOf("flash_hit", "rgb_split", "radial_blur"),
            transitionEffects = listOf("directional_blur", "lens_distortion"),
            accentHex = "#EF4444", typographyStyle = "GLITCH_TEXT"
        ),
        HeadbopPreset(
            id = "hb_agg_rage", name = "Shockwave Rage", category = HeadbopCategory.AGGRESSIVE,
            description = "Heavy impact ripples, fisheye whip slams, and high-contrast flash hits.",
            zoomPattern = HeadbopZoomPattern.DOUBLE_HIT,
            easing = EasingCurve(InterpolationType.OVERSHOOT, 0.1f, 1.2f, 0.18f, 1f),
            zoomAmount = 0.38f, rotationDeg = 10f, shakeIntensity = 1.15f, motionBlurStrength = 0.9f,
            velocityMin = 0.25f, velocityMax = 3.8f, flashIntensity = 1.1f, rgbSplitOffset = 22f, glowIntensity = 0.9f,
            primaryEffects = listOf("camera_shake", "fisheye", "chromatic_aberration"),
            dropEffects = listOf("ripple", "flash_hit", "rgb_split"),
            transitionEffects = listOf("radial_blur", "glitch"),
            accentHex = "#F43F5E", typographyStyle = "CHAR_POP"
        ),

        // FAST
        HeadbopPreset(
            id = "hb_fast_hyper", name = "Hyper Whip", category = HeadbopCategory.FAST,
            description = "Rapid-fire beat cuts with whip zoom snaps, directional streaks, and snappy flashes.",
            zoomPattern = HeadbopZoomPattern.WHIP_ZOOM,
            easing = EasingCurve(InterpolationType.BEZIER, 0.08f, 0.98f, 0.16f, 1f),
            zoomAmount = 0.28f, rotationDeg = 6.5f, shakeIntensity = 0.7f, motionBlurStrength = 0.95f,
            velocityMin = 0.6f, velocityMax = 3.5f, flashIntensity = 0.8f, rgbSplitOffset = 14f, glowIntensity = 0.65f,
            primaryEffects = listOf("directional_blur", "motion_blur"),
            dropEffects = listOf("flash_hit", "rgb_split", "radial_blur"),
            transitionEffects = listOf("directional_blur", "lens_distortion"),
            accentHex = "#F97316", typographyStyle = "CHAR_POP"
        ),
        HeadbopPreset(
            id = "hb_fast_blitz", name = "Strobe Blitz", category = HeadbopCategory.FAST,
            description = "Double-hit kick cadence with lightning cuts and exposure strobes.",
            zoomPattern = HeadbopZoomPattern.DOUBLE_HIT,
            easing = EasingCurve(InterpolationType.BEZIER, 0.1f, 1f, 0.15f, 1f),
            zoomAmount = 0.26f, rotationDeg = 5.5f, shakeIntensity = 0.72f, motionBlurStrength = 0.85f,
            velocityMin = 0.8f, velocityMax = 3.4f, flashIntensity = 0.9f, rgbSplitOffset = 12f, glowIntensity = 0.7f,
            primaryEffects = listOf("exposure", "sharpen"),
            dropEffects = listOf("flash_hit", "chromatic_aberration"),
            transitionEffects = listOf("directional_blur"),
            accentHex = "#FB923C", typographyStyle = "TYPEWRITER"
        ),

        // CINEMATIC
        HeadbopPreset(
            id = "hb_cine_trailer", name = "Trailer Pulse", category = HeadbopCategory.CINEMATIC,
            description = "Deliberate step-in zoom tension building into deep anamorphic flare drops.",
            zoomPattern = HeadbopZoomPattern.STEP_IN,
            easing = EasingCurve(InterpolationType.EASE_IN_OUT, 0.32f, 0f, 0.2f, 1f),
            zoomAmount = 0.20f, rotationDeg = 2.2f, shakeIntensity = 0.38f, motionBlurStrength = 0.55f,
            velocityMin = 0.35f, velocityMax = 1.8f, flashIntensity = 0.5f, rgbSplitOffset = 5f, glowIntensity = 0.65f,
            primaryEffects = listOf("lut_grade", "vignette", "grain"),
            dropEffects = listOf("lens_flare", "halation", "camera_shake"),
            transitionEffects = listOf("light_leaks", "directional_blur"),
            accentHex = "#F59E0B", typographyStyle = "REVEAL_UP"
        ),
        HeadbopPreset(
            id = "hb_cine_noir", name = "Anamorphic Drift", category = HeadbopCategory.CINEMATIC,
            description = "Filmic 35mm grain, warm halation, and controlled slow-motion impact peaks.",
            zoomPattern = HeadbopZoomPattern.PULSE,
            easing = EasingCurve(InterpolationType.BEZIER, 0.25f, 0.1f, 0.25f, 1f),
            zoomAmount = 0.16f, rotationDeg = 1.8f, shakeIntensity = 0.32f, motionBlurStrength = 0.6f,
            velocityMin = 0.3f, velocityMax = 1.6f, flashIntensity = 0.42f, rgbSplitOffset = 4f, glowIntensity = 0.58f,
            primaryEffects = listOf("film_glow", "grain", "color_balance"),
            dropEffects = listOf("light_rays", "halation"),
            transitionEffects = listOf("frame_blending"),
            accentHex = "#FBBF24", typographyStyle = "WORD_SLIDE"
        ),

        // FUNK
        HeadbopPreset(
            id = "hb_funk_groove", name = "Neon Groove", category = HeadbopCategory.FUNK,
            description = "Alternating funk bounces with neon glow rims, chromatic edge pop, and groovy tilt.",
            zoomPattern = HeadbopZoomPattern.ALTERNATING,
            easing = EasingCurve(InterpolationType.OVERSHOOT, 0.18f, 1.1f, 0.28f, 1f),
            zoomAmount = 0.24f, rotationDeg = 6.2f, shakeIntensity = 0.52f, motionBlurStrength = 0.72f,
            velocityMin = 0.45f, velocityMax = 2.6f, flashIntensity = 0.65f, rgbSplitOffset = 10f, glowIntensity = 0.82f,
            primaryEffects = listOf("neon_glow", "chromatic_aberration", "hue_saturation"),
            dropEffects = listOf("deep_glow", "rgb_split", "flash_hit"),
            transitionEffects = listOf("directional_blur", "lens_distortion"),
            accentHex = "#EC4899", typographyStyle = "CHAR_POP"
        ),
        HeadbopPreset(
            id = "hb_funk_boogie", name = "Retro Boogie", category = HeadbopCategory.FUNK,
            description = "Upbeat swing headbop with VHS scanlines, amber leaks, and bouncy zooms.",
            zoomPattern = HeadbopZoomPattern.PULSE,
            easing = EasingCurve(InterpolationType.BOUNCE, 0.2f, 0.9f, 0.3f, 1f),
            zoomAmount = 0.22f, rotationDeg = 5.0f, shakeIntensity = 0.42f, motionBlurStrength = 0.55f,
            velocityMin = 0.5f, velocityMax = 2.2f, flashIntensity = 0.55f, rgbSplitOffset = 9f, glowIntensity = 0.7f,
            primaryEffects = listOf("vhs", "film_glow", "grain"),
            dropEffects = listOf("light_leaks", "rgb_split"),
            transitionEffects = listOf("wave_warp"),
            accentHex = "#F472B6", typographyStyle = "WORD_SLIDE"
        ),

        // PHONK
        HeadbopPreset(
            id = "hb_phonk_drift", name = "Drift Phonk", category = HeadbopCategory.PHONK,
            description = "High-contrast dark aesthetic, heavy bass shakes, radial zoom slams, and sharp grit.",
            zoomPattern = HeadbopZoomPattern.IMPACT_DROP,
            easing = EasingCurve(InterpolationType.BEZIER, 0.14f, 0.98f, 0.2f, 1f),
            zoomAmount = 0.32f, rotationDeg = 7.5f, shakeIntensity = 0.88f, motionBlurStrength = 0.85f,
            velocityMin = 0.32f, velocityMax = 3.1f, flashIntensity = 0.9f, rgbSplitOffset = 16f, glowIntensity = 0.75f,
            primaryEffects = listOf("sharpen", "camera_shake", "vignette", "grain"),
            dropEffects = listOf("flash_hit", "rgb_split", "radial_blur", "deep_glow"),
            transitionEffects = listOf("fisheye", "directional_blur"),
            accentHex = "#8B5CF6", typographyStyle = "GLITCH_TEXT"
        ),
        HeadbopPreset(
            id = "hb_phonk_cowbell", name = "Cowbell Slam", category = HeadbopCategory.PHONK,
            description = "Syncopated double-hit punch matching rapid cowbell melodies with dark halation.",
            zoomPattern = HeadbopZoomPattern.DOUBLE_HIT,
            easing = EasingCurve(InterpolationType.OVERSHOOT, 0.12f, 1.15f, 0.2f, 1f),
            zoomAmount = 0.30f, rotationDeg = 8.0f, shakeIntensity = 0.92f, motionBlurStrength = 0.8f,
            velocityMin = 0.3f, velocityMax = 3.3f, flashIntensity = 0.85f, rgbSplitOffset = 15f, glowIntensity = 0.72f,
            primaryEffects = listOf("color_correction", "chromatic_aberration", "camera_shake"),
            dropEffects = listOf("flash_hit", "turbulent_displace", "deep_glow"),
            transitionEffects = listOf("radial_blur"),
            accentHex = "#A855F7", typographyStyle = "CHAR_POP"
        ),

        // BRAZILIAN FUNK
        HeadbopPreset(
            id = "hb_brfunk_montagem", name = "Montagem Bounce", category = HeadbopCategory.BRAZILIAN_FUNK,
            description = "Signature alternating montagem zoom-drop rhythm with flash strobes & RGB split.",
            zoomPattern = HeadbopZoomPattern.DOUBLE_HIT,
            easing = EasingCurve(InterpolationType.OVERSHOOT, 0.1f, 1.18f, 0.18f, 1f),
            zoomAmount = 0.36f, rotationDeg = 9.2f, shakeIntensity = 0.96f, motionBlurStrength = 0.88f,
            velocityMin = 0.25f, velocityMax = 3.6f, flashIntensity = 1.0f, rgbSplitOffset = 20f, glowIntensity = 0.92f,
            primaryEffects = listOf("motion_blur", "camera_shake", "deep_glow"),
            dropEffects = listOf("flash_hit", "rgb_split", "lens_distortion", "radial_blur"),
            transitionEffects = listOf("directional_blur", "ripple"),
            accentHex = "#10B981", typographyStyle = "CHAR_POP"
        ),
        HeadbopPreset(
            id = "hb_brfunk_automotivo", name = "Automotivo Bass", category = HeadbopCategory.BRAZILIAN_FUNK,
            description = "Extreme sub-bass knock zooms, wave shock distortion, and glowing emerald hits.",
            zoomPattern = HeadbopZoomPattern.IMPACT_DROP,
            easing = EasingCurve(InterpolationType.BEZIER, 0.08f, 0.99f, 0.15f, 1f),
            zoomAmount = 0.40f, rotationDeg = 8.8f, shakeIntensity = 1.1f, motionBlurStrength = 0.92f,
            velocityMin = 0.22f, velocityMax = 3.9f, flashIntensity = 1.05f, rgbSplitOffset = 22f, glowIntensity = 0.95f,
            primaryEffects = listOf("camera_shake", "wave_warp", "neon_glow"),
            dropEffects = listOf("flash_hit", "rgb_split", "fisheye"),
            transitionEffects = listOf("displacement_map", "radial_blur"),
            accentHex = "#34D399", typographyStyle = "GLITCH_TEXT"
        ),

        // VELOCITY
        HeadbopPreset(
            id = "hb_vel_butter", name = "Butter Velocity", category = HeadbopCategory.VELOCITY,
            description = "Ultra-fluid speed ramp valleys (0.25x) exploding into 3.5x beat bursts with optical flow.",
            zoomPattern = HeadbopZoomPattern.WHIP_ZOOM,
            easing = EasingCurve(InterpolationType.BEZIER, 0.18f, 0.92f, 0.22f, 1f),
            zoomAmount = 0.22f, rotationDeg = 4.0f, shakeIntensity = 0.35f, motionBlurStrength = 0.95f,
            velocityMin = 0.25f, velocityMax = 3.5f, flashIntensity = 0.55f, rgbSplitOffset = 7f, glowIntensity = 0.6f,
            primaryEffects = listOf("speed_ramp", "optical_flow", "motion_blur"),
            dropEffects = listOf("radial_blur", "deep_glow", "flash_hit"),
            transitionEffects = listOf("frame_blending", "directional_blur"),
            accentHex = "#3B82F6", typographyStyle = "WORD_SLIDE"
        ),
        HeadbopPreset(
            id = "hb_vel_twix", name = "Twixtor Flow", category = HeadbopCategory.VELOCITY,
            description = "Silky slow-mo holds on vocals launching straight into kick-synced speed spikes.",
            zoomPattern = HeadbopZoomPattern.BREATH,
            easing = EasingCurve(InterpolationType.BEZIER, 0.2f, 0.96f, 0.3f, 1f),
            zoomAmount = 0.19f, rotationDeg = 3.0f, shakeIntensity = 0.28f, motionBlurStrength = 0.9f,
            velocityMin = 0.2f, velocityMax = 3.2f, flashIntensity = 0.45f, rgbSplitOffset = 6f, glowIntensity = 0.62f,
            primaryEffects = listOf("time_warp", "optical_flow", "film_glow"),
            dropEffects = listOf("flash_hit", "lens_flare"),
            transitionEffects = listOf("motion_blur"),
            accentHex = "#60A5FA", typographyStyle = "REVEAL_UP"
        ),

        // GLITCH
        HeadbopPreset(
            id = "hb_glitch_cyber", name = "Cyber Tear", category = HeadbopCategory.GLITCH,
            description = "Digital block tearing, RGB offsets, pixel sorting, and sharp erratic jitter.",
            zoomPattern = HeadbopZoomPattern.ALTERNATING,
            easing = EasingCurve(InterpolationType.HOLD, 0f, 0f, 1f, 1f),
            zoomAmount = 0.27f, rotationDeg = 6.0f, shakeIntensity = 0.78f, motionBlurStrength = 0.55f,
            velocityMin = 0.4f, velocityMax = 2.9f, flashIntensity = 0.8f, rgbSplitOffset = 20f, glowIntensity = 0.72f,
            primaryEffects = listOf("glitch", "rgb_split", "chromatic_aberration"),
            dropEffects = listOf("pixel_sort", "displacement_map", "flash_hit"),
            transitionEffects = listOf("glitch", "mosaic"),
            accentHex = "#D946EF", typographyStyle = "GLITCH_TEXT"
        ),
        HeadbopPreset(
            id = "hb_glitch_vhs", name = "Corrupt Signal", category = HeadbopCategory.GLITCH,
            description = "Broken tracking tape pops combined with bass-hit mosaic flashes.",
            zoomPattern = HeadbopZoomPattern.DOUBLE_HIT,
            easing = EasingCurve(InterpolationType.BEZIER, 0.1f, 0.9f, 0.2f, 1f),
            zoomAmount = 0.24f, rotationDeg = 4.8f, shakeIntensity = 0.68f, motionBlurStrength = 0.45f,
            velocityMin = 0.45f, velocityMax = 2.6f, flashIntensity = 0.72f, rgbSplitOffset = 18f, glowIntensity = 0.6f,
            primaryEffects = listOf("vhs", "noise", "rgb_split"),
            dropEffects = listOf("glitch", "mosaic", "flash_hit"),
            transitionEffects = listOf("displacement_map"),
            accentHex = "#E879F9", typographyStyle = "TYPEWRITER"
        ),

        // EXPERIMENTAL
        HeadbopPreset(
            id = "hb_exp_prism", name = "Prism Warp", category = HeadbopCategory.EXPERIMENTAL,
            description = "Turbulent fractal displacement, neon saber accents, and hypnotic wave zooms.",
            zoomPattern = HeadbopZoomPattern.WAVE,
            easing = EasingCurve(InterpolationType.OVERSHOOT, 0.2f, 1.25f, 0.24f, 1f),
            zoomAmount = 0.30f, rotationDeg = 11.0f, shakeIntensity = 0.65f, motionBlurStrength = 0.75f,
            velocityMin = 0.25f, velocityMax = 3.2f, flashIntensity = 0.75f, rgbSplitOffset = 16f, glowIntensity = 0.95f,
            primaryEffects = listOf("turbulent_displace", "wave_warp", "chromatic_aberration"),
            dropEffects = listOf("saber", "pixel_sort", "ripple"),
            transitionEffects = listOf("warp", "lens_distortion"),
            accentHex = "#14B8A6", typographyStyle = "GLITCH_TEXT"
        ),
        HeadbopPreset(
            id = "hb_exp_ink", name = "Poster Pulse", category = HeadbopCategory.EXPERIMENTAL,
            description = "Stylized posterized flashes alternating with fluid liquid ripples and speed shifts.",
            zoomPattern = HeadbopZoomPattern.STEP_IN,
            easing = EasingCurve(InterpolationType.BEZIER, 0.14f, 1.05f, 0.25f, 1f),
            zoomAmount = 0.26f, rotationDeg = 7.2f, shakeIntensity = 0.58f, motionBlurStrength = 0.6f,
            velocityMin = 0.35f, velocityMax = 2.8f, flashIntensity = 0.7f, rgbSplitOffset = 12f, glowIntensity = 0.8f,
            primaryEffects = listOf("posterize", "cartoon_paint", "grain"),
            dropEffects = listOf("ripple", "flash_hit", "neon_glow"),
            transitionEffects = listOf("pixel_sort", "directional_blur"),
            accentHex = "#2DD4BF", typographyStyle = "CHAR_POP"
        )
    )

    fun byCategory(category: HeadbopCategory?): List<HeadbopPreset> =
        if (category == null) builtInPresets else builtInPresets.filter { it.category == category }

    fun fromStyleProfile(style: StyleProfile): HeadbopPreset {
        val cat = when {
            style.category.contains("phonk", true) -> HeadbopCategory.PHONK
            style.category.contains("funk", true) -> HeadbopCategory.BRAZILIAN_FUNK
            style.category.contains("cine", true) -> HeadbopCategory.CINEMATIC
            style.category.contains("flow", true) || style.category.contains("vel", true) -> HeadbopCategory.VELOCITY
            style.category.contains("glitch", true) -> HeadbopCategory.GLITCH
            else -> HeadbopCategory.SMOOTH
        }
        return HeadbopPreset(
            id = "hb_ref_${style.id}",
            name = "${style.name} (Ref)",
            category = cat,
            description = "Derived from Style Lab reference: ${style.transitionStyle}",
            zoomPattern = if (style.cameraShakeIntensity > 0.65f) HeadbopZoomPattern.IMPACT_DROP else HeadbopZoomPattern.ALTERNATING,
            easing = style.velocityCurve,
            zoomAmount = (style.zoomPunchScale - 1f).coerceIn(0.08f, 0.45f),
            rotationDeg = (style.cameraShakeIntensity * 9f).coerceIn(1.5f, 12f),
            shakeIntensity = style.cameraShakeIntensity.coerceIn(0.1f, 1.3f),
            motionBlurStrength = style.motionBlurStrength.coerceIn(0.2f, 1f),
            flashIntensity = if (style.glowIntensity > 0.6f) 0.85f else 0.45f,
            glowIntensity = style.glowIntensity.coerceIn(0.2f, 1.2f),
            primaryEffects = style.effectIds.take(3).ifEmpty { listOf("motion_blur", "deep_glow") },
            dropEffects = (style.effectIds.drop(1) + listOf("flash_hit", "rgb_split")).distinct().take(4),
            transitionEffects = listOf("directional_blur", "radial_blur"),
            accentHex = style.accentHex,
            typographyStyle = "CHAR_POP",
            isBuiltIn = false
        )
    }
}
