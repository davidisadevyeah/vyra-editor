package com.example.engine

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Shader
import com.example.model.ChromaKeySettings
import com.example.model.ColorGradeSettings
import com.example.model.CustomLut
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class ScopesData(
    val histR: FloatArray,
    val histG: FloatArray,
    val histB: FloatArray,
    val histLuma: FloatArray,
    val waveformColumns: List<FloatArray>, // 32 columns x 16 luma bins
    val vectorscopePoints: List<Pair<Float, Float>> // normalized -1..1 (Cb, Cr)
)

/**
 * Real pixel-level Color Lab & Green Screen processing engine:
 * - ColorMatrix grading (Exposure, Contrast, Saturation, Temperature, Tint, Lift/Gamma/Gain, HSL)
 * - Real Adobe .cube 3D LUT parser & summary extractor
 * - Live Histogram, Luma Waveform, and Vectorscope computation
 * - Chroma Key with similarity, smoothness, spill suppression, and matte preview
 */
object ColorAndChromaEngine {

    fun parseCubeLut(fileName: String, content: String): Result<CustomLut> = runCatching {
        var title = fileName.substringBeforeLast('.')
        var size = 0
        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0
        var minLuma = 1.0
        var maxLuma = 0.0
        var count = 0

        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            when {
                line.startsWith("TITLE", ignoreCase = true) -> {
                    title = line.substringAfter(' ').trim().removeSurrounding("\"").ifBlank { title }
                }
                line.startsWith("LUT_3D_SIZE", ignoreCase = true) -> {
                    size = line.substringAfter(' ').trim().toIntOrNull() ?: 0
                }
                line.startsWith("DOMAIN_", ignoreCase = true) || line.startsWith("LUT_1D_SIZE", ignoreCase = true) -> Unit
                else -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 3) {
                        val r = parts[0].toFloatOrNull()
                        val g = parts[1].toFloatOrNull()
                        val b = parts[2].toFloatOrNull()
                        if (r != null && g != null && b != null) {
                            rSum += r
                            gSum += g
                            bSum += b
                            val luma = 0.299 * r + 0.587 * g + 0.114 * b
                            if (luma < minLuma) minLuma = luma
                            if (luma > maxLuma) maxLuma = luma
                            count++
                        }
                    }
                }
            }
        }
        require(count > 0) { "No RGB table entries found in .cube file." }
        val rAvg = (rSum / count).toFloat().coerceIn(0.15f, 0.95f)
        val gAvg = (gSum / count).toFloat().coerceIn(0.15f, 0.95f)
        val bAvg = (bSum / count).toFloat().coerceIn(0.15f, 0.95f)
        val baseAvg = 0.5f

        CustomLut(
            name = title,
            title = title,
            size = if (size > 0) size else 17,
            sourceFileName = fileName,
            redGain = (rAvg / baseAvg).coerceIn(0.6f, 1.5f),
            greenGain = (gAvg / baseAvg).coerceIn(0.6f, 1.5f),
            blueGain = (bAvg / baseAvg).coerceIn(0.6f, 1.5f),
            redOffset = ((rAvg - baseAvg) * 32f).coerceIn(-35f, 35f),
            greenOffset = ((gAvg - baseAvg) * 32f).coerceIn(-35f, 35f),
            blueOffset = ((bAvg - baseAvg) * 32f).coerceIn(-35f, 35f),
            contrastHint = ((maxLuma - minLuma).toFloat()).coerceIn(0.75f, 1.4f),
            rawCubeContent = content.take(4096) // compact header/sample stored in DB
        )
    }

    fun applyColorGrade(source: Bitmap, grade: ColorGradeSettings, lut: CustomLut?): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val expMult = 2f.pow(grade.exposure.coerceIn(-2f, 2f))
        val c = grade.contrast.coerceIn(0.2f, 2.2f) * (if (lut != null) 1f + (lut.contrastHint - 1f) * grade.lutIntensity else 1f)
        val t = (-0.5f * c + 0.5f) * 255f

        val lutR = if (lut != null) 1f + (lut.redGain - 1f) * grade.lutIntensity else 1f
        val lutG = if (lut != null) 1f + (lut.greenGain - 1f) * grade.lutIntensity else 1f
        val lutB = if (lut != null) 1f + (lut.blueGain - 1f) * grade.lutIntensity else 1f

        val rGain = expMult * (1f + grade.temperature * 0.28f + grade.gainR * 0.35f) * lutR
        val gGain = expMult * (1f - grade.tint * 0.22f + grade.gainG * 0.35f) * lutG
        val bGain = expMult * (1f - grade.temperature * 0.28f + grade.gainB * 0.35f) * lutB

        val rOff = t + (grade.shadows * 28f + grade.highlights * 18f + grade.liftR * 45f + grade.gammaR * 20f + (grade.curveMidRed - 0.5f) * 60f + (grade.curveMidMaster - 0.5f) * 70f) + (lut?.redOffset ?: 0f) * grade.lutIntensity
        val gOff = t + (grade.shadows * 28f + grade.highlights * 18f + grade.liftG * 45f + grade.gammaG * 20f + (grade.curveMidGreen - 0.5f) * 60f + (grade.curveMidMaster - 0.5f) * 70f) + (lut?.greenOffset ?: 0f) * grade.lutIntensity
        val bOff = t + (grade.shadows * 28f + grade.highlights * 18f + grade.liftB * 45f + grade.gammaB * 20f + (grade.curveMidBlue - 0.5f) * 60f + (grade.curveMidMaster - 0.5f) * 70f) + (lut?.blueOffset ?: 0f) * grade.lutIntensity

        val satMatrix = ColorMatrix().apply { setSaturation((grade.saturation * grade.hslSatScale).coerceIn(0f, 3f)) }
        val gradeMatrix = ColorMatrix(
            floatArrayOf(
                c * rGain, 0f, 0f, 0f, rOff + grade.hslLumShift * 90f,
                0f, c * gGain, 0f, 0f, gOff + grade.hslLumShift * 90f,
                0f, 0f, c * bGain, 0f, bOff + grade.hslLumShift * 90f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        gradeMatrix.preConcat(satMatrix)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(gradeMatrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    fun computeScopes(bitmap: Bitmap): ScopesData {
        val scaled = if (bitmap.width > 160 || bitmap.height > 120) {
            Bitmap.createScaledBitmap(bitmap, 160, 120, false)
        } else bitmap
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        val rBins = FloatArray(64)
        val gBins = FloatArray(64)
        val bBins = FloatArray(64)
        val lBins = FloatArray(64)
        val cols = 32
        val waveform = List(cols) { FloatArray(16) }
        val vectorPoints = ArrayList<Pair<Float, Float>>(240)

        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                val p = pixels[rowOff + x]
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                val luma = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)

                rBins[r / 4]++
                gBins[g / 4]++
                bBins[b / 4]++
                lBins[luma / 4]++

                val col = (x * cols / w).coerceIn(0, cols - 1)
                val bin = (luma / 16).coerceIn(0, 15)
                waveform[col][bin]++

                if ((x + y * 3) % 79 == 0 && vectorPoints.size < 260) {
                    val cb = (-0.1687f * r - 0.3313f * g + 0.5f * b) / 128f
                    val cr = (0.5f * r - 0.4187f * g - 0.0813f * b) / 128f
                    vectorPoints.add(cb.coerceIn(-1f, 1f) to cr.coerceIn(-1f, 1f))
                }
            }
        }

        val maxH = maxOf(rBins.max(), gBins.max(), bBins.max(), lBins.max(), 1f)
        for (i in 0 until 64) {
            rBins[i] /= maxH
            gBins[i] /= maxH
            bBins[i] /= maxH
            lBins[i] /= maxH
        }
        val maxW = waveform.maxOfOrNull { it.max() }?.coerceAtLeast(1f) ?: 1f
        waveform.forEach { col -> for (i in col.indices) col[i] /= maxW }

        return ScopesData(rBins, gBins, bBins, lBins, waveform, vectorPoints)
    }

    fun applyChromaKey(source: Bitmap, settings: ChromaKeySettings): Bitmap {
        val w = source.width
        val h = source.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Draw replacement background first unless matte preview is active
        if (!settings.mattePreview) {
            val bgStart = runCatching { Color.parseColor(settings.replacementBgHex) }.getOrDefault(Color.parseColor("#111319"))
            val bgEnd = runCatching { Color.parseColor(settings.replacementGradientHex) }.getOrDefault(Color.parseColor("#1D4ED8"))
            val bgPaint = Paint().apply {
                shader = if (settings.useGradientBg) {
                    LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), bgStart, bgEnd, Shader.TileMode.CLAMP)
                } else null
                color = bgStart
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        } else {
            canvas.drawColor(Color.BLACK)
        }

        val keyColor = runCatching { Color.parseColor(settings.keyColorHex) }.getOrDefault(Color.GREEN)
        val kR = Color.red(keyColor) / 255f
        val kG = Color.green(keyColor) / 255f
        val kB = Color.blue(keyColor) / 255f
        val keyCb = -0.1687f * kR - 0.3313f * kG + 0.5f * kB
        val keyCr = 0.5f * kR - 0.4187f * kG - 0.0813f * kB

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        val fgPixels = IntArray(w * h)

        val sim = settings.similarity.coerceIn(0.05f, 0.9f)
        val smooth = settings.smoothness.coerceIn(0.02f, 0.5f)
        val spill = settings.spillSuppression.coerceIn(0f, 1f)

        for (i in pixels.indices) {
            val p = pixels[i]
            var r = Color.red(p) / 255f
            var g = Color.green(p) / 255f
            var b = Color.blue(p) / 255f

            val cb = -0.1687f * r - 0.3313f * g + 0.5f * b
            val cr = 0.5f * r - 0.4187f * g - 0.0813f * b
            val dist = sqrt((cb - keyCb) * (cb - keyCb) + (cr - keyCr) * (cr - keyCr))

            val alpha = when {
                !settings.enabled -> 1f
                dist < sim -> 0f
                dist < sim + smooth -> ((dist - sim) / smooth).coerceIn(0f, 1f)
                else -> 1f
            }

            if (settings.mattePreview) {
                val m = (alpha * 255f).roundToInt().coerceIn(0, 255)
                fgPixels[i] = Color.argb(255, m, m, m)
            } else {
                // Spill suppression reduces excess green/blue matching the key hue
                if (spill > 0f && alpha > 0f) {
                    if (kG > kR && kG > kB) {
                        val avgRB = (r + b) * 0.5f
                        if (g > avgRB) g -= (g - avgRB) * spill
                    } else if (kB > kR && kB > kG) {
                        val avgRG = (r + g) * 0.5f
                        if (b > avgRG) b -= (b - avgRG) * spill
                    }
                }
                fgPixels[i] = Color.argb(
                    (alpha * 255f).roundToInt().coerceIn(0, 255),
                    (r * 255f).roundToInt().coerceIn(0, 255),
                    (g * 255f).roundToInt().coerceIn(0, 255),
                    (b * 255f).roundToInt().coerceIn(0, 255)
                )
            }
        }

        val fgBmp = Bitmap.createBitmap(fgPixels, w, h, Bitmap.Config.ARGB_8888)
        canvas.drawBitmap(fgBmp, 0f, 0f, null)
        fgBmp.recycle()
        return out
    }

    /** Creates a clean high-res test studio portrait/green-screen frame if user has not picked media yet. */
    fun createSampleFrame(width: Int = 480, height: Int = 270, greenScreen: Boolean = false): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (greenScreen) {
            c.drawColor(Color.parseColor("#08D64A"))
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1D263B") }
            c.drawRoundRect(width * 0.34f, height * 0.48f, width * 0.66f, height * 0.99f, 42f, 42f, bodyPaint)
            val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E8BE9E") }
            c.drawCircle(width * 0.5f, height * 0.33f, height * 0.17f, headPaint)
            val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#00E5FF") }
            c.drawRoundRect(width * 0.40f, height * 0.62f, width * 0.60f, height * 0.66f, 8f, 8f, accent)
        } else {
            val bg = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(Color.parseColor("#0D1B2A"), Color.parseColor("#1B263B"), Color.parseColor("#772F4B"), Color.parseColor("#E09F3E")),
                    null, Shader.TileMode.CLAMP
                )
            }
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)
            val orb = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#00E5FF") }
            c.drawCircle(width * 0.28f, height * 0.42f, height * 0.22f, orb)
            val orb2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F59E0B") }
            c.drawCircle(width * 0.68f, height * 0.58f, height * 0.19f, orb2)
            val skin = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6BCA0") }
            c.drawCircle(width * 0.5f, height * 0.48f, height * 0.14f, skin)
        }
        return bmp
    }
}
