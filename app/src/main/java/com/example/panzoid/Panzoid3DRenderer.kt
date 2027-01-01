package com.example.panzoid

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.PanzoidCameraPreset
import com.example.model.PanzoidMaterialType
import com.example.model.PanzoidObject
import com.example.model.PanzoidObjectType
import com.example.model.PanzoidProject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Shared 1:1 3D Panzoid Composition Renderer powering BOTH the interactive live orbit preview
 * AND real Transparent PNG, PNG Sequence, MP4, and WebM exports.
 */
class Panzoid3DRenderer(private val context: Context) {

    private val spaceGrotesk: Typeface? by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }.getOrNull()
    }
    private val mono: Typeface? by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
    }
    private val inter: Typeface? by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
    }

    fun render(
        canvas: Canvas,
        width: Int,
        height: Int,
        project: PanzoidProject,
        timeMs: Long,
        showCheckerboardForAlpha: Boolean = true,
        userOrbitYawOffset: Float = 0f,
        userOrbitPitchOffset: Float = 0f
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        val tSec = timeMs / 1000f
        val progress = (timeMs.toFloat() / project.durationMs.coerceAtLeast(1000L).toFloat()).coerceIn(0f, 1f)

        // 1. Background (Real alpha clear when transparent!)
        if (project.background.transparent) {
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            if (showCheckerboardForAlpha) {
                drawTransparencyCheckerboard(canvas, w, h)
            }
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            if (project.background.useGradient) {
                bgPaint.shader = LinearGradient(
                    0f, 0f, w, h,
                    safeColor(project.background.colorHex, Color.parseColor("#07090F")),
                    safeColor(project.background.gradientEndHex, Color.parseColor("#16102C")),
                    Shader.TileMode.CLAMP
                )
            } else {
                bgPaint.color = safeColor(project.background.colorHex, Color.parseColor("#07090F"))
            }
            canvas.drawRect(0f, 0f, w, h, bgPaint)
        }

        // 2. Camera Animation Evaluation
        val cam = project.camera
        val m = cam.motionIntensity
        val (camYawAnim, camPitchAnim, camZoomAnim) = when (cam.preset) {
            PanzoidCameraPreset.STATIC -> Triple(0f, 0f, 1f)
            PanzoidCameraPreset.ORBIT_SLOW -> Triple(sin(tSec * 0.9f) * 20f * m, sin(tSec * 0.5f) * 6f * m, 1f)
            PanzoidCameraPreset.CINEMATIC_PUSH -> Triple(sin(tSec * 0.7f) * 14f * m, cos(tSec * 0.5f) * 5f * m, 0.92f + 0.22f * progress * m)
            PanzoidCameraPreset.WHIP_INTRO -> {
                val snap = (1f - (progress * 2.2f).coerceIn(0f, 1f))
                Triple(snap * 48f * m + sin(tSec * 1.4f) * 8f * m, snap * 14f * m, 1.0f + snap * 0.35f * m)
            }
            PanzoidCameraPreset.DRIFT_TILT -> Triple(sin(tSec * 0.8f) * 18f * m, sin(tSec * 0.65f) * 12f * m, 0.98f + sin(tSec * 0.4f) * 0.08f * m)
            PanzoidCameraPreset.PULSE_ZOOM -> Triple(sin(tSec * 1.6f) * 10f * m, 0f, 1f + kotlin.math.abs(sin(tSec * 4.2f)) * 0.18f * m)
        }
        val effectiveYaw = cam.yawDeg + camYawAnim + userOrbitYawOffset
        val effectivePitch = cam.pitchDeg + camPitchAnim + userOrbitPitchOffset
        val baseZoom = (4.2f / cam.posZ.coerceIn(1.8f, 9f)) * camZoomAnim

        // 3. Background Particles
        if (project.particles.enabled) {
            drawParticles(canvas, w, h, project, tSec)
        }

        // 4. Reflective Floor Plane (when non-transparent)
        if (!project.background.transparent && project.lighting.floorReflection > 0.05f) {
            val floorY = h * 0.74f
            val floorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f, floorY, w * 0.48f,
                    intArrayOf(
                        adjustAlpha(safeColor(project.lighting.rimLightColorHex, Color.CYAN), (project.lighting.floorReflection * 90).toInt()),
                        Color.TRANSPARENT
                    ),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawOval(w * 0.08f, floorY - h * 0.08f, w * 0.92f, floorY + h * 0.16f, floorPaint)
        }

        // 5. Render each 3D Object
        for (obj in project.objects) {
            if (!obj.visible) continue
            draw3DObject(canvas, w, h, obj, project, tSec, timeMs, effectiveYaw, effectivePitch, baseZoom)
        }

        // 6. Optical Lens Flare & Vignette (skipped on transparent watermark exports when intensity=0)
        if (project.background.lensFlareIntensity > 0.04f && !project.background.transparent) {
            val fx = w * (0.28f + 0.44f * (0.5f + 0.5f * sin(tSec * 0.6f)))
            val fy = h * 0.3f
            val flarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                shader = RadialGradient(
                    fx, fy, w * 0.28f,
                    intArrayOf(
                        adjustAlpha(safeColor(project.lighting.rimLightColorHex, Color.CYAN), (project.background.lensFlareIntensity * 140).toInt()),
                        Color.TRANSPARENT
                    ),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(fx, fy, w * 0.28f, flarePaint)
        }

        if (project.background.vignetteAmount > 0.04f && !project.background.transparent) {
            val vig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w / 2f, h / 2f, maxOf(w, h) * 0.68f,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb((project.background.vignetteAmount * 200).toInt(), 4, 5, 10)),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, vig)
        }
    }

    private fun draw3DObject(
        canvas: Canvas,
        w: Float,
        h: Float,
        obj: PanzoidObject,
        project: PanzoidProject,
        tSec: Float,
        timeMs: Long,
        camYaw: Float,
        camPitch: Float,
        zoom: Float
    ) {
        val mat = obj.material
        val cx = w / 2f + obj.posX * w * 0.28f
        val cy = h / 2f + obj.posY * h * 0.28f
        val yawRad = Math.toRadians((obj.rotY + obj.spinSpeedY * tSec + camYaw).toDouble()).toFloat()
        val pitchRad = Math.toRadians((obj.rotX + camPitch).toDouble()).toFloat()
        val foreshortenX = cos(yawRad).let { if (kotlin.math.abs(it) < 0.2f) (if (it >= 0f) 0.2f else -0.2f) else it }
        val extrudeDirX = -sin(yawRad)
        val extrudeDirY = sin(pitchRad)

        val unitScale = min(w, h) / 420f * zoom * obj.scale
        val fontSizePx = (obj.fontSize * unitScale).coerceIn(14f, min(w, h) * 0.45f)
        val activeTf = when {
            obj.fontFamily.contains("Mono", true) -> mono
            obj.fontFamily.contains("Inter", true) -> inter
            else -> spaceGrotesk
        } ?: Typeface.DEFAULT_BOLD

        val primaryColor = safeColor(mat.primaryColorHex, Color.CYAN)
        val secondaryColor = safeColor(mat.secondaryColorHex, Color.MAGENTA)
        val alphaInt = (mat.opacity * 255f).toInt().coerceIn(0, 255)

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = activeTf
            textSize = fontSizePx
            letterSpacing = (obj.letterSpacing / 26f).coerceIn(0f, 0.7f)
            textAlign = Paint.Align.CENTER
            alpha = alphaInt
        }

        val textToDraw = obj.text.ifBlank { "VYRA" }
        val baselineY = fontSizePx * 0.34f

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(obj.rotZ)

        // Optional Logo Emblem Geometry Ring for LOGO_3D / WATERMARK_BADGE
        if (obj.type == PanzoidObjectType.LOGO_3D || obj.type == PanzoidObjectType.WATERMARK_BADGE) {
            val ringR = fontSizePx * 1.15f
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (fontSizePx * 0.08f).coerceIn(2f, 10f)
                shader = LinearGradient(-ringR, -ringR, ringR, ringR, primaryColor, secondaryColor, Shader.TileMode.CLAMP)
                alpha = (alphaInt * 0.78f).toInt()
            }
            if (obj.type == PanzoidObjectType.LOGO_3D) {
                canvas.save()
                canvas.scale(foreshortenX, 1f)
                canvas.drawCircle(0f, 0f, ringR, ringPaint)
                canvas.restore()
            } else {
                val padX = textToDraw.length * fontSizePx * 0.36f + fontSizePx * 0.5f
                val padY = fontSizePx * 0.68f
                canvas.drawRoundRect(-padX, -padY, padX, padY, 18f * unitScale, 18f * unitScale, ringPaint)
            }
        }

        // Floor reflection ghost
        if (!project.background.transparent && project.lighting.floorReflection > 0.1f) {
            canvas.save()
            canvas.translate(0f, fontSizePx * 1.5f)
            canvas.scale(foreshortenX, -0.35f)
            val reflP = Paint(basePaint).apply {
                color = primaryColor
                alpha = (project.lighting.floorReflection * alphaInt * 0.25f).toInt()
            }
            canvas.drawText(textToDraw, 0f, baselineY, reflP)
            canvas.restore()
        }

        // Apply horizontal 3D perspective skew/foreshorten
        canvas.scale(foreshortenX, 1f)

        // Deep glow bloom pass
        if (mat.glowIntensity > 0.06f) {
            val glowP = Paint(basePaint).apply {
                color = if (mat.type == PanzoidMaterialType.CHROME) secondaryColor else primaryColor
                alpha = (mat.glowIntensity * alphaInt * 0.65f).toInt().coerceIn(0, 220)
                maskFilter = BlurMaskFilter((fontSizePx * 0.32f * mat.glowIntensity).coerceIn(4f, 64f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawText(textToDraw, 0f, baselineY, glowP)
        }

        // Chromatic aberration fringe
        if (project.background.chromaticAberration > 0.05f) {
            val shift = project.background.chromaticAberration * 10f * unitScale
            canvas.drawText(textToDraw, -shift, baselineY, Paint(basePaint).apply {
                color = Color.argb((alphaInt * 0.38f).toInt(), 255, 35, 90)
            })
            canvas.drawText(textToDraw, shift, baselineY, Paint(basePaint).apply {
                color = Color.argb((alphaInt * 0.38f).toInt(), 0, 235, 255)
            })
        }

        // True 3D Extrusion depth stack shaded by light direction
        val steps = obj.extrudeDepth.toInt().coerceIn(0, 32)
        if (steps > 0) {
            val stepPx = (1.6f * unitScale)
            for (s in steps downTo 1) {
                val ratio = s.toFloat() / steps.toFloat()
                val shade = (0.18f + 0.42f * (1f - ratio) * project.lighting.keyLightIntensity).coerceIn(0.12f, 0.85f)
                val sideCol = darkenColor(if (mat.type == PanzoidMaterialType.GOLD) Color.parseColor("#B45309") else primaryColor, shade)
                val exP = Paint(basePaint).apply {
                    color = sideCol
                    alpha = alphaInt
                }
                canvas.drawText(textToDraw, extrudeDirX * s * stepPx, baselineY + extrudeDirY * s * stepPx + s * stepPx * 0.35f, exP)
            }
        }

        // Front face Material Shader
        val facePaint = Paint(basePaint)
        when (mat.type) {
            PanzoidMaterialType.CHROME -> {
                val sweep = sin(tSec * 2.2f) * fontSizePx
                facePaint.shader = LinearGradient(
                    -fontSizePx * 2f + sweep, -fontSizePx, fontSizePx * 2f + sweep, fontSizePx,
                    intArrayOf(Color.WHITE, Color.parseColor("#94A3B8"), Color.parseColor("#0F172A"), Color.WHITE, primaryColor),
                    floatArrayOf(0f, 0.28f, 0.52f, 0.72f, 1f),
                    Shader.TileMode.MIRROR
                )
            }
            PanzoidMaterialType.GOLD -> {
                val sweep = cos(tSec * 1.8f) * fontSizePx
                facePaint.shader = LinearGradient(
                    -fontSizePx + sweep, -fontSizePx, fontSizePx + sweep, fontSizePx,
                    intArrayOf(Color.parseColor("#FEF9C3"), Color.parseColor("#F59E0B"), Color.parseColor("#78350F"), Color.parseColor("#FDE047")),
                    floatArrayOf(0f, 0.35f, 0.65f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            PanzoidMaterialType.HOLOGRAPHIC -> {
                val shift = sin(tSec * 2.6f) * fontSizePx * 1.4f
                facePaint.shader = LinearGradient(
                    -fontSizePx * 2f + shift, -fontSizePx, fontSizePx * 2f + shift, fontSizePx,
                    intArrayOf(Color.parseColor("#EC4899"), Color.parseColor("#00E5FF"), Color.parseColor("#A78BFA"), Color.parseColor("#FDE047")),
                    null, Shader.TileMode.MIRROR
                )
            }
            PanzoidMaterialType.GLASS -> {
                facePaint.shader = LinearGradient(
                    0f, -fontSizePx, 0f, fontSizePx,
                    intArrayOf(Color.argb(230, 255, 255, 255), adjustAlpha(primaryColor, 140), Color.argb(210, 224, 242, 254)),
                    null, Shader.TileMode.CLAMP
                )
            }
            PanzoidMaterialType.NEON, PanzoidMaterialType.EMISSIVE -> {
                facePaint.shader = LinearGradient(
                    0f, -fontSizePx, 0f, fontSizePx,
                    intArrayOf(Color.WHITE, primaryColor, secondaryColor),
                    null, Shader.TileMode.CLAMP
                )
            }
            PanzoidMaterialType.METALLIC -> {
                facePaint.shader = LinearGradient(
                    -fontSizePx, -fontSizePx, fontSizePx, fontSizePx,
                    intArrayOf(Color.WHITE, primaryColor, darkenColor(primaryColor, 0.45f), secondaryColor),
                    null, Shader.TileMode.CLAMP
                )
            }
            PanzoidMaterialType.MATTE -> {
                facePaint.color = primaryColor
            }
        }
        facePaint.alpha = alphaInt
        canvas.drawText(textToDraw, 0f, baselineY, facePaint)

        // Bevel specular outline
        if (mat.bevelEnabled) {
            val bevel = Paint(basePaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = (1.6f * unitScale).coerceIn(1f, 4f)
                color = Color.argb((mat.reflectionStrength * 185).toInt().coerceIn(40, 210), 255, 255, 255)
            }
            canvas.drawText(textToDraw, 0f, baselineY, bevel)
        }

        canvas.restore()
    }

    private fun drawParticles(canvas: Canvas, w: Float, h: Float, project: PanzoidProject, tSec: Float) {
        val ps = project.particles
        val baseColor = safeColor(ps.colorHex, Color.CYAN)
        val count = ps.count.coerceIn(6, 90)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until count) {
            val seed = i * 137.508f
            val px = ((seed * 3.1f + sin(tSec * ps.speed + i) * 42f) % w + w) % w
            val pyRaw = ((seed * 7.3f - tSec * 70f * ps.speed * (0.4f + (i % 5) * 0.2f)) % h + h) % h
            val r = when (ps.style) {
                "BOKEH" -> (6f + (i % 7) * 4f) * ps.size
                "EMBERS" -> (2.5f + (i % 4) * 1.4f) * ps.size
                else -> (1.8f + (i % 3) * 1.2f) * ps.size
            }
            val alpha = when (ps.style) {
                "BOKEH" -> 38 + (i % 4) * 18
                else -> 120 + (i % 5) * 24
            }
            p.color = adjustAlpha(baseColor, alpha)
            canvas.drawCircle(px, pyRaw, r, p)
        }
    }

    private fun drawTransparencyCheckerboard(canvas: Canvas, w: Float, h: Float) {
        val cell = 24f
        val light = Paint().apply { color = Color.parseColor("#1B1E28") }
        val dark = Paint().apply { color = Color.parseColor("#12141B") }
        var y = 0f
        var row = 0
        while (y < h) {
            var x = 0f
            var col = 0
            while (x < w) {
                canvas.drawRect(x, y, x + cell, y + cell, if ((row + col) % 2 == 0) light else dark)
                x += cell
                col++
            }
            y += cell
            row++
        }
    }

    private fun safeColor(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)

    private fun adjustAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun darkenColor(color: Int, factor: Float): Int =
        Color.rgb(
            (Color.red(color) * factor).toInt().coerceIn(0, 255),
            (Color.green(color) * factor).toInt().coerceIn(0, 255),
            (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        )
}
