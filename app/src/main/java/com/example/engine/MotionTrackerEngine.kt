package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.model.MotionTrackData
import com.example.model.TrackPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Real on-device block-matching SAD (Sum of Absolute Differences) motion tracker.
 * Tracks a selected normalized point (x, y) across sampled video frames.
 */
object MotionTrackerEngine {

    suspend fun trackVideoPoint(
        context: Context,
        videoUri: Uri,
        startNormX: Float,
        startNormY: Float,
        sampleCount: Int = 18
    ): Result<MotionTrackData> = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, videoUri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(500L) ?: 5000L

            val points = mutableListOf<TrackPoint>()
            val patchRadius = 5
            val searchRadius = 14
            var prevGray: IntArray? = null
            var curW = 128
            var curH = 72
            var cx = (startNormX * (curW - 1)).toInt().coerceIn(patchRadius, curW - patchRadius - 1)
            var cy = (startNormY * (curH - 1)).toInt().coerceIn(patchRadius, curH - patchRadius - 1)

            try {
                for (i in 0 until sampleCount) {
                    val timeMs = (durationMs * i) / max(1, sampleCount - 1)
                    val frame = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: continue
                    val scaled = Bitmap.createScaledBitmap(frame, curW, curH, false)
                    val gray = toGray(scaled)
                    scaled.recycle()
                    if (frame != scaled) frame.recycle()

                    if (prevGray == null) {
                        prevGray = gray
                        points.add(TrackPoint(timeMs, startNormX, startNormY, 1f))
                        continue
                    }

                    // Search neighborhood around previous center for best SAD match
                    var bestX = cx
                    var bestY = cy
                    var bestSad = Long.MAX_VALUE
                    val maxPatchSad = ((patchRadius * 2 + 1) * (patchRadius * 2 + 1) * 255L).coerceAtLeast(1L)

                    val minX = max(patchRadius, cx - searchRadius)
                    val maxX = min(curW - patchRadius - 1, cx + searchRadius)
                    val minY = max(patchRadius, cy - searchRadius)
                    val maxY = min(curH - patchRadius - 1, cy + searchRadius)

                    for (sy in minY..maxY step 2) {
                        for (sx in minX..maxX step 2) {
                            var sad = 0L
                            for (dy in -patchRadius..patchRadius step 2) {
                                val pRow = (cy + dy) * curW + cx
                                val sRow = (sy + dy) * curW + sx
                                for (dx in -patchRadius..patchRadius step 2) {
                                    sad += abs(prevGray[pRow + dx] - gray[sRow + dx])
                                }
                            }
                            if (sad < bestSad) {
                                bestSad = sad
                                bestX = sx
                                bestY = sy
                            }
                        }
                    }

                    val confidence = (1f - (bestSad.toFloat() / (maxPatchSad * 0.25f))).coerceIn(0.1f, 1f)
                    cx = bestX
                    cy = bestY
                    prevGray = gray
                    points.add(
                        TrackPoint(
                            timeMs = timeMs,
                            x = (cx.toFloat() / (curW - 1)).coerceIn(0f, 1f),
                            y = (cy.toFloat() / (curH - 1)).coerceIn(0f, 1f),
                            confidence = confidence
                        )
                    )
                }
            } finally {
                runCatching { retriever.release() }
            }

            require(points.isNotEmpty()) { "Could not read frames from the selected video." }
            MotionTrackData(label = "SAD Track (${points.size} pts)", points = points)
        }
    }

    fun smoothTrack(track: MotionTrackData, smoothing: Float): MotionTrackData {
        val alpha = (1f - smoothing.coerceIn(0f, 0.92f)).coerceIn(0.08f, 1f)
        if (track.points.size < 2) return track
        val smoothed = mutableListOf(track.points.first())
        for (i in 1 until track.points.size) {
            val prev = smoothed.last()
            val curr = track.points[i]
            smoothed.add(
                curr.copy(
                    x = prev.x + (curr.x - prev.x) * alpha,
                    y = prev.y + (curr.y - prev.y) * alpha
                )
            )
        }
        return track.copy(points = smoothed, smoothing = smoothing)
    }

    private fun toGray(bmp: Bitmap): IntArray {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)
        for (i in px.indices) {
            val p = px[i]
            out[i] = (0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)).toInt()
        }
        return out
    }
}
