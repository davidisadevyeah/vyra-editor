package com.example.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

data class AudioAnalysisResult(
    val durationMs: Long,
    val sampleRate: Int,
    val waveform: List<Float>,
    val beatMarkersMs: List<Long>,
    val estimatedBpm: Float
)

/**
 * Extracts real PCM waveform amplitude envelopes and transient beat markers from local audio/video URIs
 * using Android MediaExtractor + MediaCodec.
 */
object AudioEngine {
    private const val TAG = "VyraAudioEngine"

    suspend fun analyzeAudioUri(
        context: Context,
        uri: Uri,
        bucketCount: Int = 96
    ): AudioAnalysisResult = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex == -1 || format == null) {
                return@withContext AudioAnalysisResult(0L, 44100, emptyList(), emptyList(), 120f)
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 10_000_000L
            val durationMs = (durationUs / 1000L).coerceAtLeast(1000L)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val buckets = FloatArray(bucketCount)
            val counts = IntArray(bucketCount)
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val maxAnalyzeUs = minOf(durationUs, 45_000_000L)

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            val pts = extractor.sampleTime
                            if (size < 0 || pts > maxAnalyzeUs) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 5_000L)
                if (outIdx >= 0) {
                    if (bufferInfo.size > 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null) {
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            val shortCount = bufferInfo.size / 2
                            var peak = 0f
                            val step = max(1, shortCount / 32)
                            var j = 0
                            while (j < shortCount) {
                                val s = outBuf.getShort(bufferInfo.offset + j * 2).toFloat() / 32768f
                                val a = abs(s)
                                if (a > peak) peak = a
                                j += step
                            }
                            val frac = (bufferInfo.presentationTimeUs.toFloat() / maxAnalyzeUs.toFloat()).coerceIn(0f, 0.999f)
                            val bucket = (frac * bucketCount).toInt().coerceIn(0, bucketCount - 1)
                            buckets[bucket] += peak
                            counts[bucket] += 1
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    outputDone = true
                }
            }

            var maxAmp = 0.01f
            val rawWaveform = List(bucketCount) { i ->
                val v = if (counts[i] > 0) buckets[i] / counts[i] else 0f
                if (v > maxAmp) maxAmp = v
                v
            }
            val normWaveform = rawWaveform.map { (it / maxAmp).coerceIn(0.04f, 1f) }
            val beats = detectBeatsFromWaveform(normWaveform, durationMs)
            val bpm = estimateBpm(beats)
            AudioAnalysisResult(durationMs, sampleRate, normWaveform, beats, bpm)
        } catch (e: Exception) {
            Log.e(TAG, "Audio analysis failed", e)
            AudioAnalysisResult(0L, 44100, emptyList(), emptyList(), 120f)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    fun detectBeatsFromWaveform(waveform: List<Float>, durationMs: Long): List<Long> {
        if (waveform.size < 6 || durationMs <= 0L) return emptyList()
        val beats = mutableListOf<Long>()
        val avg = waveform.average().toFloat()
        val threshold = (avg * 1.18f).coerceIn(0.35f, 0.85f)
        val minSpacingMs = 240L
        var lastBeat = -minSpacingMs
        for (i in 1 until waveform.size - 1) {
            val v = waveform[i]
            if (v > threshold && v >= waveform[i - 1] && v >= waveform[i + 1]) {
                val timeMs = (i.toFloat() / waveform.size.toFloat() * durationMs).toLong()
                if (timeMs - lastBeat >= minSpacingMs) {
                    beats.add(timeMs)
                    lastBeat = timeMs
                }
            }
        }
        return beats
    }

    private fun estimateBpm(beats: List<Long>): Float {
        if (beats.size < 3) return 128f
        val intervals = (1 until beats.size).map { (beats[it] - beats[it - 1]).toFloat() }.filter { it in 220f..1200f }
        if (intervals.isEmpty()) return 128f
        val avgMs = intervals.average().toFloat()
        return (60_000f / avgMs).coerceIn(60f, 200f)
    }

    fun generateGridBeats(durationMs: Long, bpm: Int): List<Long> {
        val safeBpm = bpm.coerceIn(60, 220)
        val step = (60_000f / safeBpm).toLong().coerceAtLeast(250L)
        val list = mutableListOf<Long>()
        var t = 0L
        while (t <= durationMs) {
            list.add(t)
            t += step
        }
        return list
    }

    fun placeholderWaveform(samples: Int = 72, seed: Float = 1f): List<Float> =
        List(samples) { i ->
            val x = i.toFloat() / samples.toFloat()
            (0.28f + 0.35f * abs(sin(x * 19f + seed)) + 0.25f * abs(sin(x * 47f + seed * 2f))).coerceIn(0.08f, 0.98f)
        }
}
