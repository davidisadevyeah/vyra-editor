package com.example.model

data class EffectParamSpec(
    val key: String,
    val label: String,
    val defaultValue: Float,
    val min: Float,
    val max: Float,
    val unit: String = ""
)

data class EffectDefinition(
    val id: String,
    val name: String,
    val category: EffectCategory,
    val description: String,
    val params: List<EffectParamSpec>,
    val gpuAccelerated: Boolean = true
)

object EffectsCatalog {
    val allEffects: List<EffectDefinition> = listOf(
        // BLUR & SHARPEN
        EffectDefinition(
            "gaussian_blur", "Gaussian Blur", EffectCategory.BLUR_SHARPEN,
            "Smooth isotropic blur for dreamy depths and backgrounds.",
            listOf(EffectParamSpec("radius", "Radius", 12f, 0f, 100f, "px"), EffectParamSpec("repeatEdge", "Repeat Edge", 1f, 0f, 1f))
        ),
        EffectDefinition(
            "directional_blur", "Directional Blur", EffectCategory.BLUR_SHARPEN,
            "Linear streaking blur ideal for whip pans and fast transitions.",
            listOf(EffectParamSpec("strength", "Strength", 18f, 0f, 120f, "px"), EffectParamSpec("angle", "Angle", 0f, -180f, 180f, "°"))
        ),
        EffectDefinition(
            "radial_blur", "Radial Blur", EffectCategory.BLUR_SHARPEN,
            "Zoom/spin blur anchored to frame center for beat punch impacts.",
            listOf(EffectParamSpec("amount", "Amount", 22f, 0f, 100f, "%"), EffectParamSpec("spin", "Spin", 0f, -1f, 1f))
        ),
        EffectDefinition(
            "motion_blur", "Motion Blur", EffectCategory.BLUR_SHARPEN,
            "Velocity-driven shutter blur synchronized to layer keyframes.",
            listOf(EffectParamSpec("shutterAngle", "Shutter Angle", 180f, 0f, 360f, "°"), EffectParamSpec("samples", "Samples", 8f, 2f, 16f))
        ),
        EffectDefinition(
            "lens_blur", "Lens Blur", EffectCategory.BLUR_SHARPEN,
            "Optical bokeh defocus simulating wide-aperture cinema glass.",
            listOf(EffectParamSpec("radius", "Aperture", 14f, 0f, 60f), EffectParamSpec("blades", "Blades", 6f, 3f, 12f), EffectParamSpec("bloom", "Specular", 0.5f, 0f, 2f))
        ),
        EffectDefinition(
            "sharpen", "Sharpen", EffectCategory.BLUR_SHARPEN,
            "Crisp edge clarity enhancer for sharp phonk/edit textures.",
            listOf(EffectParamSpec("amount", "Amount", 0.45f, 0f, 2f))
        ),
        EffectDefinition(
            "unsharp_mask", "Unsharp Mask", EffectCategory.BLUR_SHARPEN,
            "Fine high-pass micro-contrast sharpening with threshold.",
            listOf(EffectParamSpec("amount", "Amount", 0.7f, 0f, 3f), EffectParamSpec("radius", "Radius", 3f, 0.5f, 20f), EffectParamSpec("threshold", "Threshold", 0.08f, 0f, 1f))
        ),

        // GLOW & LIGHTING
        EffectDefinition(
            "deep_glow", "Deep Glow", EffectCategory.GLOW_LIGHTING,
            "Physically-based inverse-square bloom glow with smooth falloff.",
            listOf(EffectParamSpec("radius", "Radius", 0.55f, 0f, 1.5f), EffectParamSpec("exposure", "Exposure", 1.2f, 0f, 4f), EffectParamSpec("threshold", "Threshold", 0.2f, 0f, 1f))
        ),
        EffectDefinition(
            "saber", "Saber", EffectCategory.GLOW_LIGHTING,
            "High-energy core neon beam outline around text and shapes.",
            listOf(EffectParamSpec("intensity", "Intensity", 0.85f, 0f, 2f), EffectParamSpec("coreSize", "Core Size", 3f, 1f, 16f, "px"), EffectParamSpec("hue", "Color Hue", 190f, 0f, 360f, "°"))
        ),
        EffectDefinition(
            "film_glow", "Film Glow", EffectCategory.GLOW_LIGHTING,
            "Soft analog highlight bloom reminiscent of 35mm cinema stock.",
            listOf(EffectParamSpec("radius", "Spread", 0.45f, 0f, 1f), EffectParamSpec("intensity", "Intensity", 0.55f, 0f, 2f))
        ),
        EffectDefinition(
            "halation", "Halation", EffectCategory.GLOW_LIGHTING,
            "Warm crimson-amber halo bleeding around bright contrast edges.",
            listOf(EffectParamSpec("amount", "Amount", 0.6f, 0f, 2f), EffectParamSpec("threshold", "Threshold", 0.65f, 0f, 1f), EffectParamSpec("tintWarmth", "Warmth", 0.7f, 0f, 1f))
        ),
        EffectDefinition(
            "light_leaks", "Light Leaks", EffectCategory.GLOW_LIGHTING,
            "Organic diagonal lens-edge amber and violet light washes.",
            listOf(EffectParamSpec("intensity", "Intensity", 0.5f, 0f, 1.5f), EffectParamSpec("angle", "Angle", 35f, 0f, 360f, "°"), EffectParamSpec("softness", "Softness", 0.7f, 0.1f, 1f))
        ),
        EffectDefinition(
            "lens_flare", "Lens Flare", EffectCategory.GLOW_LIGHTING,
            "Anamorphic horizontal flare streaks and multi-ring ghosting.",
            listOf(EffectParamSpec("brightness", "Brightness", 0.8f, 0f, 2f), EffectParamSpec("posX", "Center X", 0.65f, 0f, 1f), EffectParamSpec("posY", "Center Y", 0.35f, 0f, 1f))
        ),
        EffectDefinition(
            "light_rays", "Light Rays", EffectCategory.GLOW_LIGHTING,
            "Volumetric god rays radiating from bright regions.",
            listOf(EffectParamSpec("length", "Length", 0.55f, 0f, 1.5f), EffectParamSpec("intensity", "Intensity", 0.6f, 0f, 2f), EffectParamSpec("angle", "Direction", -45f, -180f, 180f, "°"))
        ),
        EffectDefinition(
            "neon_glow", "Neon Glow", EffectCategory.GLOW_LIGHTING,
            "Saturated dual-tone cyberpunk glow with electric falloff.",
            listOf(EffectParamSpec("intensity", "Intensity", 0.9f, 0f, 2f), EffectParamSpec("hue", "Hue", 280f, 0f, 360f, "°"), EffectParamSpec("spread", "Spread", 18f, 2f, 60f))
        ),

        // DISTORTION
        EffectDefinition(
            "turbulent_displace", "Turbulent Displace", EffectCategory.DISTORTION,
            "Organic fractal noise warp for fluid energy & heat haze.",
            listOf(EffectParamSpec("amount", "Amount", 24f, 0f, 150f), EffectParamSpec("size", "Scale", 48f, 5f, 200f), EffectParamSpec("evolution", "Evolution", 0f, 0f, 360f, "°"))
        ),
        EffectDefinition(
            "wave_warp", "Wave Warp", EffectCategory.DISTORTION,
            "Animated sine wave distortion along horizontal or vertical axis.",
            listOf(EffectParamSpec("height", "Height", 12f, 0f, 80f), EffectParamSpec("width", "Width", 60f, 10f, 200f), EffectParamSpec("speed", "Speed", 1.5f, 0f, 10f))
        ),
        EffectDefinition(
            "ripple", "Ripple", EffectCategory.DISTORTION,
            "Concentric water-drop shockwaves emanating from impact point.",
            listOf(EffectParamSpec("radius", "Radius", 0.5f, 0f, 1.5f), EffectParamSpec("amplitude", "Amplitude", 0.35f, 0f, 1f), EffectParamSpec("frequency", "Freq", 12f, 2f, 40f))
        ),
        EffectDefinition(
            "liquify", "Liquify", EffectCategory.DISTORTION,
            "Smear/bloat/pinch interactive mesh displacement.",
            listOf(EffectParamSpec("strength", "Strength", 0.4f, -1f, 1f), EffectParamSpec("radius", "Brush Size", 0.35f, 0.05f, 1f))
        ),
        EffectDefinition(
            "lens_distortion", "Lens Distortion", EffectCategory.DISTORTION,
            "Barrel/pincushion optical lens curvature for dynamic zoom transitions.",
            listOf(EffectParamSpec("curvature", "Curvature", 0.25f, -1f, 1f), EffectParamSpec("zoomComp", "Scale Fit", 1.08f, 0.8f, 1.6f))
        ),
        EffectDefinition(
            "fisheye", "Fisheye", EffectCategory.DISTORTION,
            "Extreme spherical wide-angle warp for street/drift edits.",
            listOf(EffectParamSpec("strength", "Strength", 0.65f, 0f, 1.5f), EffectParamSpec("radius", "Radius", 0.9f, 0.2f, 1.5f))
        ),
        EffectDefinition(
            "displacement_map", "Displacement Map", EffectCategory.DISTORTION,
            "Offset pixels using luminance map for glitchy glass transitions.",
            listOf(EffectParamSpec("maxH", "Horiz Offset", 16f, -100f, 100f), EffectParamSpec("maxV", "Vert Offset", 8f, -100f, 100f))
        ),
        EffectDefinition(
            "pixel_sort", "Pixel Sort", EffectCategory.DISTORTION,
            "Directional luminance streak sorting for avant-garde glitch aesthetics.",
            listOf(EffectParamSpec("threshold", "Threshold", 0.55f, 0f, 1f), EffectParamSpec("angle", "Angle", 0f, 0f, 360f, "°"), EffectParamSpec("length", "Max Span", 0.4f, 0.05f, 1f))
        ),
        EffectDefinition(
            "warp", "Warp", EffectCategory.DISTORTION,
            "Perspective arc/flag/squeeze geometric deformation.",
            listOf(EffectParamSpec("bend", "Bend", 0.25f, -1f, 1f), EffectParamSpec("hDistort", "H Distort", 0f, -1f, 1f), EffectParamSpec("vDistort", "V Distort", 0f, -1f, 1f))
        ),

        // COLOR
        EffectDefinition(
            "curves", "Curves", EffectCategory.COLOR,
            "Multi-point tonal curve sculpting for shadows, mids, and highlights.",
            listOf(EffectParamSpec("shadows", "Shadows", -0.1f, -0.5f, 0.5f), EffectParamSpec("midtones", "Midtones", 0.05f, -0.5f, 0.5f), EffectParamSpec("highlights", "Highlights", 0.12f, -0.5f, 0.5f))
        ),
        EffectDefinition(
            "levels", "Levels", EffectCategory.COLOR,
            "Precision black point, gamma, and white point clipping.",
            listOf(EffectParamSpec("black", "Black", 0.04f, 0f, 0.5f), EffectParamSpec("gamma", "Gamma", 1.0f, 0.2f, 2.5f), EffectParamSpec("white", "White", 0.96f, 0.5f, 1f))
        ),
        EffectDefinition(
            "exposure", "Exposure", EffectCategory.COLOR,
            "Photographic EV stop brightness boost for flash beat hits.",
            listOf(EffectParamSpec("ev", "Exposure", 0.25f, -3f, 3f, "EV"), EffectParamSpec("offset", "Offset", 0f, -0.5f, 0.5f), EffectParamSpec("gamma", "Gamma", 1f, 0.4f, 2.2f))
        ),
        EffectDefinition(
            "hue_saturation", "Hue & Saturation", EffectCategory.COLOR,
            "Global hue rotation and saturation richness control.",
            listOf(EffectParamSpec("hue", "Hue Shift", 0f, -180f, 180f, "°"), EffectParamSpec("saturation", "Saturation", 1.15f, 0f, 2.5f), EffectParamSpec("lightness", "Lightness", 0f, -0.5f, 0.5f))
        ),
        EffectDefinition(
            "color_balance", "Color Balance", EffectCategory.COLOR,
            "Split-tone shadows, midtones, and highlights warmth/tint.",
            listOf(EffectParamSpec("redShift", "Cyan / Red", 0f, -1f, 1f), EffectParamSpec("greenShift", "Mag / Green", 0f, -1f, 1f), EffectParamSpec("blueShift", "Yel / Blue", 0.12f, -1f, 1f))
        ),
        EffectDefinition(
            "color_correction", "Color Correction", EffectCategory.COLOR,
            "Primary contrast, brightness, temperature, and tint stack.",
            listOf(EffectParamSpec("contrast", "Contrast", 1.2f, 0.2f, 2.5f), EffectParamSpec("brightness", "Brightness", 0f, -0.5f, 0.5f), EffectParamSpec("warmth", "Temp", -0.05f, -1f, 1f))
        ),
        EffectDefinition(
            "lut_grade", "LUT Grade", EffectCategory.COLOR,
            "3D cinema color lookup profile (Teal-Orange, Noir, Cyberpunk, Vintage).",
            listOf(EffectParamSpec("preset", "LUT Index", 0f, 0f, 5f), EffectParamSpec("intensity", "Intensity", 0.8f, 0f, 1f))
        ),
        EffectDefinition(
            "chromatic_aberration", "Chromatic Aberration", EffectCategory.COLOR,
            "Radial lens prism fringing separating red, green, and blue channels.",
            listOf(EffectParamSpec("amount", "Dispersion", 0.35f, 0f, 1.5f), EffectParamSpec("angle", "Angle", 0f, 0f, 180f, "°"))
        ),
        EffectDefinition(
            "rgb_split", "RGB Split", EffectCategory.COLOR,
            "Punchy directional RGB channel separation on bass drops.",
            listOf(EffectParamSpec("offsetX", "Offset X", 10f, -60f, 60f, "px"), EffectParamSpec("offsetY", "Offset Y", 2f, -60f, 60f, "px"))
        ),

        // STYLIZATION
        EffectDefinition(
            "vhs", "VHS", EffectCategory.STYLIZATION,
            "Retro tape tracking distortion, scanlines, and color bleed.",
            listOf(EffectParamSpec("scanlines", "Scanlines", 0.5f, 0f, 1f), EffectParamSpec("tracking", "Tracking", 0.3f, 0f, 1f), EffectParamSpec("bleed", "Chroma Bleed", 0.4f, 0f, 1f))
        ),
        EffectDefinition(
            "glitch", "Glitch", EffectCategory.STYLIZATION,
            "Digital block slicing, shift bars, and signal corruption bursts.",
            listOf(EffectParamSpec("amount", "Intensity", 0.45f, 0f, 1f), EffectParamSpec("blocks", "Block Density", 12f, 2f, 40f), EffectParamSpec("seed", "Seed", 1f, 0f, 99f))
        ),
        EffectDefinition(
            "film_damage", "Film Damage", EffectCategory.STYLIZATION,
            "Vintage dust specks, vertical scratches, and subtle gate weave.",
            listOf(EffectParamSpec("scratches", "Scratches", 0.4f, 0f, 1f), EffectParamSpec("dust", "Dust", 0.35f, 0f, 1f), EffectParamSpec("flicker", "Flicker", 0.2f, 0f, 1f))
        ),
        EffectDefinition(
            "cartoon_paint", "Cartoon Paint", EffectCategory.STYLIZATION,
            "Flat cel-shaded color bands with bold ink edge contours.",
            listOf(EffectParamSpec("levels", "Color Steps", 5f, 2f, 12f), EffectParamSpec("edge", "Ink Edges", 0.7f, 0f, 1f))
        ),
        EffectDefinition(
            "posterize", "Posterize", EffectCategory.STYLIZATION,
            "Graphic limited-palette tonal quantization.",
            listOf(EffectParamSpec("levels", "Levels", 6f, 2f, 16f))
        ),
        EffectDefinition(
            "sketch", "Sketch", EffectCategory.STYLIZATION,
            "Charcoal/pencil contour linework over textured paper.",
            listOf(EffectParamSpec("contrast", "Stroke Weight", 0.75f, 0f, 1f), EffectParamSpec("invert", "Invert", 0f, 0f, 1f))
        ),
        EffectDefinition(
            "mosaic", "Mosaic", EffectCategory.STYLIZATION,
            "Pixelated tile block grid ideal for privacy or pixel transitions.",
            listOf(EffectParamSpec("blockSize", "Block Size", 14f, 2f, 64f, "px"))
        ),
        EffectDefinition(
            "noise", "Noise", EffectCategory.STYLIZATION,
            "High-frequency digital ISO chroma & luma noise.",
            listOf(EffectParamSpec("amount", "Amount", 0.2f, 0f, 1f), EffectParamSpec("color", "Color Noise", 0.3f, 0f, 1f))
        ),
        EffectDefinition(
            "grain", "Film Grain", EffectCategory.STYLIZATION,
            "Organic 16mm/35mm celluloid film grain texture.",
            listOf(EffectParamSpec("amount", "Amount", 0.28f, 0f, 1f), EffectParamSpec("size", "Grain Size", 1.2f, 0.5f, 3f))
        ),

        // MOTION EFFECTS
        EffectDefinition(
            "camera_shake", "Camera Shake", EffectCategory.MOTION,
            "Procedural organic handheld/bass-impact XY+rotation shake.",
            listOf(EffectParamSpec("amplitude", "Intensity", 0.45f, 0f, 1.5f), EffectParamSpec("frequency", "Speed", 14f, 1f, 40f, "Hz"), EffectParamSpec("rotAmount", "Roll", 2.5f, 0f, 15f, "°"))
        ),
        EffectDefinition(
            "velocity", "Velocity", EffectCategory.MOTION,
            "Dynamic time-multiplier curve for smooth slow-mo & burst edits.",
            listOf(EffectParamSpec("multiplier", "Speed", 1.6f, 0.1f, 4f, "x"), EffectParamSpec("smooth", "Smoothness", 0.8f, 0f, 1f))
        ),
        EffectDefinition(
            "speed_ramp", "Speed Ramp", EffectCategory.MOTION,
            "Automated peak-to-valley speed ramp timed to clip midpoint or beats.",
            listOf(EffectParamSpec("peakSpeed", "Peak Speed", 3.0f, 1f, 8f, "x"), EffectParamSpec("slowSpeed", "Slow Speed", 0.35f, 0.1f, 1f, "x"))
        ),
        EffectDefinition(
            "time_warp", "Time Warp", EffectCategory.MOTION,
            "Smooth frame retiming with curve interpolation.",
            listOf(EffectParamSpec("speed", "Rate", 0.75f, 0.1f, 4f, "x"))
        ),
        EffectDefinition(
            "frame_blending", "Frame Blending", EffectCategory.MOTION,
            "Cross-dissolve adjacent frames during extreme slow motion.",
            listOf(EffectParamSpec("mix", "Blend Mix", 0.65f, 0f, 1f))
        ),
        EffectDefinition(
            "optical_flow", "Optical Flow", EffectCategory.MOTION,
            "Motion-vector frame interpolation estimate for ultra-smooth 60 FPS slow-mo.",
            listOf(EffectParamSpec("quality", "Vector Detail", 0.8f, 0.2f, 1f), EffectParamSpec("artifactGuard", "Anti-Warp", 0.6f, 0f, 1f))
        ),
        EffectDefinition(
            "vignette", "Vignette", EffectCategory.COLOR,
            "Cinematic edge darkening drawing focus toward frame center.",
            listOf(EffectParamSpec("amount", "Amount", 0.45f, 0f, 1f), EffectParamSpec("softness", "Feather", 0.65f, 0.1f, 1f))
        ),
        EffectDefinition(
            "flash_hit", "Flash Hit", EffectCategory.GLOW_LIGHTING,
            "High-impact brief white/cyan strobe pulse synced to beat drops.",
            listOf(EffectParamSpec("intensity", "Intensity", 0.7f, 0f, 1.5f), EffectParamSpec("decay", "Decay", 0.5f, 0.1f, 1f))
        )
    )

    fun findById(id: String): EffectDefinition? = allEffects.firstOrNull { it.id == id }

    fun createLayerEffect(id: String): LayerEffect? {
        val def = findById(id) ?: return null
        return LayerEffect(
            effectId = def.id,
            name = def.name,
            category = def.category,
            enabled = true,
            params = def.params.map { EffectParamValue(it.key, it.defaultValue) }
        )
    }

    fun byCategory(category: EffectCategory?): List<EffectDefinition> =
        if (category == null) allEffects else allEffects.filter { it.category == category }
}
