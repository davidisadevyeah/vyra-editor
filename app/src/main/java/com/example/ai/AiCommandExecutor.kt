package com.example.ai

import com.example.engine.AudioEngine
import com.example.model.AnimatedProperty
import com.example.model.EasingCurve
import com.example.model.EffectParamValue
import com.example.model.EffectsCatalog
import com.example.model.InterpolationType
import com.example.model.Keyframe
import com.example.model.Layer
import com.example.model.LayerType
import com.example.model.Model3DProperties
import com.example.model.ShapeProperties
import com.example.model.StyleProfile
import com.example.model.TextProperties
import com.example.model.Transform
import com.example.model.VyraProject
import java.util.UUID

/**
 * Executes structured VYRA AI editing commands directly onto the real VyraProject model.
 * Every mutation is fully editable on the timeline and undoable.
 */
object AiCommandExecutor {

    fun execute(project: VyraProject, plan: AiEditPlan): VyraProject {
        var comp = project.activeComposition
        var layers = comp.layers.toMutableList()
        var beatMarkers = project.beatMarkersMs

        for (cmd in plan.commands) {
            val easingType = runCatching { InterpolationType.valueOf(cmd.easing.uppercase()) }
                .getOrDefault(InterpolationType.BEZIER)
            val curve = when (easingType) {
                InterpolationType.BEZIER -> EasingCurve(InterpolationType.BEZIER, 0.16f, 0.96f, 0.25f, 1f)
                else -> EasingCurve(easingType)
            }

            when (cmd.action.uppercase()) {
                "ADD_TEXT" -> {
                    val newLayer = Layer(
                        id = UUID.randomUUID().toString(),
                        name = cmd.targetLayerName.ifBlank { "AI Title" },
                        type = LayerType.TEXT,
                        startMs = cmd.startMs.coerceIn(0L, comp.durationMs),
                        durationMs = cmd.durationMs.coerceIn(500L, comp.durationMs),
                        trackIndex = layers.size,
                        zOrder = layers.size,
                        transform = Transform(positionY = -0.05f),
                        textProps = TextProperties(
                            text = cmd.textContent.ifBlank { "VYRA EDIT" },
                            fontSizeSp = cmd.valueA.takeIf { it in 18f..96f } ?: 42f,
                            fillColorHex = "#FFFFFF",
                            gradientEndHex = sanitizeHex(cmd.colorHex, "#00E5FF"),
                            useGradient = true,
                            glowIntensity = 0.7f,
                            animatorType = "CHAR_POP"
                        ),
                        keyframes = listOf(
                            Keyframe(property = AnimatedProperty.OPACITY, timeMs = cmd.startMs, value = 0f, easing = curve),
                            Keyframe(property = AnimatedProperty.OPACITY, timeMs = cmd.startMs + 420L, value = 1f),
                            Keyframe(property = AnimatedProperty.SCALE_X, timeMs = cmd.startMs, value = 1.35f, easing = curve),
                            Keyframe(property = AnimatedProperty.SCALE_X, timeMs = cmd.startMs + 500L, value = 1.0f),
                            Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = cmd.startMs, value = 1.35f, easing = curve),
                            Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = cmd.startMs + 500L, value = 1.0f)
                        )
                    )
                    layers.add(newLayer)
                }

                "ADD_SHAPE" -> {
                    layers.add(
                        Layer(
                            id = UUID.randomUUID().toString(),
                            name = cmd.targetLayerName.ifBlank { "AI Shape" },
                            type = LayerType.SHAPE,
                            startMs = cmd.startMs.coerceIn(0L, comp.durationMs),
                            durationMs = cmd.durationMs.coerceIn(500L, comp.durationMs),
                            trackIndex = layers.size,
                            zOrder = layers.size,
                            shapeProps = ShapeProperties(
                                shapeId = "star_0",
                                fillColorHex = sanitizeHex(cmd.colorHex, "#00E5FF"),
                                fillGradientEndHex = "#8B5CF6",
                                useGradient = true
                            ),
                            effects = listOfNotNull(EffectsCatalog.createLayerEffect("deep_glow"))
                        )
                    )
                }

                "ADD_SOLID" -> {
                    layers.add(
                        0,
                        Layer(
                            id = UUID.randomUUID().toString(),
                            name = cmd.targetLayerName.ifBlank { "AI Backdrop" },
                            type = LayerType.SOLID,
                            startMs = 0L,
                            durationMs = comp.durationMs,
                            trackIndex = 0,
                            zOrder = 0,
                            solidColorHex = sanitizeHex(cmd.colorHex, "#0A0B0E")
                        )
                    )
                }

                "ADD_3D_OBJECT" -> {
                    layers.add(
                        Layer(
                            id = UUID.randomUUID().toString(),
                            name = cmd.targetLayerName.ifBlank { "AI 3D Prism" },
                            type = LayerType.MODEL_3D,
                            startMs = cmd.startMs.coerceIn(0L, comp.durationMs),
                            durationMs = cmd.durationMs.coerceIn(1000L, comp.durationMs),
                            trackIndex = layers.size,
                            zOrder = layers.size,
                            model3D = Model3DProperties(
                                primitiveType = "PYRAMID",
                                primaryColorHex = sanitizeHex(cmd.colorHex, "#8B5CF6"),
                                wireframe = true
                            ),
                            keyframes = listOf(
                                Keyframe(property = AnimatedProperty.ROTATION_Y, timeMs = cmd.startMs, value = 0f),
                                Keyframe(property = AnimatedProperty.ROTATION_Y, timeMs = cmd.startMs + cmd.durationMs, value = 360f)
                            )
                        )
                    )
                }

                "ADD_ADJUSTMENT" -> {
                    val fx = EffectsCatalog.createLayerEffect(cmd.effectId) ?: EffectsCatalog.createLayerEffect("color_correction")
                    layers.add(
                        Layer(
                            id = UUID.randomUUID().toString(),
                            name = cmd.targetLayerName.ifBlank { "AI Adjustment" },
                            type = LayerType.ADJUSTMENT,
                            startMs = cmd.startMs.coerceIn(0L, comp.durationMs),
                            durationMs = cmd.durationMs.coerceIn(500L, comp.durationMs),
                            trackIndex = layers.size,
                            zOrder = layers.size,
                            effects = listOfNotNull(fx)
                        )
                    )
                }

                "ADD_EFFECT", "SET_COLOR_GRADE" -> {
                    val fxId = if (cmd.effectId.isNotBlank()) cmd.effectId else "color_correction"
                    val fx = EffectsCatalog.createLayerEffect(fxId) ?: continue
                    val idx = findTargetLayerIndex(layers, cmd.targetLayerName)
                    if (idx >= 0) {
                        val l = layers[idx]
                        layers[idx] = l.copy(effects = l.effects + fx)
                    } else {
                        layers.add(
                            Layer(
                                name = "AI FX Layer",
                                type = LayerType.ADJUSTMENT,
                                startMs = cmd.startMs,
                                durationMs = comp.durationMs,
                                trackIndex = layers.size,
                                zOrder = layers.size,
                                effects = listOf(fx)
                            )
                        )
                    }
                }

                "APPLY_CAMERA_SHAKE" -> {
                    val base = EffectsCatalog.createLayerEffect("camera_shake") ?: continue
                    val tuned = base.copy(
                        params = listOf(
                            EffectParamValue("amplitude", cmd.valueA.coerceIn(0.15f, 1.4f)),
                            EffectParamValue("frequency", cmd.valueB.takeIf { it > 1f } ?: 16f),
                            EffectParamValue("rotAmount", 3.5f)
                        )
                    )
                    val idx = findTargetLayerIndex(layers, cmd.targetLayerName)
                    if (idx >= 0) {
                        val l = layers[idx]
                        layers[idx] = l.copy(effects = l.effects.filterNot { it.effectId == "camera_shake" } + tuned)
                    }
                }

                "APPLY_VELOCITY" -> {
                    val idx = findTargetLayerIndex(layers, cmd.targetLayerName)
                    if (idx >= 0) {
                        val l = layers[idx]
                        val peak = cmd.valueA.coerceIn(1.4f, 4.0f)
                        val velFx = EffectsCatalog.createLayerEffect("speed_ramp")?.copy(
                            params = listOf(EffectParamValue("peakSpeed", peak), EffectParamValue("slowSpeed", 0.35f))
                        )
                        val mbFx = EffectsCatalog.createLayerEffect("motion_blur")
                        val newKfs = l.keyframes + listOf(
                            Keyframe(property = AnimatedProperty.SPEED, timeMs = l.startMs, value = peak, easing = curve),
                            Keyframe(property = AnimatedProperty.SPEED, timeMs = l.startMs + l.durationMs / 2, value = 0.35f, easing = curve),
                            Keyframe(property = AnimatedProperty.SPEED, timeMs = l.endMs, value = 1.2f)
                        )
                        layers[idx] = l.copy(
                            keyframes = newKfs,
                            effects = l.effects + listOfNotNull(velFx, mbFx)
                        )
                    }
                }

                "SYNC_BEATS" -> {
                    val bpm = cmd.valueA.toInt().takeIf { it in 60..200 } ?: 134
                    beatMarkers = AudioEngine.generateGridBeats(comp.durationMs, bpm)
                    val flashFx = EffectsCatalog.createLayerEffect("flash_hit")
                    if (flashFx != null && layers.none { it.effects.any { e -> e.effectId == "flash_hit" } }) {
                        layers.add(
                            Layer(
                                name = "Beat Flash Sync",
                                type = LayerType.ADJUSTMENT,
                                startMs = 0L,
                                durationMs = comp.durationMs,
                                trackIndex = layers.size,
                                zOrder = layers.size,
                                effects = listOf(flashFx)
                            )
                        )
                    }
                }

                "ADD_KEYFRAME_ZOOM" -> {
                    val idx = findTargetLayerIndex(layers, cmd.targetLayerName)
                    if (idx >= 0) {
                        val l = layers[idx]
                        val zoomPeak = cmd.valueA.coerceIn(1.05f, 1.8f)
                        val t0 = cmd.startMs.coerceIn(l.startMs, l.endMs)
                        val t1 = (t0 + cmd.durationMs.coerceIn(220L, 1200L)).coerceAtMost(l.endMs)
                        val kfs = l.keyframes + listOf(
                            Keyframe(property = AnimatedProperty.SCALE_X, timeMs = t0, value = 1f, easing = curve),
                            Keyframe(property = AnimatedProperty.SCALE_X, timeMs = t0 + (t1 - t0) / 3, value = zoomPeak, easing = curve),
                            Keyframe(property = AnimatedProperty.SCALE_X, timeMs = t1, value = 1f),
                            Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = t0, value = 1f, easing = curve),
                            Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = t0 + (t1 - t0) / 3, value = zoomPeak, easing = curve),
                            Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = t1, value = 1f)
                        )
                        layers[idx] = l.copy(keyframes = kfs)
                    }
                }

                "ADD_KEYFRAME_FADE" -> {
                    val idx = findTargetLayerIndex(layers, cmd.targetLayerName)
                    if (idx >= 0) {
                        val l = layers[idx]
                        val kfs = l.keyframes + listOf(
                            Keyframe(property = AnimatedProperty.OPACITY, timeMs = l.startMs, value = 0f, easing = curve),
                            Keyframe(property = AnimatedProperty.OPACITY, timeMs = l.startMs + 600L, value = 1f)
                        )
                        layers[idx] = l.copy(keyframes = kfs)
                    }
                }

                "MOVE_LAYER" -> {
                    val idx = findTargetLayerIndex(layers, cmd.targetLayerName)
                    if (idx >= 0) {
                        val l = layers[idx]
                        layers[idx] = l.copy(startMs = cmd.startMs.coerceIn(0L, comp.durationMs - 300L))
                    }
                }

                "TRIM_LAYER" -> {
                    val idx = findTargetLayerIndex(layers, cmd.targetLayerName)
                    if (idx >= 0) {
                        val l = layers[idx]
                        layers[idx] = l.copy(durationMs = cmd.durationMs.coerceIn(300L, comp.durationMs))
                    }
                }

                "DELETE_LAYER" -> {
                    val idx = findTargetLayerIndex(layers, cmd.targetLayerName)
                    if (idx >= 0 && layers.size > 1) layers.removeAt(idx)
                }
            }
        }

        val reindexed = layers.mapIndexed { idx, layer -> layer.copy(trackIndex = idx, zOrder = idx) }
        comp = comp.copy(layers = reindexed)
        return project.copy(
            compositions = project.compositions.map { if (it.id == comp.id) comp else it },
            beatMarkersMs = beatMarkers,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun applyStyleProfile(project: VyraProject, profile: StyleProfile): VyraProject {
        val comp = project.activeComposition
        val beats = AudioEngine.generateGridBeats(comp.durationMs, profile.bpmTarget)
        val styleEffects = profile.effectIds.mapNotNull { EffectsCatalog.createLayerEffect(it) }
            .map { fx ->
                when (fx.effectId) {
                    "camera_shake" -> fx.copy(params = listOf(EffectParamValue("amplitude", profile.cameraShakeIntensity), EffectParamValue("frequency", 16f), EffectParamValue("rotAmount", 3f)))
                    "color_correction" -> fx.copy(params = listOf(EffectParamValue("contrast", profile.contrastLevel), EffectParamValue("brightness", profile.exposureOffset * 0.3f), EffectParamValue("warmth", 0f)))
                    "hue_saturation" -> fx.copy(params = listOf(EffectParamValue("hue", 0f), EffectParamValue("saturation", profile.saturationLevel), EffectParamValue("lightness", 0f)))
                    "deep_glow", "film_glow", "neon_glow" -> fx.copy(params = fx.params.map { if (it.key == "intensity" || it.key == "exposure") it.copy(value = profile.glowIntensity) else it })
                    else -> fx
                }
            }

        val layers = comp.layers.filterNot { it.name.startsWith("Style:") }.toMutableList()
        layers.add(
            Layer(
                name = "Style: ${profile.name}",
                type = LayerType.ADJUSTMENT,
                startMs = 0L,
                durationMs = comp.durationMs,
                trackIndex = layers.size,
                zOrder = layers.size,
                effects = styleEffects
            )
        )

        // Apply punchy beat-aligned velocity zoom keyframes to the primary hero layer if present
        val heroIdx = layers.indexOfFirst { it.type == LayerType.VIDEO || it.type == LayerType.IMAGE || it.type == LayerType.SHAPE || it.type == LayerType.TEXT }
        if (heroIdx >= 0 && beats.size >= 2) {
            val hero = layers[heroIdx]
            val pulseKfs = mutableListOf<Keyframe>()
            beats.take(6).forEach { b ->
                if (b in hero.startMs..(hero.endMs - 260L)) {
                    pulseKfs.add(Keyframe(property = AnimatedProperty.SCALE_X, timeMs = b, value = profile.zoomPunchScale, easing = profile.velocityCurve))
                    pulseKfs.add(Keyframe(property = AnimatedProperty.SCALE_X, timeMs = b + 240L, value = 1.0f))
                    pulseKfs.add(Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = b, value = profile.zoomPunchScale, easing = profile.velocityCurve))
                    pulseKfs.add(Keyframe(property = AnimatedProperty.SCALE_Y, timeMs = b + 240L, value = 1.0f))
                }
            }
            layers[heroIdx] = hero.copy(keyframes = hero.keyframes + pulseKfs)
        }

        val updatedComp = comp.copy(layers = layers.mapIndexed { i, l -> l.copy(trackIndex = i, zOrder = i) })
        return project.copy(
            compositions = project.compositions.map { if (it.id == updatedComp.id) updatedComp else it },
            beatMarkersMs = beats,
            appliedStyleId = profile.id,
            thumbnailColorHex = profile.accentHex,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private fun findTargetLayerIndex(layers: List<Layer>, targetName: String): Int {
        val exact = layers.indexOfFirst { it.name.equals(targetName, ignoreCase = true) }
        if (exact >= 0) return exact
        val partial = layers.indexOfFirst { it.name.contains(targetName, ignoreCase = true) || targetName.contains(it.name, ignoreCase = true) }
        if (partial >= 0) return partial
        return layers.indexOfFirst { it.type != LayerType.SOLID && it.type != LayerType.AUDIO }
    }

    private fun sanitizeHex(hex: String, fallback: String): String {
        val trimmed = hex.trim()
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(trimmed)) trimmed else fallback
    }
}
