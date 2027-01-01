package com.example.engine

import com.example.model.AnimatedProperty
import com.example.model.EasingCurve
import com.example.model.InterpolationType
import com.example.model.Keyframe
import com.example.model.Layer
import com.example.model.LayerEffect
import com.example.model.Transform
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

object AnimationEngine {

    fun evaluateEasing(curve: EasingCurve, rawT: Float): Float {
        val t = rawT.coerceIn(0f, 1f)
        return when (curve.type) {
            InterpolationType.LINEAR -> t
            InterpolationType.HOLD -> if (t < 1f) 0f else 1f
            InterpolationType.EASE_IN -> t * t * t
            InterpolationType.EASE_OUT -> 1f - (1f - t).pow(3)
            InterpolationType.EASE_IN_OUT ->
                if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f
            InterpolationType.OVERSHOOT -> {
                val c1 = 1.70158f
                val c3 = c1 + 1f
                1f + c3 * (t - 1f).pow(3) + c1 * (t - 1f).pow(2)
            }
            InterpolationType.BOUNCE -> easeOutBounce(t)
            InterpolationType.BEZIER -> solveCubicBezier(
                curve.x1.coerceIn(0f, 1f),
                curve.y1.coerceIn(-0.6f, 1.8f),
                curve.x2.coerceIn(0f, 1f),
                curve.y2.coerceIn(-0.6f, 1.8f),
                t
            )
        }
    }

    private fun easeOutBounce(x: Float): Float {
        val n1 = 7.5625f
        val d1 = 2.75f
        return when {
            x < 1f / d1 -> n1 * x * x
            x < 2f / d1 -> {
                val t = x - 1.5f / d1
                n1 * t * t + 0.75f
            }
            x < 2.5f / d1 -> {
                val t = x - 2.25f / d1
                n1 * t * t + 0.9375f
            }
            else -> {
                val t = x - 2.625f / d1
                n1 * t * t + 0.984375f
            }
        }
    }

    /** Newton-Raphson cubic Bézier solver mapping progress x -> eased y. */
    private fun solveCubicBezier(x1: Float, y1: Float, x2: Float, y2: Float, x: Float): Float {
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        var u = x
        for (i in 0 until 8) {
            val bx = sampleBezier(u, x1, x2) - x
            val dbx = sampleBezierDerivative(u, x1, x2)
            if (abs(bx) < 1e-4f || abs(dbx) < 1e-5f) break
            u = (u - bx / dbx).coerceIn(0f, 1f)
        }
        return sampleBezier(u, y1, y2)
    }

    private fun sampleBezier(t: Float, p1: Float, p2: Float): Float {
        val inv = 1f - t
        return 3f * inv * inv * t * p1 + 3f * inv * t * t * p2 + t * t * t
    }

    private fun sampleBezierDerivative(t: Float, p1: Float, p2: Float): Float {
        val inv = 1f - t
        return 3f * inv * inv * p1 + 6f * inv * t * (p2 - p1) + 3f * t * t * (1f - p2)
    }

    fun evaluateProperty(
        keyframes: List<Keyframe>,
        property: AnimatedProperty,
        timeMs: Long,
        fallback: Float
    ): Float {
        val track = keyframes.filter { it.property == property }.sortedBy { it.timeMs }
        if (track.isEmpty()) return fallback
        if (timeMs <= track.first().timeMs) return track.first().value
        if (timeMs >= track.last().timeMs) return track.last().value

        for (i in 0 until track.size - 1) {
            val k0 = track[i]
            val k1 = track[i + 1]
            if (timeMs in k0.timeMs..k1.timeMs) {
                val span = (k1.timeMs - k0.timeMs).coerceAtLeast(1L)
                val rawT = (timeMs - k0.timeMs).toFloat() / span.toFloat()
                if (k0.easing.type == InterpolationType.HOLD) return k0.value
                val eased = evaluateEasing(k0.easing, rawT)
                return k0.value + (k1.value - k0.value) * eased
            }
        }
        return fallback
    }

    fun evaluateEffectParam(
        effect: LayerEffect,
        paramKey: String,
        timeMs: Long,
        fallback: Float = 0f
    ): Float {
        val base = effect.params.firstOrNull { it.key == paramKey }?.value ?: fallback
        val kfs = effect.paramKeyframes.filter { it.paramKey == paramKey }.sortedBy { it.timeMs }
        if (kfs.isEmpty()) return base
        if (timeMs <= kfs.first().timeMs) return kfs.first().value
        if (timeMs >= kfs.last().timeMs) return kfs.last().value
        for (i in 0 until kfs.size - 1) {
            val k0 = kfs[i]
            val k1 = kfs[i + 1]
            if (timeMs in k0.timeMs..k1.timeMs) {
                val span = (k1.timeMs - k0.timeMs).coerceAtLeast(1L)
                val t = (timeMs - k0.timeMs).toFloat() / span.toFloat()
                val eased = evaluateEasing(k0.easing, t)
                return k0.value + (k1.value - k0.value) * eased
            }
        }
        return base
    }

    fun evaluateTransform(
        layer: Layer,
        allLayers: List<Layer>,
        timeMs: Long,
        depth: Int = 0
    ): Transform {
        val kfs = layer.keyframes
        val base = layer.transform
        val local = Transform(
            positionX = evaluateProperty(kfs, AnimatedProperty.POSITION_X, timeMs, base.positionX),
            positionY = evaluateProperty(kfs, AnimatedProperty.POSITION_Y, timeMs, base.positionY),
            positionZ = evaluateProperty(kfs, AnimatedProperty.POSITION_Z, timeMs, base.positionZ),
            scaleX = evaluateProperty(kfs, AnimatedProperty.SCALE_X, timeMs, base.scaleX),
            scaleY = evaluateProperty(kfs, AnimatedProperty.SCALE_Y, timeMs, base.scaleY),
            scaleZ = base.scaleZ,
            rotation = evaluateProperty(kfs, AnimatedProperty.ROTATION, timeMs, base.rotation),
            rotationX = evaluateProperty(kfs, AnimatedProperty.ROTATION_X, timeMs, base.rotationX),
            rotationY = evaluateProperty(kfs, AnimatedProperty.ROTATION_Y, timeMs, base.rotationY),
            opacity = evaluateProperty(kfs, AnimatedProperty.OPACITY, timeMs, base.opacity).coerceIn(0f, 1f),
            anchorX = evaluateProperty(kfs, AnimatedProperty.ANCHOR_X, timeMs, base.anchorX),
            anchorY = evaluateProperty(kfs, AnimatedProperty.ANCHOR_Y, timeMs, base.anchorY),
            skewX = evaluateProperty(kfs, AnimatedProperty.SKEW_X, timeMs, base.skewX),
            skewY = evaluateProperty(kfs, AnimatedProperty.SKEW_Y, timeMs, base.skewY)
        )

        val parentId = layer.parentId ?: return local
        if (depth >= 6) return local
        val parent = allLayers.firstOrNull { it.id == parentId } ?: return local
        val pt = evaluateTransform(parent, allLayers, timeMs, depth + 1)

        val rad = Math.toRadians(pt.rotation.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val sx = local.positionX * pt.scaleX
        val sy = local.positionY * pt.scaleY
        val rx = sx * cosA - sy * sinA
        val ry = sx * sinA + sy * cosA

        return local.copy(
            positionX = pt.positionX + rx,
            positionY = pt.positionY + ry,
            positionZ = pt.positionZ + local.positionZ,
            scaleX = pt.scaleX * local.scaleX,
            scaleY = pt.scaleY * local.scaleY,
            rotation = pt.rotation + local.rotation,
            rotationX = pt.rotationX + local.rotationX,
            rotationY = pt.rotationY + local.rotationY,
            opacity = (pt.opacity * local.opacity).coerceIn(0f, 1f)
        )
    }

    /** Returns camera shake offset (dx, dy, dRotDeg) driven by deterministic multi-sine noise. */
    fun sampleCameraShake(timeMs: Long, intensity: Float, frequencyHz: Float, rotAmount: Float): Triple<Float, Float, Float> {
        if (intensity <= 0.001f) return Triple(0f, 0f, 0f)
        val t = timeMs / 1000f * frequencyHz
        val dx = (sin(t * 2.1f) * 0.6f + sin(t * 4.7f + 1.3f) * 0.4f) * intensity * 0.035f
        val dy = (cos(t * 2.7f + 0.5f) * 0.6f + sin(t * 5.3f + 2.1f) * 0.4f) * intensity * 0.035f
        val dr = sin(t * 1.9f + 0.8f) * intensity * rotAmount
        return Triple(dx, dy, dr)
    }

    fun formatTimecode(ms: Long, fps: Int): String {
        val clamped = ms.coerceAtLeast(0L)
        val totalSeconds = clamped / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val frame = ((clamped % 1000L) * fps.coerceAtLeast(1) / 1000L)
        return "%02d:%02d:%02d".format(minutes, seconds, frame)
    }

    fun motionPathSamples(layer: Layer, allLayers: List<Layer>, steps: Int = 28): List<Pair<Float, Float>> {
        val hasPosKf = layer.keyframes.any { it.property == AnimatedProperty.POSITION_X || it.property == AnimatedProperty.POSITION_Y }
        if (!hasPosKf) return emptyList()
        val end = layer.endMs.coerceAtLeast(layer.startMs + 100L)
        return (0..steps).map { idx ->
            val t = layer.startMs + ((end - layer.startMs) * idx / steps)
            val tf = evaluateTransform(layer, allLayers, t)
            tf.positionX to tf.positionY
        }
    }

    fun springOscillation(timeSec: Float, stiffness: Float, damping: Float): Float {
        val omega = kotlin.math.sqrt(stiffness.coerceAtLeast(1f))
        val zeta = (damping / (2f * omega)).coerceIn(0.05f, 2f)
        return kotlin.math.exp(-zeta * omega * timeSec) * cos(omega * timeSec * 0.9f)
    }

    fun beatPulse(timeMs: Long, beatMarkersMs: List<Long>, decayMs: Long = 220L): Float {
        var peak = 0f
        for (beat in beatMarkersMs) {
            val delta = timeMs - beat
            if (delta in 0..decayMs) {
                val p = 1f - (delta.toFloat() / decayMs.toFloat())
                val curved = p * p
                if (curved > peak) peak = curved
            }
        }
        return peak
    }

    fun phaseRadians(timeMs: Long, speed: Float): Float = ((timeMs / 1000f) * speed * 2f * PI.toFloat())
}
