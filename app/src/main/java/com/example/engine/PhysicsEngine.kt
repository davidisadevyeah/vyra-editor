package com.example.engine

import com.example.model.PhysicsConfig
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

data class BoneNode(
    val x: Float,
    val y: Float,
    val angleDeg: Float
)

/**
 * Lightweight deterministic 2D physics & puppet bone-chain solver integrated with playback time.
 */
object PhysicsEngine {

    fun solveBoneChain(
        config: PhysicsConfig,
        anchorX: Float,
        anchorY: Float,
        segmentLength: Float,
        timeMs: Long,
        parentVelocityX: Float = 0f
    ): List<BoneNode> {
        if (!config.enabled) return emptyList()
        val count = config.boneCount.coerceIn(2, 10)
        val t = timeMs / 1000f
        val omega = sqrt(config.stiffness.coerceAtLeast(10f))
        val dampingRatio = (config.damping / (2f * omega)).coerceIn(0.08f, 1.8f)

        val nodes = ArrayList<BoneNode>(count + 1)
        var cx = anchorX
        var cy = anchorY
        nodes.add(BoneNode(cx, cy, 0f))

        val baseGravityAngle = Math.toRadians(90.0).toFloat()
        for (i in 1..count) {
            val lag = i * 0.14f
            val env = if (config.mode == "SPRING") exp(-dampingRatio * omega * 0.15f) else 1f
            val windSway = sin((t - lag) * (1.8f + config.wind * 0.3f)) * (0.14f + config.wind * 0.04f) * i * env
            val inertia = (-parentVelocityX * 0.015f * i).coerceIn(-0.9f, 0.9f)
            val gravPull = (config.gravity / 9.8f) * 0.25f
            val angle = baseGravityAngle + (windSway + inertia) / (1f + gravPull * 0.5f)
            cx += cos(angle) * segmentLength
            cy += sin(angle) * segmentLength
            // Floor collision handling when enabled
            if (config.collisionEnabled && cy > anchorY + segmentLength * count * 0.92f) {
                cy = anchorY + segmentLength * count * 0.92f
            }
            nodes.add(BoneNode(cx, cy, Math.toDegrees(angle.toDouble()).toFloat()))
        }
        return nodes
    }

    fun evaluateSpringOffset(config: PhysicsConfig, timeMs: Long): Pair<Float, Float> {
        if (!config.enabled) return 0f to 0f
        val t = (timeMs % 2400L) / 1000f
        val osc = AnimationEngine.springOscillation(t, config.stiffness, config.damping)
        val dx = osc * config.wind * 0.008f
        val dy = osc * (config.gravity / 9.8f) * config.bounceFactor * 0.028f
        return dx to dy
    }
}
