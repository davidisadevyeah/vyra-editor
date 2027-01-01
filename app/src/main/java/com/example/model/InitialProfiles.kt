package com.example.model

object InitialCatalogData {

    /**
     * Three distinct, separate initial Style Profiles in VYRA Style Library.
     * Note: Because direct YouTube video streams cannot be scraped client-side,
     * each profile accurately marks its status as URL_ATTACHED_NEEDS_VIDEO until
     * the user uploads the local video in Style Lab for live Gemini frame analysis.
     */
    val initialStyleProfiles: List<StyleProfile> = listOf(
        StyleProfile(
            id = "style_01_montagem_guerreiro",
            name = "Montagem Guerreiro",
            subtitle = "STYLE 01 · High-impact kinetic phonk profile",
            category = "Kinetic Edit",
            referenceUrl = "https://youtube.com/shorts/pQNFiD-y7E4?si=Wo5zoD7nnbBJO-ba",
            drawableName = "img_style_montagem",
            analysisStatus = ReferenceAnalysisStatus.URL_ATTACHED_NEEDS_VIDEO,
            bpmTarget = 138,
            cutIntervalMs = 360L,
            velocityCurve = EasingCurve(InterpolationType.BEZIER, 0.12f, 0.98f, 0.22f, 1.0f),
            transitionStyle = "Radial Zoom Punch + Flash Hit + Glitch Cut",
            cameraShakeIntensity = 0.72f,
            zoomPunchScale = 1.28f,
            panBias = "Center Zoom & Hard Snap",
            motionBlurStrength = 0.78f,
            colorGradeNotes = "Crushed obsidian shadows, aggressive crimson/cyan split contrast.",
            exposureOffset = 0.28f,
            contrastLevel = 1.38f,
            saturationLevel = 1.22f,
            glowStyle = "Deep Glow + Flash Hit",
            glowIntensity = 0.78f,
            distortionStyle = "RGB Split + Lens Distortion",
            typographyStyle = "All-caps heavy condensed impact pop",
            accentHex = "#EF4444",
            overlayNotes = "Drop flashes, radial zoom streaks, subtle film grain.",
            effectIds = listOf("radial_blur", "camera_shake", "rgb_split", "deep_glow", "flash_hit", "color_correction"),
            isBuiltIn = true
        ),
        StyleProfile(
            id = "style_02_raya_style",
            name = "Raya Style",
            subtitle = "STYLE 02 · Silky nocturnal flow & whip pans",
            category = "Flow Edit",
            referenceUrl = "https://youtube.com/shorts/nX3BuKF-Ujo?si=PQm_KZZADxdsaMRd",
            drawableName = "img_style_raya",
            analysisStatus = ReferenceAnalysisStatus.URL_ATTACHED_NEEDS_VIDEO,
            bpmTarget = 128,
            cutIntervalMs = 520L,
            velocityCurve = EasingCurve(InterpolationType.BEZIER, 0.25f, 0.85f, 0.18f, 1.0f),
            transitionStyle = "Silky Whip Pan + Directional Blur Glide",
            cameraShakeIntensity = 0.28f,
            zoomPunchScale = 1.14f,
            panBias = "Smooth Horizontal & Diagonal Drift",
            motionBlurStrength = 0.88f,
            colorGradeNotes = "Cool nocturnal violet/cobalt mids with soft halation bloom.",
            exposureOffset = 0.08f,
            contrastLevel = 1.18f,
            saturationLevel = 1.12f,
            glowStyle = "Film Glow + Halation",
            glowIntensity = 0.56f,
            distortionStyle = "Wave Warp + Optical Flow",
            typographyStyle = "Clean spaced geometric sans with fade glide",
            accentHex = "#8B5CF6",
            overlayNotes = "Soft lens bokeh, anamorphic light leaks, silky velocity ramps.",
            effectIds = listOf("directional_blur", "motion_blur", "halation", "film_glow", "light_leaks", "optical_flow"),
            isBuiltIn = true
        ),
        StyleProfile(
            id = "style_03_imitadora_funk",
            name = "Imitadora Funk",
            subtitle = "STYLE 03 · Syncopated strobe & chromatic bounce",
            category = "Funk Edit",
            referenceUrl = "https://youtube.com/shorts/FPhVSirwqUE?si=FTxVMd-FyIUZHI5J",
            drawableName = "img_style_imitadora",
            analysisStatus = ReferenceAnalysisStatus.URL_ATTACHED_NEEDS_VIDEO,
            bpmTarget = 132,
            cutIntervalMs = 430L,
            velocityCurve = EasingCurve(InterpolationType.BEZIER, 0.42f, 0.0f, 0.15f, 1.0f),
            transitionStyle = "Syncopated Strobe Flip + Chromatic Bounce",
            cameraShakeIntensity = 0.52f,
            zoomPunchScale = 1.21f,
            panBias = "Rhythmic Tilted Bounce & Micro-Zoom",
            motionBlurStrength = 0.64f,
            colorGradeNotes = "High-contrast warm amber/magenta highlights with film grain.",
            exposureOffset = 0.2f,
            contrastLevel = 1.28f,
            saturationLevel = 1.32f,
            glowStyle = "Neon Glow + Lens Flare",
            glowIntensity = 0.7f,
            distortionStyle = "Chromatic Aberration + Turbulent Displace",
            typographyStyle = "Bouncing chromatic title overlays synced to snare",
            accentHex = "#F59E0B",
            overlayNotes = "Strobe beats, warm flare sweeps, subtle VHS texture.",
            effectIds = listOf("chromatic_aberration", "camera_shake", "neon_glow", "lens_flare", "grain", "hue_saturation"),
            isBuiltIn = true
        )
    )

    val initialPresets: List<VyraPreset> = listOf(
        VyraPreset(
            id = "pre_vel_smooth", name = "Silky Velocity Ramp", category = "Animation",
            description = "Fast entry into silky 0.35x slow-motion with deep ease-out.",
            accentHex = "#00E5FF", effectIds = listOf("speed_ramp", "motion_blur"),
            easingCurve = EasingCurve(InterpolationType.BEZIER, 0.16f, 1f, 0.3f, 1f)
        ),
        VyraPreset(
            id = "pre_shake_drop", name = "Bass Drop Shake", category = "Effect",
            description = "High-impact XY + roll shake with quick exponential decay.",
            accentHex = "#EF4444", effectIds = listOf("camera_shake", "rgb_split", "flash_hit"),
            easingCurve = EasingCurve(InterpolationType.BEZIER, 0.05f, 0.95f, 0.2f, 1f)
        ),
        VyraPreset(
            id = "pre_whip_trans", name = "Whip Pan Blur", category = "Transition",
            description = "Fast directional streak pan between two synced clips.",
            accentHex = "#8B5CF6", effectIds = listOf("directional_blur", "lens_distortion"),
            easingCurve = EasingCurve(InterpolationType.BEZIER, 0.65f, 0f, 0.35f, 1f)
        ),
        VyraPreset(
            id = "pre_cine_teal", name = "Obsidian Cinema Grade", category = "Effect",
            description = "Rich shadow density, balanced highlights, and subtle 35mm grain.",
            accentHex = "#10B981", effectIds = listOf("color_correction", "halation", "grain", "vignette")
        ),
        VyraPreset(
            id = "pre_txt_kinetic", name = "Kinetic Impact Title", category = "Text",
            description = "Extruded glowing title with spring pop entrance.",
            accentHex = "#00E5FF", effectIds = listOf("deep_glow", "chromatic_aberration"),
            sampleText = "VYRA DROP", easingCurve = EasingCurve(InterpolationType.OVERSHOOT, 0.2f, 1.35f, 0.35f, 1f)
        ),
        VyraPreset(
            id = "pre_txt_type", name = "Studio Typewriter", category = "Text",
            description = "Clean monospaced character reveal for cinematic lower-thirds.",
            accentHex = "#A78BFA", effectIds = listOf("film_glow"),
            sampleText = "SCENE // 01"
        ),
        VyraPreset(
            id = "pre_tpl_intro", name = "10s Velocity Intro Template", category = "Template",
            description = "Multi-layer intro with 3D prism, beat markers, and title reveal.",
            author = "VYRA Community", isCommunity = true, accentHex = "#00E5FF",
            effectIds = listOf("deep_glow", "motion_blur", "vignette")
        ),
        VyraPreset(
            id = "pre_vhs_retro", name = "Midnight VHS Drift", category = "Effect",
            description = "Scanlines, chroma bleed, and soft analog glow.",
            author = "VYRA Community", isCommunity = true, accentHex = "#EC4899",
            effectIds = listOf("vhs", "film_damage", "halation")
        ),
        VyraPreset(
            id = "pre_zoom_punch", name = "Elastic Zoom Punch", category = "Transition",
            description = "Snappy 1.25x zoom punch with radial motion streaks.",
            author = "VYRA Community", isCommunity = true, accentHex = "#F59E0B",
            effectIds = listOf("radial_blur", "exposure"),
            easingCurve = EasingCurve(InterpolationType.BEZIER, 0.1f, 0.9f, 0.25f, 1f)
        ),
        VyraPreset(
            id = "pre_neon_saber", name = "Cyber Saber Outline", category = "Effect",
            description = "Dual-tone neon glow beam ideal for lyrics and masks.",
            author = "VYRA Community", isCommunity = true, accentHex = "#8B5CF6",
            effectIds = listOf("saber", "neon_glow")
        )
    )

    val initialExtensions: List<VyraExtension> = listOf(
        VyraExtension(
            id = "ext_vyra_ae_bridge",
            name = "AE Companion Bridge (JSX)",
            version = "1.2.0",
            author = "VYRA Core",
            type = ExtensionType.SCRIPT,
            description = "Generates ExtendScript (.jsx) to export After Effects comps, keyframes, and layers into VYRA Interchange JSON.",
            compatibilityNote = "Supported · Runs inside Adobe After Effects CC+",
            enabled = true
        ),
        VyraExtension(
            id = "ext_vyra_am_xml",
            name = "Alight Motion XML Parser",
            version = "2.0.1",
            author = "VYRA Core",
            type = ExtensionType.ANIMATION_TOOL,
            description = "Reconstructs Alight Motion XML scenes, cubic Bézier easing curves, layers, and effect mappings.",
            compatibilityNote = "Supported · Android & iOS AM XML exports",
            enabled = true
        ),
        VyraExtension(
            id = "ext_vyra_shaders_pro",
            name = "Optical Glow & Halation Pack",
            version = "1.0.4",
            author = "VYRA Core",
            type = ExtensionType.SHADER_CONFIG,
            description = "GPU-accelerated bloom, halation, chromatic dispersion, and RGB split shader parameter definitions.",
            compatibilityNote = "Supported · Native Android Canvas/ColorMatrix pipeline",
            enabled = true
        ),
        VyraExtension(
            id = "ext_vyra_lut_pack",
            name = "Cinema LUT Preset Pack",
            version = "1.1.0",
            author = "VYRA Community",
            type = ExtensionType.PRESET_PACK,
            description = "Adds Teal-Orange, Obsidian Noir, Cyberpunk Violet, and Vintage 16mm color grading presets.",
            compatibilityNote = "Supported · Data-only JSON manifest (no executable code)",
            enabled = true
        )
    )

    fun createStarterProject(): VyraProject {
        val compId = "comp_main_01"
        val bgSolid = Layer(
            id = "layer_bg_solid", name = "Obsidian Canvas", type = LayerType.SOLID,
            startMs = 0L, durationMs = 10000L, trackIndex = 0, zOrder = 0,
            solidColorHex = "#0B0D14"
        )
        val shapePrism = Layer(
            id = "layer_shape_prism", name = "V-Prism Emblem", type = LayerType.SHAPE,
            startMs = 0L, durationMs = 10000L, trackIndex = 1, zOrder = 1,
            transform = Transform(positionX = 0f, positionY = -0.14f, scaleX = 1f, scaleY = 1f, opacity = 0.95f),
            shapeProps = ShapeProperties(
                shapeId = "pth_0", category = "Custom Paths",
                fillColorHex = "#00E5FF", fillGradientEndHex = "#8B5CF6",
                useGradient = true, strokeColorHex = "#FFFFFF", strokeWidth = 2f,
                widthRatio = 0.42f, heightRatio = 0.24f
            ),
            keyframes = listOf(
                Keyframe(property = AnimatedProperty.SCALE_X, timeMs = 0L, value = 0.4f, easing = EasingCurve(InterpolationType.BEZIER, 0.16f, 1f, 0.3f, 1f)),
                Keyframe(property = AnimatedProperty.SCALE_X, timeMs = 1400L, value = 1.05f),
                Keyframe(property = AnimatedProperty.SCALE_X, timeMs = 2600L, value = 0.96f),
                Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = 0L, value = 0.4f, easing = EasingCurve(InterpolationType.BEZIER, 0.16f, 1f, 0.3f, 1f)),
                Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = 1400L, value = 1.05f),
                Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = 2600L, value = 0.96f),
                Keyframe(property = AnimatedProperty.ROTATION, timeMs = 0L, value = -18f, easing = EasingCurve(InterpolationType.EASE_OUT)),
                Keyframe(property = AnimatedProperty.ROTATION, timeMs = 1800L, value = 0f),
                Keyframe(property = AnimatedProperty.OPACITY, timeMs = 0L, value = 0f),
                Keyframe(property = AnimatedProperty.OPACITY, timeMs = 700L, value = 1f)
            ),
            effects = listOfNotNull(EffectsCatalog.createLayerEffect("deep_glow"))
        )
        val model3D = Layer(
            id = "layer_3d_cube", name = "3D Wireframe Prism", type = LayerType.MODEL_3D,
            startMs = 600L, durationMs = 9400L, trackIndex = 2, zOrder = 2,
            transform = Transform(positionX = 0f, positionY = 0.28f, scaleX = 0.72f, scaleY = 0.72f, opacity = 0.6f, rotationY = 25f, rotationX = 18f),
            model3D = Model3DProperties(primitiveType = "TORUS", primaryColorHex = "#8B5CF6", wireframe = true),
            keyframes = listOf(
                Keyframe(property = AnimatedProperty.ROTATION_Y, timeMs = 600L, value = 0f, easing = EasingCurve(InterpolationType.LINEAR)),
                Keyframe(property = AnimatedProperty.ROTATION_Y, timeMs = 9600L, value = 360f)
            )
        )
        val titleLayer = Layer(
            id = "layer_title_main", name = "Hero Title", type = LayerType.TEXT,
            startMs = 300L, durationMs = 9700L, trackIndex = 3, zOrder = 3,
            transform = Transform(positionX = 0f, positionY = 0.08f, scaleX = 1f, scaleY = 1f, opacity = 1f),
            textProps = TextProperties(
                text = "VYRA STUDIO", fontFamily = "Space Grotesk", fontSizeSp = 40f,
                letterSpacing = 6f, useGradient = true, fillColorHex = "#FFFFFF",
                gradientEndHex = "#00E5FF", glowIntensity = 0.65f, extrudeDepth = 3f,
                animatorType = "CHAR_POP"
            ),
            keyframes = listOf(
                Keyframe(property = AnimatedProperty.POSITION_Y, timeMs = 300L, value = 0.16f, easing = EasingCurve(InterpolationType.BEZIER, 0.16f, 1f, 0.3f, 1f)),
                Keyframe(property = AnimatedProperty.POSITION_Y, timeMs = 1300L, value = 0.08f),
                Keyframe(property = AnimatedProperty.OPACITY, timeMs = 300L, value = 0f),
                Keyframe(property = AnimatedProperty.OPACITY, timeMs = 1000L, value = 1f)
            ),
            effects = listOfNotNull(EffectsCatalog.createLayerEffect("chromatic_aberration"))
        )
        val adjustLayer = Layer(
            id = "layer_adjust_grade", name = "Master Grade", type = LayerType.ADJUSTMENT,
            startMs = 0L, durationMs = 10000L, trackIndex = 4, zOrder = 4,
            effects = listOfNotNull(
                EffectsCatalog.createLayerEffect("color_correction"),
                EffectsCatalog.createLayerEffect("vignette")
            )
        )
        val comp = Composition(
            id = compId, name = "Main Composition",
            width = 1080, height = 1920, fps = 60, durationMs = 10000L,
            backgroundColorHex = "#0A0B0E",
            layers = listOf(bgSolid, shapePrism, model3D, titleLayer, adjustLayer)
        )
        return VyraProject(
            id = "proj_starter_vyra",
            name = "Motion Intro 60fps",
            description = "Editable starter composition with vector prism, 3D wireframe, kinetic title, and master grade.",
            activeCompId = compId,
            compositions = listOf(comp),
            beatMarkersMs = listOf(0L, 460L, 920L, 1380L, 1840L, 2300L, 2760L, 3220L, 3680L, 4140L, 4600L, 5060L, 5520L, 5980L),
            thumbnailColorHex = "#00E5FF"
        )
    }
}
