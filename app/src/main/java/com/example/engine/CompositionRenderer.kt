package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.asAndroidPath
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BlendModeType
import com.example.model.Composition
import com.example.model.Layer
import com.example.model.LayerEffect
import com.example.model.LayerType
import com.example.model.MediaAsset
import com.example.model.ShapeLibrary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Unified 1:1 Android Canvas Composition Renderer shared by BOTH
 * the live interactive preview AND the real MediaCodec MP4 export engine.
 */
class CompositionRenderer(private val context: Context) {

    private val imageCache = LruCache<String, Bitmap>(24)
    private val videoFrameCache = LruCache<String, Bitmap>(32)

    private val spaceGroteskTypeface: Typeface? by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }.getOrNull()
    }
    private val interTypeface: Typeface? by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
    }
    private val monoTypeface: Typeface? by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
    }

    fun clearCaches() {
        imageCache.evictAll()
        videoFrameCache.evictAll()
    }

    fun renderFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        comp: Composition,
        assets: List<MediaAsset>,
        timeMs: Long,
        beatMarkersMs: List<Long> = emptyList(),
        showOverlays: Boolean = false,
        showSafeArea: Boolean = false,
        selectedLayerId: String? = null
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = safeColor(comp.backgroundColorHex, Color.parseColor("#0A0B0E"))
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Check active camera layer for global shake & zoom
        val camLayer = comp.layers.firstOrNull {
            it.type == LayerType.CAMERA && it.visible && timeMs in it.startMs..it.endMs
        }
        val camTransform = camLayer?.let { AnimationEngine.evaluateTransform(it, comp.layers, timeMs) }
        val camShake = camLayer?.camera?.let {
            AnimationEngine.sampleCameraShake(timeMs, it.shakeIntensity, it.shakeFrequency, 3.0f)
        } ?: Triple(0f, 0f, 0f)

        canvas.save()
        if (camTransform != null) {
            canvas.translate(width / 2f, height / 2f)
            canvas.scale(camTransform.scaleX, camTransform.scaleY)
            canvas.rotate(camTransform.rotation + camShake.third)
            canvas.translate(
                -width / 2f + (camTransform.positionX + camShake.first) * width,
                -height / 2f + (camTransform.positionY + camShake.second) * height
            )
        }

        val orderedLayers = comp.layers.sortedBy { it.zOrder }
        val hasSolo = orderedLayers.any { it.solo && it.type != LayerType.AUDIO }

        for (layer in orderedLayers) {
            if (!layer.visible) continue
            if (hasSolo && !layer.solo) continue
            if (timeMs < layer.startMs || timeMs > layer.endMs) continue
            if (layer.type == LayerType.AUDIO || layer.type == LayerType.NULL || layer.type == LayerType.CAMERA) continue

            if (layer.type == LayerType.ADJUSTMENT) {
                renderAdjustmentOverlay(canvas, width, height, layer.effects, timeMs, beatMarkersMs)
                continue
            }

            renderLayer(canvas, width, height, layer, comp.layers, assets, timeMs, beatMarkersMs)

            if (showOverlays && layer.id == selectedLayerId) {
                drawSelectionGizmo(canvas, width, height, layer, comp.layers, timeMs)
            }
        }

        canvas.restore()

        if (showSafeArea) {
            drawSafeAreaGuides(canvas, width, height)
        }
    }

    private fun renderLayer(
        canvas: Canvas,
        width: Int,
        height: Int,
        layer: Layer,
        allLayers: List<Layer>,
        assets: List<MediaAsset>,
        timeMs: Long,
        beatMarkersMs: List<Long>
    ) {
        val tf = AnimationEngine.evaluateTransform(layer, allLayers, timeMs)
        val springOffset = layer.physics?.let { PhysicsEngine.evaluateSpringOffset(it, timeMs) } ?: (0f to 0f)

        // Check camera shake effect on layer
        val shakeEff = layer.effects.firstOrNull { it.enabled && it.effectId == "camera_shake" }
        val (shX, shY, shR) = if (shakeEff != null) {
            val amp = AnimationEngine.evaluateEffectParam(shakeEff, "amplitude", timeMs, 0.4f)
            val freq = AnimationEngine.evaluateEffectParam(shakeEff, "frequency", timeMs, 14f)
            val rot = AnimationEngine.evaluateEffectParam(shakeEff, "rotAmount", timeMs, 2.5f)
            val beatBoost = 1f + AnimationEngine.beatPulse(timeMs, beatMarkersMs, 200L) * 0.6f
            AnimationEngine.sampleCameraShake(timeMs, amp * beatBoost, freq, rot)
        } else Triple(0f, 0f, 0f)

        val cx = width / 2f + (tf.positionX + springOffset.first + shX) * width
        val cy = height / 2f + (tf.positionY + springOffset.second + shY) * height

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(tf.rotation + shR)
        if (tf.skewX != 0f || tf.skewY != 0f) {
            canvas.skew(tf.skewX * 0.01f, tf.skewY * 0.01f)
        }
        canvas.scale(tf.scaleX.coerceAtLeast(0.01f), tf.scaleY.coerceAtLeast(0.01f))

        val colorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = (tf.opacity * 255f).toInt().coerceIn(0, 255)
            xfermode = blendModeXfer(layer.blendMode)
            colorFilter = buildColorMatrixFilter(layer.effects, timeMs)
        }

        // Glow halo backing if deep_glow / neon_glow / saber enabled
        val glowEff = layer.effects.firstOrNull {
            it.enabled && (it.effectId == "deep_glow" || it.effectId == "neon_glow" || it.effectId == "saber" || it.effectId == "film_glow")
        }

        when (layer.type) {
            LayerType.SOLID -> {
                val p = Paint(colorPaint).apply {
                    color = safeColor(layer.solidColorHex, Color.parseColor("#111319"))
                    alpha = (tf.opacity * 255f).toInt().coerceIn(0, 255)
                }
                canvas.drawRect(-width / 2f, -height / 2f, width / 2f, height / 2f, p)
            }

            LayerType.IMAGE -> {
                val asset = assets.firstOrNull { it.id == layer.mediaAssetId }
                val bmp = asset?.let { loadImageBitmap(it.uriString, width) }
                if (bmp != null) {
                    val dst = computeFitRect(bmp.width, bmp.height, width.toFloat(), height.toFloat())
                    drawWithRgbSplit(canvas, layer.effects, timeMs) { ox, oy, tintPaint ->
                        canvas.drawBitmap(bmp, null, RectF(dst.left + ox, dst.top + oy, dst.right + ox, dst.bottom + oy), tintPaint ?: colorPaint)
                    }
                } else {
                    drawMediaPlaceholder(canvas, width * 0.72f, height * 0.42f, "IMAGE", "#0891B2", colorPaint)
                }
            }

            LayerType.VIDEO -> {
                val asset = assets.firstOrNull { it.id == layer.mediaAssetId }
                val localTime = (timeMs - layer.startMs + layer.sourceStartMs).coerceAtLeast(0L)
                val bmp = asset?.let { loadVideoFrame(it.uriString, localTime) }
                if (bmp != null) {
                    val dst = computeFitRect(bmp.width, bmp.height, width.toFloat(), height.toFloat())
                    drawWithRgbSplit(canvas, layer.effects, timeMs) { ox, oy, tintPaint ->
                        canvas.drawBitmap(bmp, null, RectF(dst.left + ox, dst.top + oy, dst.right + ox, dst.bottom + oy), tintPaint ?: colorPaint)
                    }
                } else {
                    drawMediaPlaceholder(canvas, width * 0.78f, height * 0.46f, asset?.name ?: "VIDEO CLIP", "#1D4ED8", colorPaint)
                }
            }

            LayerType.SHAPE -> {
                val sp = layer.shapeProps ?: return
                val sw = width * sp.widthRatio.coerceIn(0.05f, 1.5f)
                val sh = height * sp.heightRatio.coerceIn(0.05f, 1.5f)
                val composePath = ShapeLibrary.buildPath(sp.shapeId, sw, sh, sp.cornerRadius, sp.points, sp.innerRadiusRatio)
                val androidPath = Path(composePath.asAndroidPath())
                androidPath.offset(-sw / 2f, -sh / 2f)

                if (glowEff != null) {
                    val gPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        color = safeColor(sp.fillColorHex, Color.CYAN)
                        alpha = (tf.opacity * 130f).toInt().coerceIn(0, 180)
                        maskFilter = BlurMaskFilter((min(sw, sh) * 0.14f).coerceIn(4f, 60f), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawPath(androidPath, gPaint)
                }

                val fillPaint = Paint(colorPaint).apply {
                    style = Paint.Style.FILL
                    if (sp.useGradient) {
                        shader = LinearGradient(
                            -sw / 2f, -sh / 2f, sw / 2f, sh / 2f,
                            safeColor(sp.fillColorHex, Color.CYAN),
                            safeColor(sp.fillGradientEndHex, Color.MAGENTA),
                            Shader.TileMode.CLAMP
                        )
                    } else {
                        color = safeColor(sp.fillColorHex, Color.CYAN)
                    }
                    alpha = (tf.opacity * 255f).toInt().coerceIn(0, 255)
                }
                canvas.drawPath(androidPath, fillPaint)

                if (sp.strokeWidth > 0f) {
                    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = sp.strokeWidth * (width / 540f)
                        color = safeColor(sp.strokeColorHex, Color.WHITE)
                        alpha = (tf.opacity * 255f).toInt().coerceIn(0, 255)
                    }
                    canvas.drawPath(androidPath, strokePaint)
                }
            }

            LayerType.TEXT -> {
                val tp = layer.textProps ?: return
                val scaleFactor = width / 380f
                val fontSizePx = tp.fontSizeSp * scaleFactor
                val activeTf = when {
                    tp.fontFamily.contains("Mono", true) -> monoTypeface
                    tp.fontFamily.contains("Inter", true) -> interTypeface
                    else -> spaceGroteskTypeface
                } ?: Typeface.DEFAULT_BOLD

                val displayString = applyTextAnimator(tp.text, tp.animatorType, timeMs - layer.startMs, layer.durationMs)
                val lines = displayString.split("\n")
                val paint = Paint(colorPaint).apply {
                    textSize = fontSizePx
                    typeface = activeTf
                    letterSpacing = (tp.letterSpacing / 24f).coerceIn(-0.1f, 0.8f)
                    textAlign = when (tp.alignment) {
                        "LEFT" -> Paint.Align.LEFT
                        "RIGHT" -> Paint.Align.RIGHT
                        else -> Paint.Align.CENTER
                    }
                }
                val lineHeight = fontSizePx * tp.lineSpacing
                val startY = -((lines.size - 1) * lineHeight) / 2f + fontSizePx * 0.35f

                // 3D Extrusion layers
                val extrudeSteps = tp.extrudeDepth.toInt().coerceIn(0, 12)
                if (extrudeSteps > 0) {
                    val exPaint = Paint(paint).apply {
                        color = safeColor("#1E293B", Color.DKGRAY)
                        alpha = (tf.opacity * 200f).toInt().coerceIn(0, 255)
                    }
                    for (step in extrudeSteps downTo 1) {
                        val d = step * (scaleFactor * 1.1f)
                        lines.forEachIndexed { idx, line ->
                            canvas.drawText(line, d, startY + idx * lineHeight + d, exPaint)
                        }
                    }
                }

                // Glow / shadow
                if (tp.glowIntensity > 0.05f || glowEff != null) {
                    val gPaint = Paint(paint).apply {
                        color = safeColor(tp.gradientEndHex, Color.CYAN)
                        alpha = (tf.opacity * (tp.glowIntensity * 170f).coerceIn(40f, 180f)).toInt()
                        maskFilter = BlurMaskFilter((fontSizePx * 0.32f).coerceIn(4f, 48f), BlurMaskFilter.Blur.NORMAL)
                    }
                    lines.forEachIndexed { idx, line ->
                        canvas.drawText(line, 0f, startY + idx * lineHeight, gPaint)
                    }
                }

                // RGB split pass on text
                val rgbEff = layer.effects.firstOrNull { it.enabled && (it.effectId == "rgb_split" || it.effectId == "chromatic_aberration") }
                if (rgbEff != null) {
                    val shift = if (rgbEff.effectId == "rgb_split") {
                        AnimationEngine.evaluateEffectParam(rgbEff, "offsetX", timeMs, 8f) * (width / 720f)
                    } else {
                        AnimationEngine.evaluateEffectParam(rgbEff, "amount", timeMs, 0.35f) * 14f * (width / 720f)
                    }
                    val redP = Paint(paint).apply {
                        color = Color.argb((tf.opacity * 140).toInt(), 255, 40, 80)
                    }
                    val cyanP = Paint(paint).apply {
                        color = Color.argb((tf.opacity * 140).toInt(), 0, 235, 255)
                    }
                    lines.forEachIndexed { idx, line ->
                        canvas.drawText(line, -shift, startY + idx * lineHeight, redP)
                        canvas.drawText(line, shift, startY + idx * lineHeight, cyanP)
                    }
                }

                if (tp.useGradient) {
                    paint.shader = LinearGradient(
                        -width * 0.35f, -fontSizePx, width * 0.35f, fontSizePx,
                        safeColor(tp.fillColorHex, Color.WHITE),
                        safeColor(tp.gradientEndHex, Color.CYAN),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    paint.color = safeColor(tp.fillColorHex, Color.WHITE)
                }
                paint.alpha = (tf.opacity * 255f).toInt().coerceIn(0, 255)
                lines.forEachIndexed { idx, line ->
                    canvas.drawText(line, 0f, startY + idx * lineHeight, paint)
                }

                if (tp.strokeWidth > 0f) {
                    val stPaint = Paint(paint).apply {
                        shader = null
                        style = Paint.Style.STROKE
                        strokeWidth = tp.strokeWidth * scaleFactor * 0.6f
                        color = safeColor(tp.strokeColorHex, Color.CYAN)
                    }
                    lines.forEachIndexed { idx, line ->
                        canvas.drawText(line, 0f, startY + idx * lineHeight, stPaint)
                    }
                }
            }

            LayerType.MODEL_3D -> {
                val m3d = layer.model3D ?: return
                val radius = min(width, height) * 0.2f
                drawProjected3DModel(
                    canvas = canvas,
                    primitive = m3d.primitiveType,
                    radius = radius,
                    rotXDeg = tf.rotationX,
                    rotYDeg = tf.rotationY + (timeMs / 25f),
                    rotZDeg = tf.rotation,
                    color = safeColor(m3d.primaryColorHex, Color.CYAN),
                    opacity = tf.opacity,
                    wireframe = m3d.wireframe,
                    lightAzimuth = m3d.lightAzimuth
                )
            }

            LayerType.GROUP -> {
                val r = min(width, height) * 0.25f
                val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = Color.argb((tf.opacity * 120).toInt(), 99, 102, 241)
                    pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
                }
                canvas.drawRoundRect(-r, -r * 0.7f, r, r * 0.7f, 18f, 18f, gp)
            }

            else -> Unit
        }

        // Puppet bone chain visualization when physics enabled
        val phys = layer.physics
        if (phys != null && phys.enabled && phys.mode != "SPRING") {
            val nodes = PhysicsEngine.solveBoneChain(phys, 0f, -height * 0.08f, height * 0.055f, timeMs)
            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                strokeWidth = 4f
                style = Paint.Style.STROKE
            }
            val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F59E0B")
                style = Paint.Style.FILL
            }
            for (i in 0 until nodes.size - 1) {
                canvas.drawLine(nodes[i].x, nodes[i].y, nodes[i + 1].x, nodes[i + 1].y, bp)
                canvas.drawCircle(nodes[i].x, nodes[i].y, 6f, dotP)
            }
            nodes.lastOrNull()?.let { canvas.drawCircle(it.x, it.y, 7f, dotP) }
        }

        canvas.restore()

        // Layer-scoped screen overlays (flash, glitch, VHS, vignette, light leaks, lens flare)
        if (layer.effects.any { it.enabled }) {
            renderAdjustmentOverlay(canvas, width, height, layer.effects, timeMs, beatMarkersMs)
        }
    }

    private fun renderAdjustmentOverlay(
        canvas: Canvas,
        width: Int,
        height: Int,
        effects: List<LayerEffect>,
        timeMs: Long,
        beatMarkersMs: List<Long>
    ) {
        val w = width.toFloat()
        val h = height.toFloat()
        for (eff in effects) {
            if (!eff.enabled) continue
            when (eff.effectId) {
                "vignette" -> {
                    val amt = AnimationEngine.evaluateEffectParam(eff, "amount", timeMs, 0.45f).coerceIn(0f, 1f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            w / 2f, h / 2f, maxOf(w, h) * 0.72f,
                            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb((amt * 210).toInt(), 4, 5, 10)),
                            floatArrayOf(0f, 0.48f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, p)
                }
                "flash_hit" -> {
                    val pulse = AnimationEngine.beatPulse(timeMs, beatMarkersMs, 240L)
                    if (pulse > 0.02f) {
                        val intensity = AnimationEngine.evaluateEffectParam(eff, "intensity", timeMs, 0.7f)
                        val alpha = (pulse * intensity * 165f).toInt().coerceIn(0, 210)
                        canvas.drawColor(Color.argb(alpha, 235, 248, 255))
                    }
                }
                "light_leaks" -> {
                    val intensity = AnimationEngine.evaluateEffectParam(eff, "intensity", timeMs, 0.5f)
                    val shift = sin(timeMs / 900f) * w * 0.14f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                        shader = RadialGradient(
                            w * 0.18f + shift, h * 0.25f, w * 0.65f,
                            intArrayOf(
                                Color.argb((intensity * 105).toInt().coerceIn(0, 150), 255, 120, 60),
                                Color.argb((intensity * 55).toInt().coerceIn(0, 100), 139, 92, 246),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.45f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, w, h, p)
                }
                "lens_flare" -> {
                    val bright = AnimationEngine.evaluateEffectParam(eff, "brightness", timeMs, 0.8f)
                    val px = AnimationEngine.evaluateEffectParam(eff, "posX", timeMs, 0.65f) * w
                    val py = AnimationEngine.evaluateEffectParam(eff, "posY", timeMs, 0.35f) * h
                    val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                        shader = RadialGradient(
                            px, py, w * 0.35f,
                            intArrayOf(Color.argb((bright * 150).toInt().coerceIn(0, 200), 200, 245, 255), Color.TRANSPARENT),
                            null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(px, py, w * 0.35f, fp)
                    val streakP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb((bright * 120).toInt().coerceIn(0, 180), 0, 229, 255)
                        strokeWidth = h * 0.008f
                        maskFilter = BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawLine(0f, py, w, py, streakP)
                }
                "vhs" -> {
                    val scan = AnimationEngine.evaluateEffectParam(eff, "scanlines", timeMs, 0.5f)
                    val lp = Paint().apply {
                        color = Color.argb((scan * 60).toInt().coerceIn(0, 110), 0, 0, 0)
                        strokeWidth = 2f
                    }
                    var y = 0f
                    while (y < h) {
                        canvas.drawLine(0f, y, w, y, lp)
                        y += 6f
                    }
                }
                "grain", "noise" -> {
                    val amt = AnimationEngine.evaluateEffectParam(eff, "amount", timeMs, 0.25f)
                    val gp = Paint().apply {
                        color = Color.argb((amt * 85).toInt().coerceIn(0, 110), 255, 255, 255)
                    }
                    val seed = (timeMs / 40L).toInt()
                    for (i in 0 until 70) {
                        val rx = ((i * 73 + seed * 37) % 1000) / 1000f * w
                        val ry = ((i * 199 + seed * 89) % 1000) / 1000f * h
                        canvas.drawRect(rx, ry, rx + 2.5f, ry + 2.5f, gp)
                    }
                }
                "glitch" -> {
                    val amt = AnimationEngine.evaluateEffectParam(eff, "amount", timeMs, 0.45f)
                    val frameBucket = (timeMs / 120L).toInt()
                    if (frameBucket % 3 == 0) {
                        val gp = Paint().apply {
                            color = Color.argb((amt * 70).toInt().coerceIn(0, 120), 0, 229, 255)
                        }
                        val barY = ((frameBucket * 197) % 85) / 100f * h
                        canvas.drawRect(0f, barY, w, barY + h * 0.025f, gp)
                        gp.color = Color.argb((amt * 55).toInt().coerceIn(0, 100), 236, 72, 153)
                        canvas.drawRect(w * 0.12f, (barY + h * 0.28f) % h, w, (barY + h * 0.295f) % h, gp)
                    }
                }
                "halation" -> {
                    val amt = AnimationEngine.evaluateEffectParam(eff, "amount", timeMs, 0.6f)
                    val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                        color = Color.argb((amt * 32).toInt().coerceIn(0, 65), 255, 70, 50)
                    }
                    canvas.drawRect(0f, 0f, w, h, hp)
                }
            }
        }
    }

    private fun drawProjected3DModel(
        canvas: Canvas,
        primitive: String,
        radius: Float,
        rotXDeg: Float,
        rotYDeg: Float,
        rotZDeg: Float,
        color: Int,
        opacity: Float,
        wireframe: Boolean,
        lightAzimuth: Float
    ) {
        val verts: List<FloatArray>
        val edges: List<Pair<Int, Int>>
        when (primitive) {
            "PYRAMID" -> {
                verts = listOf(
                    floatArrayOf(0f, -1f, 0f),
                    floatArrayOf(-0.9f, 0.8f, -0.9f),
                    floatArrayOf(0.9f, 0.8f, -0.9f),
                    floatArrayOf(0.9f, 0.8f, 0.9f),
                    floatArrayOf(-0.9f, 0.8f, 0.9f)
                )
                edges = listOf(0 to 1, 0 to 2, 0 to 3, 0 to 4, 1 to 2, 2 to 3, 3 to 4, 4 to 1)
            }
            "TORUS", "SPHERE" -> {
                val pts = mutableListOf<FloatArray>()
                val ed = mutableListOf<Pair<Int, Int>>()
                val rings = 6
                val segs = 12
                for (r in 0 until rings) {
                    val phi = (r.toFloat() / rings) * 2f * PI.toFloat()
                    for (s in 0 until segs) {
                        val theta = (s.toFloat() / segs) * 2f * PI.toFloat()
                        val bigR = if (primitive == "TORUS") 0.85f else 0f
                        val smallR = if (primitive == "TORUS") 0.38f else 0.95f
                        val x = if (primitive == "TORUS") (bigR + smallR * cos(phi)) * cos(theta) else smallR * cos(phi) * sin(theta * 0.5f)
                        val y = smallR * sin(phi)
                        val z = if (primitive == "TORUS") (bigR + smallR * cos(phi)) * sin(theta) else smallR * cos(phi) * cos(theta * 0.5f)
                        pts.add(floatArrayOf(x, y, z))
                        val idx = r * segs + s
                        val nextS = r * segs + ((s + 1) % segs)
                        val nextR = ((r + 1) % rings) * segs + s
                        ed.add(idx to nextS)
                        ed.add(idx to nextR)
                    }
                }
                verts = pts
                edges = ed
            }
            else -> { // CUBE / PRISM / EXTERNAL_GLB proxy
                verts = listOf(
                    floatArrayOf(-1f, -1f, -1f), floatArrayOf(1f, -1f, -1f),
                    floatArrayOf(1f, 1f, -1f), floatArrayOf(-1f, 1f, -1f),
                    floatArrayOf(-1f, -1f, 1f), floatArrayOf(1f, -1f, 1f),
                    floatArrayOf(1f, 1f, 1f), floatArrayOf(-1f, 1f, 1f)
                )
                edges = listOf(
                    0 to 1, 1 to 2, 2 to 3, 3 to 0,
                    4 to 5, 5 to 6, 6 to 7, 7 to 4,
                    0 to 4, 1 to 5, 2 to 6, 3 to 7
                )
            }
        }

        val rx = Math.toRadians(rotXDeg.toDouble())
        val ry = Math.toRadians(rotYDeg.toDouble())
        val rz = Math.toRadians(rotZDeg.toDouble())
        val cx = cos(rx).toFloat(); val sx = sin(rx).toFloat()
        val cy = cos(ry).toFloat(); val sy = sin(ry).toFloat()
        val cz = cos(rz).toFloat(); val sz = sin(rz).toFloat()

        val projected = verts.map { v ->
            var x = v[0]; var y = v[1]; var z = v[2]
            // Y rot
            val tx = x * cy + z * sy
            val tz = -x * sy + z * cy
            x = tx; z = tz
            // X rot
            val ty = y * cx - z * sx
            val tz2 = y * sx + z * cx
            y = ty; z = tz2
            // Z rot
            val tx2 = x * cz - y * sz
            val ty2 = x * sz + y * cz
            x = tx2; y = ty2
            val persp = 3.2f / (3.2f + z)
            floatArrayOf(x * radius * persp, y * radius * persp, z)
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = if (wireframe) 2.5f else 3.5f
            style = Paint.Style.STROKE
            this.color = color
            alpha = (opacity * 225f).toInt().coerceIn(0, 255)
        }

        if (!wireframe && projected.isNotEmpty()) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cos(Math.toRadians(lightAzimuth.toDouble())).toFloat() * radius * 0.3f,
                    -radius * 0.25f,
                    radius * 1.1f,
                    intArrayOf(color, Color.argb((opacity * 80).toInt(), 15, 20, 35)),
                    null, Shader.TileMode.CLAMP
                )
                alpha = (opacity * 120f).toInt()
            }
            canvas.drawCircle(0f, 0f, radius * 0.85f, glowPaint)
        }

        for ((a, b) in edges) {
            val pa = projected[a]
            val pb = projected[b]
            val depthAlpha = ((1f - (pa[2] + pb[2]) * 0.22f) * opacity * 235f).toInt().coerceIn(45, 255)
            linePaint.alpha = depthAlpha
            canvas.drawLine(pa[0], pa[1], pb[0], pb[1], linePaint)
        }
    }

    private fun applyTextAnimator(text: String, animatorType: String, localMs: Long, durationMs: Long): String {
        val progress = (localMs.toFloat() / (durationMs.coerceAtLeast(600L) * 0.35f)).coerceIn(0f, 1f)
        return when (animatorType) {
            "TYPEWRITER" -> {
                val count = (text.length * progress).toInt().coerceIn(0, text.length)
                text.substring(0, count)
            }
            "GLITCH_TEXT" -> {
                if (progress < 0.85f && (localMs / 75L) % 2L == 0L) {
                    val glyphs = "#%/@*X"
                    text.mapIndexed { idx, ch ->
                        if (ch == ' ' || idx < (text.length * progress).toInt()) ch else glyphs[(idx + (localMs / 60L).toInt()) % glyphs.length]
                    }.joinToString("")
                } else text
            }
            else -> text
        }
    }

    private fun drawWithRgbSplit(
        canvas: Canvas,
        effects: List<LayerEffect>,
        timeMs: Long,
        drawBlock: (Float, Float, Paint?) -> Unit
    ) {
        val split = effects.firstOrNull { it.enabled && (it.effectId == "rgb_split" || it.effectId == "chromatic_aberration") }
        if (split == null) {
            drawBlock(0f, 0f, null)
            return
        }
        val offset = if (split.effectId == "rgb_split") {
            AnimationEngine.evaluateEffectParam(split, "offsetX", timeMs, 8f)
        } else {
            AnimationEngine.evaluateEffectParam(split, "amount", timeMs, 0.35f) * 14f
        }
        val tintR = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 120 }
        drawBlock(-offset, 0f, tintR)
        drawBlock(offset, 0f, tintR)
        drawBlock(0f, 0f, null)
    }

    private fun buildColorMatrixFilter(effects: List<LayerEffect>, timeMs: Long): ColorMatrixColorFilter? {
        val active = effects.filter {
            it.enabled && it.effectId in setOf("exposure", "hue_saturation", "color_correction", "lut_grade")
        }
        if (active.isEmpty()) return null
        val cm = ColorMatrix()
        for (eff in active) {
            when (eff.effectId) {
                "exposure" -> {
                    val ev = AnimationEngine.evaluateEffectParam(eff, "ev", timeMs, 0.25f)
                    val mult = Math.pow(2.0, ev.toDouble()).toFloat().coerceIn(0.35f, 2.5f)
                    val m = ColorMatrix()
                    m.setScale(mult, mult, mult, 1f)
                    cm.postConcat(m)
                }
                "hue_saturation" -> {
                    val sat = AnimationEngine.evaluateEffectParam(eff, "saturation", timeMs, 1.15f).coerceIn(0f, 2.5f)
                    val m = ColorMatrix()
                    m.setSaturation(sat)
                    cm.postConcat(m)
                }
                "color_correction" -> {
                    val c = AnimationEngine.evaluateEffectParam(eff, "contrast", timeMs, 1.2f).coerceIn(0.3f, 2.5f)
                    val t = (-0.5f * c + 0.5f) * 255f
                    val m = ColorMatrix(
                        floatArrayOf(
                            c, 0f, 0f, 0f, t,
                            0f, c, 0f, 0f, t,
                            0f, 0f, c, 0f, t,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    cm.postConcat(m)
                }
            }
        }
        return ColorMatrixColorFilter(cm)
    }

    private fun drawMediaPlaceholder(canvas: Canvas, w: Float, h: Float, label: String, colorHex: String, basePaint: Paint) {
        val r = RectF(-w / 2f, -h / 2f, w / 2f, h / 2f)
        val p = Paint(basePaint).apply {
            shader = LinearGradient(r.left, r.top, r.right, r.bottom, safeColor(colorHex, Color.BLUE), Color.parseColor("#111319"), Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(r, 20f, 20f, p)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = safeColor(colorHex, Color.CYAN)
        }
        canvas.drawRoundRect(r, 20f, 20f, st)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (w * 0.08f).coerceIn(16f, 44f)
            textAlign = Paint.Align.CENTER
            typeface = spaceGroteskTypeface ?: Typeface.DEFAULT_BOLD
        }
        canvas.drawText(label, 0f, 8f, tp)
    }

    private fun drawSelectionGizmo(
        canvas: Canvas,
        width: Int,
        height: Int,
        layer: Layer,
        allLayers: List<Layer>,
        timeMs: Long
    ) {
        // Motion path curve
        val pathSamples = AnimationEngine.motionPathSamples(layer, allLayers)
        if (pathSamples.size > 1) {
            val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00E5FF")
                strokeWidth = 2.5f
                style = Paint.Style.STROKE
                pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
            }
            val p = Path()
            pathSamples.forEachIndexed { idx, (px, py) ->
                val x = width / 2f + px * width
                val y = height / 2f + py * height
                if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            canvas.drawPath(p, mp)
        }

        val tf = AnimationEngine.evaluateTransform(layer, allLayers, timeMs)
        val cx = width / 2f + tf.positionX * width
        val cy = height / 2f + tf.positionY * height
        val bw = width * (layer.shapeProps?.widthRatio ?: 0.55f) * tf.scaleX * 0.55f
        val bh = height * (layer.shapeProps?.heightRatio ?: 0.16f) * tf.scaleY * 0.65f

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(tf.rotation)
        val boxP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E5FF")
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }
        canvas.drawRect(-bw, -bh, bw, bh, boxP)
        val hP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFFF")
            style = Paint.Style.FILL
        }
        listOf(-bw to -bh, bw to -bh, bw to bh, -bw to bh).forEach { (hx, hy) ->
            canvas.drawCircle(hx, hy, 6f, hP)
            canvas.drawCircle(hx, hy, 6f, boxP)
        }
        // Anchor crosshair
        canvas.drawCircle(0f, 0f, 8f, boxP)
        canvas.drawLine(-12f, 0f, 12f, 0f, boxP)
        canvas.drawLine(0f, -12f, 0f, 12f, boxP)
        canvas.restore()
    }

    private fun drawSafeAreaGuides(canvas: Canvas, width: Int, height: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 255, 255, 255)
            strokeWidth = 1.5f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(12f, 12f), 0f)
        }
        canvas.drawRect(width * 0.1f, height * 0.1f, width * 0.9f, height * 0.9f, p)
        canvas.drawLine(width / 2f, 0f, width / 2f, height.toFloat(), p)
        canvas.drawLine(0f, height / 2f, width.toFloat(), height / 2f, p)
    }

    private fun loadImageBitmap(uriStr: String, maxSize: Int): Bitmap? {
        imageCache.get(uriStr)?.let { return it }
        return runCatching {
            val uri = Uri.parse(uriStr)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, opts)
                var sample = 1
                while (opts.outWidth / sample > maxSize || opts.outHeight / sample > maxSize) sample *= 2
                context.contentResolver.openInputStream(uri)?.use { stream2 ->
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeStream(stream2, null, decodeOpts)?.also {
                        imageCache.put(uriStr, it)
                    }
                }
            }
        }.getOrNull()
    }

    private fun loadVideoFrame(uriStr: String, timeMs: Long): Bitmap? {
        val bucketMs = (timeMs / 100L) * 100L
        val key = "$uriStr@$bucketMs"
        videoFrameCache.get(key)?.let { return it }
        return runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, Uri.parse(uriStr))
            val bmp = retriever.getFrameAtTime(bucketMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            retriever.release()
            bmp?.also { videoFrameCache.put(key, it) }
        }.getOrNull()
    }

    private fun computeFitRect(bw: Int, bh: Int, tw: Float, th: Float): RectF {
        val scale = minOf(tw / bw.coerceAtLeast(1), th / bh.coerceAtLeast(1))
        val dw = bw * scale
        val dh = bh * scale
        return RectF(-dw / 2f, -dh / 2f, dw / 2f, dh / 2f)
    }

    private fun blendModeXfer(mode: BlendModeType): PorterDuffXfermode? = when (mode) {
        BlendModeType.NORMAL -> null
        BlendModeType.ADD -> PorterDuffXfermode(PorterDuff.Mode.ADD)
        BlendModeType.SCREEN -> PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        BlendModeType.MULTIPLY -> PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
        BlendModeType.OVERLAY -> PorterDuffXfermode(PorterDuff.Mode.OVERLAY)
        BlendModeType.DARKEN -> PorterDuffXfermode(PorterDuff.Mode.DARKEN)
        BlendModeType.LIGHTEN -> PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
        else -> null
    }

    private fun safeColor(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
}
