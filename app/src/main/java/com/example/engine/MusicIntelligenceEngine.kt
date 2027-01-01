package com.example.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.MusicEnergyPoint
import com.example.model.MusicIntelReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Real on-device PCM audio analyzer using MediaExtractor + MediaCodec.
 * Detects BPM, beats, kicks (low band), snares (mid/high transient), drops, build-ups,
 * pauses, vocal presence heuristic, and energy curve.
 */
object MusicIntelligenceEngine {

    suspend fun analyzeAudioUri(
        context: Context,
        uri: Uri,
        maxAnalyzeMs: Long = 90_000L
    ): Result<MusicIntelReport> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = resolveName(context, uri)
            val extractor = MediaExtractor()
            extractor.setDataSource(context, uri, null)

            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            require(audioTrackIndex >= 0 && format != null) { "No audio track found in the selected file." }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            val channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 1
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L
            val maxUs = maxAnalyzeMs * 1000L

            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val windowSamples = (sampleRate * 0.05).toInt().coerceAtLeast(512) // 50ms analysis frames
            val energyFrames = mutableListOf<MusicEnergyPoint>()

            var accSq = 0.0
            var accBass = 0.0
            var accTreble = 0.0
            var prevSample = 0f
            var prevBass = 0f
            var count = 0
            var frameIndex = 0
            var inputDone = false
            var outputDone = false
            val info = MediaCodec.BufferInfo()

            try {
                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(10_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx) ?: continue
                            val read = extractor.readSampleData(inBuf, 0)
                            val sampleTimeUs = extractor.sampleTime
                            if (read < 0 || sampleTimeUs > maxUs) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, read, sampleTimeUs, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortBuf = outBuf.order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            var i = 0
                            while (i < shortBuf.remaining()) {
                                var mono = 0f
                                var c = 0
                                while (c < channelCount && i < shortBuf.remaining()) {
                                    mono += shortBuf.get(i++) / 32768f
                                    c++
                                }
                                mono /= channelCount
                                // Simple one-pole low-pass for bass energy, high-pass delta for treble/snare
                                val lp = prevBass + 0.08f * (mono - prevBass)
                                val hp = mono - prevSample
                                prevBass = lp
                                prevSample = mono

                                accSq += (mono * mono).toDouble()
                                accBass += (lp * lp).toDouble()
                                accTreble += (hp * hp).toDouble()
                                count++

                                if (count >= windowSamples) {
                                    val rms = sqrt(accSq / count).toFloat()
                                    val bass = sqrt(accBass / count).toFloat()
                                    val treble = sqrt(accTreble / count).toFloat()
                                    val mid = max(0f, rms - (bass * 0.6f + treble * 0.4f))
                                    energyFrames.add(
                                        MusicEnergyPoint(
                                            timeMs = frameIndex * 50L,
                                            energy = rms,
                                            bass = bass,
                                            mid = mid,
                                            treble = treble
                                        )
                                    )
                                    frameIndex++
                                    accSq = 0.0
                                    accBass = 0.0
                                    accTreble = 0.0
                                    count = 0
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            } finally {
                runCatching { codec.stop() }
                runCatching { codec.release() }
                runCatching { extractor.release() }
            }

            if (energyFrames.isEmpty()) {
                error("Could not decode PCM frames from this audio file.")
            }

            val peakRms = energyFrames.maxOf { it.energy }.coerceAtLeast(0.001f)
            val peakBass = energyFrames.maxOf { it.bass }.coerceAtLeast(0.001f)
            val peakTreble = energyFrames.maxOf { it.treble }.coerceAtLeast(0.001f)
            val normFrames = energyFrames.map {
                it.copy(
                    energy = (it.energy / peakRms).coerceIn(0f, 1f),
                    bass = (it.bass / peakBass).coerceIn(0f, 1f),
                    mid = (it.mid / peakRms).coerceIn(0f, 1f),
                    treble = (it.treble / peakTreble).coerceIn(0f, 1f)
                )
            }

            val avgRms = normFrames.map { it.energy }.average().toFloat()
            val kicksMs = mutableListOf<Long>()
            val snaresMs = mutableListOf<Long>()
            val beatsMs = mutableListOf<Long>()
            val dropsMs = mutableListOf<Long>()
            val buildUpsMs = mutableListOf<Long>()
            val pausesMs = mutableListOf<Long>()
            val vocalsMs = mutableListOf<Long>()

            var lastKick = -500L
            var lastSnare = -500L
            var lastBeat = -350L
            var lastDrop = -4000L

            for (i in 2 until normFrames.size - 1) {
                val f = normFrames[i]
                val prev = normFrames[i - 1]
                val prevAvg = (normFrames[i - 2].energy + prev.energy) / 2f

                // Kick onset (low-band jump)
                if (f.bass - prev.bass > 0.22f && f.bass > 0.55f && f.timeMs - lastKick >= 260L) {
                    kicksMs.add(f.timeMs)
                    lastKick = f.timeMs
                }
                // Snare / transient onset (treble jump)
                if (f.treble - prev.treble > 0.20f && f.treble > 0.45f && f.timeMs - lastSnare >= 240L) {
                    snaresMs.add(f.timeMs)
                    lastSnare = f.timeMs
                }
                // Combined beat marker
                if (f.energy - prevAvg > 0.16f && f.energy > avgRms * 1.05f && f.timeMs - lastBeat >= 270L) {
                    beatsMs.add(f.timeMs)
                    lastBeat = f.timeMs
                }
                // Drop detection: strong rise in sustained energy & bass vs preceding 1s window
                if (i >= 20 && f.timeMs - lastDrop >= 4000L) {
                    val before = normFrames.subList(i - 20, i - 2).map { it.energy }.average().toFloat()
                    val now = normFrames.subList(i, min(normFrames.size, i + 8)).map { it.energy }.average().toFloat()
                    if (now - before > 0.30f && now > 0.65f && f.bass > 0.55f) {
                        dropsMs.add(f.timeMs)
                        buildUpsMs.add((f.timeMs - 2000L).coerceAtLeast(0L))
                        lastDrop = f.timeMs
                    }
                }
                // Pause / silence break
                if (f.energy < 0.10f && (pausesMs.isEmpty() || f.timeMs - pausesMs.last() > 1200L)) {
                    pausesMs.add(f.timeMs)
                }
                // Vocal presence heuristic (mid-band dominant over extreme bass/treble)
                if (f.mid > 0.45f && f.mid > f.bass * 0.9f && (vocalsMs.isEmpty() || f.timeMs - vocalsMs.last() > 1500L)) {
                    vocalsMs.add(f.timeMs)
                }
            }

            // Estimate BPM from inter-beat interval histogram (70..190 BPM)
            val allOnsets = (kicksMs + beatsMs).sorted()
            val intervals = mutableListOf<Long>()
            for (i in 1 until allOnsets.size) {
                val d = allOnsets[i] - allOnsets[i - 1]
                if (d in 280L..1200L) intervals.add(d)
            }
            val estimatedBpm: Int
            val confidence: Float
            if (intervals.size >= 4) {
                val buckets = mutableMapOf<Int, Int>()
                for (d in intervals) {
                    var bpm = (60_000.0 / d).toInt()
                    while (bpm < 80) bpm *= 2
                    while (bpm > 180) bpm /= 2
                    val rounded = (bpm / 2) * 2
                    buckets[rounded] = (buckets[rounded] ?: 0) + 1
                }
                val best = buckets.maxByOrNull { it.value }
                estimatedBpm = best?.key ?: 128
                confidence = ((best?.value ?: 1).toFloat() / intervals.size).coerceIn(0.25f, 0.98f)
            } else {
                estimatedBpm = 128
                confidence = 0.25f
            }

            // Downsample curve to max 160 points for smooth Compose rendering & Room storage
            val step = max(1, normFrames.size / 160)
            val sampledCurve = normFrames.filterIndexed { idx, _ -> idx % step == 0 }

            MusicIntelReport(
                sourceName = fileName,
                durationMs = if (durationUs > 0L) durationUs / 1000L else (normFrames.last().timeMs + 50L),
                bpm = estimatedBpm,
                confidence = confidence,
                beatsMs = beatsMs.ifEmpty { generateFallbackGrid(estimatedBpm, normFrames.last().timeMs) },
                kicksMs = kicksMs,
                snaresMs = snaresMs,
                dropsMs = dropsMs,
                buildUpsMs = buildUpsMs,
                pausesMs = pausesMs,
                vocalSegmentsMs = vocalsMs,
                energyCurve = sampledCurve,
                peakRms = peakRms,
                averageRms = avgRms
            )
        }
    }

    private fun generateFallbackGrid(bpm: Int, durationMs: Long): List<Long> {
        val interval = (60_000.0 / bpm.coerceIn(60, 200)).toLong().coerceAtLeast(250L)
        val out = mutableListOf<Long>()
        var t = 0L
        while (t <= durationMs) {
            out.add(t)
            t += interval
        }
        return out
    }

    private fun resolveName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0).orEmpty().ifBlank { "Audio Track" }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Audio Track"
    }
}
