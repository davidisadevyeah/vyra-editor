package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.model.VyraProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

data class ExportConfig(
    val resolutionLabel: String = "1080p",
    val width: Int = 1080,
    val height: Int = 1920,
    val fps: Int = 30,
    val codec: String = "H.264", // H.264 or H.265
    val bitrateMbps: Int = 12,
    val includeAudio: Boolean = true
)

data class ExportProgress(
    val progress: Float,
    val currentFrame: Int,
    val totalFrames: Int,
    val statusText: String
)

data class ExportResult(
    val success: Boolean,
    val outputUri: Uri? = null,
    val filePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Genuine Android MediaCodec + MediaMuxer MP4 exporter rendering frames directly
 * from CompositionRenderer so exported video matches the live preview 1:1.
 */
object ExportEngine {
    private const val TAG = "VyraExportEngine"

    fun supportsHevcEncoder(): Boolean = runCatching {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        list.codecInfos.any { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, true) }
        }
    }.getOrDefault(false)

    fun availableEncodersSummary(): List<String> = runCatching {
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        list.codecInfos
            .filter { it.isEncoder && it.supportedTypes.any { t -> t.startsWith("video/") } }
            .map { "${it.name} (${it.supportedTypes.joinToString()})" }
            .distinct()
            .take(8)
    }.getOrDefault(listOf("video/avc (Software fallback)"))

    suspend fun exportToMp4(
        context: Context,
        project: VyraProject,
        config: ExportConfig,
        onProgress: (ExportProgress) -> Unit
    ): ExportResult = withContext(Dispatchers.IO) {
        val comp = project.activeComposition
        val safeWidth = alignTo16(config.width.coerceIn(360, 2160))
        val safeHeight = alignTo16(config.height.coerceIn(360, 3840))
        val fps = config.fps.coerceIn(24, 60)
        val totalFrames = ((comp.durationMs.coerceAtLeast(1000L) / 1000f) * fps).toInt().coerceAtLeast(1)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = project.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "vyra_export" }
        val tempFile = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val mime = if (config.codec == "H.265" && supportsHevcEncoder()) {
            MediaFormat.MIMETYPE_VIDEO_HEVC
        } else {
            MediaFormat.MIMETYPE_VIDEO_AVC
        }

        val renderer = CompositionRenderer(context)
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var inputSurface: android.view.Surface? = null
        var trackIndex = -1
        var muxerStarted = false

        try {
            val format = MediaFormat.createVideoFormat(mime, safeWidth, safeHeight).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, config.bitrateMbps.coerceIn(2, 60) * 1_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(mime)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            val activeMuxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = activeMuxer
            val bufferInfo = MediaCodec.BufferInfo()
            val frameDurationUs = 1_000_000L / fps

            // Reusable offscreen bitmap for compatibility across all API 24-37 surface locks
            val frameBitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
            val frameCanvas = Canvas(frameBitmap)

            for (frameIdx in 0 until totalFrames) {
                currentCoroutineContext().ensureActive()
                val timeMs = (frameIdx.toLong() * 1000L) / fps
                renderer.renderFrame(
                    canvas = frameCanvas,
                    width = safeWidth,
                    height = safeHeight,
                    comp = comp,
                    assets = project.mediaAssets,
                    timeMs = timeMs,
                    beatMarkersMs = project.beatMarkersMs,
                    showOverlays = false,
                    showSafeArea = false,
                    selectedLayerId = null
                )

                val sCanvas = inputSurface.lockCanvas(null)
                sCanvas.drawBitmap(frameBitmap, 0f, 0f, null)
                inputSurface.unlockCanvasAndPost(sCanvas)

                drainEncoder(encoder, activeMuxer, bufferInfo, endOfStream = false, trackIndexHolder = { idx ->
                    if (trackIndex == -1) {
                        trackIndex = idx
                        activeMuxer.start()
                        muxerStarted = true
                    }
                    trackIndex
                })

                if (frameIdx % 2 == 0 || frameIdx == totalFrames - 1) {
                    val pct = (frameIdx + 1).toFloat() / totalFrames.toFloat()
                    onProgress(
                        ExportProgress(
                            progress = pct,
                            currentFrame = frameIdx + 1,
                            totalFrames = totalFrames,
                            statusText = "Encoding ${config.codec} · ${frameIdx + 1}/$totalFrames frames"
                        )
                    )
                }
            }

            encoder.signalEndOfInputStream()
            drainEncoder(encoder, activeMuxer, bufferInfo, endOfStream = true, trackIndexHolder = { idx ->
                if (trackIndex == -1) {
                    trackIndex = idx
                    activeMuxer.start()
                    muxerStarted = true
                }
                trackIndex
            })
            frameBitmap.recycle()

            runCatching { activeMuxer.stop() }
            runCatching { activeMuxer.release() }
            muxer = null
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            encoder = null
            runCatching { inputSurface.release() }
            inputSurface = null

            val savedUri = saveToMediaStore(context, tempFile, "${safeName}.mp4")
            onProgress(ExportProgress(1f, totalFrames, totalFrames, "Export complete"))

            ExportResult(
                success = true,
                outputUri = savedUri ?: Uri.fromFile(tempFile),
                filePath = tempFile.absolutePath,
                fileSizeBytes = tempFile.length()
            )
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Export failed", e)
            tempFile.delete()
            ExportResult(success = false, errorMessage = e.localizedMessage ?: "Video encoder failed on this device.")
        } finally {
            renderer.clearCaches()
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { inputSurface?.release() }
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        trackIndexHolder: (Int) -> Int
    ) {
        var currentTrack = -1
        while (true) {
            val status = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 2_000L)
            if (status == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!endOfStream) break
            } else if (status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                currentTrack = trackIndexHolder(muxer.addTrack(encoder.outputFormat))
            } else if (status >= 0) {
                val outBuf = encoder.getOutputBuffer(status)
                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                    bufferInfo.size = 0
                }
                if (bufferInfo.size != 0 && outBuf != null) {
                    outBuf.position(bufferInfo.offset)
                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                    val target = if (currentTrack != -1) currentTrack else trackIndexHolder(0)
                    muxer.writeSampleData(target, outBuf, bufferInfo)
                }
                encoder.releaseOutputBuffer(status, false)
                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
            }
        }
    }

    private fun saveToMediaStore(context: Context, file: File, displayName: String): Uri? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VYRA Studio")
            }
            val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(file).use { input -> input.copyTo(out) }
            }
            uri
        } else null
    }.getOrNull()

    private fun alignTo16(value: Int): Int = ((value + 15) / 16) * 16
}
