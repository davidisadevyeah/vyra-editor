package com.example.importers

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class ReferenceVideoTelemetry(
    val uriString: String,
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val hasAudio: Boolean,
    val extractedFrames: List<Bitmap>,
    val detectedCutTimesMs: List<Long>,
    val averageCutIntervalMs: Long,
    val motionIntensity: Float
)

/**
 * Extracts real frames and measures cut/luminance delta metrics from local reference videos
 * so VYRA Style Lab analyzes authentic visual content (keeping inline Gemini payloads well under 20MB).
 */
object ReferenceVideoProcessor {

    suspend fun extractFrames(
        context: Context,
        uri: Uri,
        displayName: String,
        frameCount: Int = 8
    ): ReferenceVideoTelemetry = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val frames = mutableListOf<Bitmap>()
        var durationMs = 0L
        var width = 1080
        var height = 1920
        var hasAudio = false

        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 5000L
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1080
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1920
            hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"

            val safeCount = frameCount.coerceIn(3, 10)
            for (i in 0 until safeCount) {
                val frac = if (safeCount == 1) 0f else i.toFloat() / (safeCount - 1).toFloat()
                val timeUs = (durationMs * frac * 0.96f * 1000L).toLong().coerceAtLeast(0L)
                val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (raw != null) {
                    val scaled = scaleForAiPayload(raw, maxEdge = 384)
                    frames.add(scaled)
                    if (scaled !== raw) raw.recycle()
                }
            }
        } finally {
            runCatching { retriever.release() }
        }

        // Measure real inter-frame luminance change to detect cuts & motion intensity
        val cutTimes = mutableListOf<Long>()
        var totalDelta = 0f
        var comparisons = 0
        for (i in 1 until frames.size) {
            val delta = meanFrameDelta(frames[i - 1], frames[i])
            totalDelta += delta
            comparisons++
            if (delta > 0.19f) {
                val t = (durationMs * i / frames.size.coerceAtLeast(1))
                cutTimes.add(t)
            }
        }
        val avgDelta = if (comparisons > 0) (totalDelta / comparisons).coerceIn(0f, 1f) else 0.3f
        val avgCutMs = if (cutTimes.size >= 2) {
            (1 until cutTimes.size).map { cutTimes[it] - cutTimes[it - 1] }.average().toLong()
        } else {
            (durationMs / (cutTimes.size + 1).coerceAtLeast(1)).coerceIn(220L, 1800L)
        }

        ReferenceVideoTelemetry(
            uriString = uri.toString(),
            displayName = displayName,
            durationMs = durationMs,
            width = width,
            height = height,
            hasAudio = hasAudio,
            extractedFrames = frames,
            detectedCutTimesMs = cutTimes,
            averageCutIntervalMs = avgCutMs,
            motionIntensity = (avgDelta * 2.2f).coerceIn(0.1f, 1f)
        )
    }

    private fun scaleForAiPayload(src: Bitmap, maxEdge: Int): Bitmap {
        val largest = maxOf(src.width, src.height)
        if (largest <= maxEdge) return src
        val ratio = maxEdge.toFloat() / largest.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun meanFrameDelta(a: Bitmap, b: Bitmap): Float {
        val sampleStep = 16
        val w = minOf(a.width, b.width)
        val h = minOf(a.height, b.height)
        var diff = 0f
        var count = 0
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val pa = a.getPixel(x, y)
                val pb = b.getPixel(x, y)
                val la = (0.299f * ((pa shr 16) and 0xFF) + 0.587f * ((pa shr 8) and 0xFF) + 0.114f * (pa and 0xFF)) / 255f
                val lb = (0.299f * ((pb shr 16) and 0xFF) + 0.587f * ((pb shr 8) and 0xFF) + 0.114f * (pb and 0xFF)) / 255f
                diff += abs(la - lb)
                count++
                x += sampleStep
            }
            y += sampleStep
        }
        return if (count > 0) diff / count else 0f
    }

    fun isYouTubeUrl(url: String): Boolean {
        val lower = url.lowercase().trim()
        return lower.contains("youtube.com/") || lower.contains("youtu.be/")
    }
}
