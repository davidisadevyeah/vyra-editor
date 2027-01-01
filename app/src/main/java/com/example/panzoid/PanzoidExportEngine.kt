package com.example.panzoid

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
import com.example.model.PanzoidExportFormat
import com.example.model.PanzoidProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class PanzoidExportResult(
    val success: Boolean,
    val format: PanzoidExportFormat,
    val outputUri: Uri? = null,
    val filePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val message: String = ""
)

object PanzoidExportEngine {
    private const val TAG = "PanzoidExport"

    fun supportsWebmEncoder(): Boolean = runCatching {
        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        codecs.any { info ->
            info.isEncoder && info.supportedTypes.any {
                it.equals(MediaFormat.MIMETYPE_VIDEO_VP8, true) || it.equals(MediaFormat.MIMETYPE_VIDEO_VP9, true)
            }
        }
    }.getOrDefault(false)

    suspend fun export(
        context: Context,
        project: PanzoidProject,
        format: PanzoidExportFormat,
        renderTimeMs: Long = 600L,
        highResScale: Float = 1.0f,
        onProgress: (Float, String) -> Unit
    ): PanzoidExportResult = withContext(Dispatchers.IO) {
        val safeW = alignTo16((project.width * highResScale).toInt().coerceIn(480, 2160))
        val safeH = alignTo16((project.height * highResScale).toInt().coerceIn(480, 2160))
        val safeName = project.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "panzoid_vyra" }
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val renderer = Panzoid3DRenderer(context)

        try {
            when (format) {
                PanzoidExportFormat.TRANSPARENT_PNG -> {
                    onProgress(0.3f, "Rendering transparent PNG (${safeW}×${safeH})...")
                    val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    val alphaProject = project.copy(background = project.background.copy(transparent = true))
                    renderer.render(canvas, safeW, safeH, alphaProject, renderTimeMs, showCheckerboardForAlpha = false)
                    val outFile = File(exportsDir, "${safeName}_alpha.png")
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    }
                    bmp.recycle()
                    val savedUri = saveImageToMediaStore(context, outFile, "${safeName}_alpha.png", "image/png")
                    onProgress(1f, "Transparent PNG exported")
                    PanzoidExportResult(
                        success = true,
                        format = format,
                        outputUri = savedUri ?: Uri.fromFile(outFile),
                        filePath = outFile.absolutePath,
                        fileSizeBytes = outFile.length(),
                        message = "Saved transparent PNG (${safeW}×${safeH}) to Pictures/VYRA Studio"
                    )
                }

                PanzoidExportFormat.PNG_SEQUENCE -> {
                    val fps = project.fps.coerceIn(12, 30)
                    val totalFrames = minOf(60, ((project.durationMs / 1000f) * fps).toInt().coerceAtLeast(12))
                    val zipFile = File(exportsDir, "${safeName}_sequence.zip")
                    val alphaProject = project.copy(background = project.background.copy(transparent = true))
                    val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)

                    ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                        for (i in 0 until totalFrames) {
                            currentCoroutineContext().ensureActive()
                            val t = (i.toLong() * project.durationMs) / totalFrames
                            renderer.render(canvas, safeW, safeH, alphaProject, t, showCheckerboardForAlpha = false)
                            zos.putNextEntry(ZipEntry("frame_%04d.png".format(i)))
                            bmp.compress(Bitmap.CompressFormat.PNG, 95, zos)
                            zos.closeEntry()
                            if (i % 2 == 0 || i == totalFrames - 1) {
                                onProgress((i + 1).toFloat() / totalFrames, "Packing PNG frame ${i + 1}/$totalFrames...")
                            }
                        }
                    }
                    bmp.recycle()
                    PanzoidExportResult(
                        success = true,
                        format = format,
                        outputUri = Uri.fromFile(zipFile),
                        filePath = zipFile.absolutePath,
                        fileSizeBytes = zipFile.length(),
                        message = "Exported $totalFrames transparent PNG frames as ZIP archive."
                    )
                }

                PanzoidExportFormat.MP4_VIDEO, PanzoidExportFormat.WEBM_ALPHA -> {
                    val useWebm = format == PanzoidExportFormat.WEBM_ALPHA && supportsWebmEncoder()
                    val mime = if (useWebm) MediaFormat.MIMETYPE_VIDEO_VP8 else MediaFormat.MIMETYPE_VIDEO_AVC
                    val ext = if (useWebm) "webm" else "mp4"
                    val outFile = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.$ext")
                    val fps = project.fps.coerceIn(24, 60)
                    val totalFrames = ((project.durationMs.coerceAtLeast(1000L) / 1000f) * fps).toInt().coerceAtLeast(1)

                    var encoder: MediaCodec? = null
                    var muxer: MediaMuxer? = null
                    var surface: android.view.Surface? = null
                    var trackIdx = -1
                    var muxerStarted = false

                    try {
                        val fmt = MediaFormat.createVideoFormat(mime, safeW, safeH).apply {
                            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                            setInteger(MediaFormat.KEY_BIT_RATE, 10_000_000)
                            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                        }
                        encoder = MediaCodec.createEncoderByType(mime)
                        encoder.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                        surface = encoder.createInputSurface()
                        encoder.start()

                        val muxerFormat = if (useWebm) MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM else MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                        val activeMuxer = MediaMuxer(outFile.absolutePath, muxerFormat)
                        muxer = activeMuxer
                        val bufInfo = MediaCodec.BufferInfo()
                        val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)

                        for (i in 0 until totalFrames) {
                            currentCoroutineContext().ensureActive()
                            val t = (i.toLong() * 1000L) / fps
                            renderer.render(canvas, safeW, safeH, project, t, showCheckerboardForAlpha = false)
                            val sc = surface.lockCanvas(null)
                            sc.drawBitmap(bmp, 0f, 0f, null)
                            surface.unlockCanvasAndPost(sc)

                            drain(encoder, activeMuxer, bufInfo, false) { idx ->
                                if (trackIdx == -1) {
                                    trackIdx = idx
                                    activeMuxer.start()
                                    muxerStarted = true
                                }
                                trackIdx
                            }
                            if (i % 2 == 0 || i == totalFrames - 1) {
                                onProgress((i + 1).toFloat() / totalFrames, "Encoding ${ext.uppercase()} · ${i + 1}/$totalFrames")
                            }
                        }
                        encoder.signalEndOfInputStream()
                        drain(encoder, activeMuxer, bufInfo, true) { idx ->
                            if (trackIdx == -1) {
                                trackIdx = idx
                                activeMuxer.start()
                                muxerStarted = true
                            }
                            trackIdx
                        }
                        bmp.recycle()

                        runCatching { activeMuxer.stop() }
                        runCatching { activeMuxer.release() }
                        muxer = null
                        runCatching { encoder.stop() }
                        runCatching { encoder.release() }
                        encoder = null
                        runCatching { surface.release() }
                        surface = null

                        val savedUri = saveVideoToMediaStore(context, outFile, "${safeName}.$ext", if (useWebm) "video/webm" else "video/mp4")
                        val extraNote = if (format == PanzoidExportFormat.WEBM_ALPHA && !useWebm) {
                            "WebM encoder unavailable on this device — exported MP4 instead. Use PNG Sequence for alpha transparency."
                        } else if (format == PanzoidExportFormat.WEBM_ALPHA) {
                            "WebM VP8 exported (note: Android hardware codecs strip alpha; use PNG Sequence for true alpha)."
                        } else {
                            "Saved MP4 (${safeW}×${safeH}) to Movies/VYRA Studio"
                        }

                        PanzoidExportResult(
                            success = true,
                            format = format,
                            outputUri = savedUri ?: Uri.fromFile(outFile),
                            filePath = outFile.absolutePath,
                            fileSizeBytes = outFile.length(),
                            message = extraNote
                        )
                    } finally {
                        runCatching { if (muxerStarted) muxer?.stop() }
                        runCatching { muxer?.release() }
                        runCatching { encoder?.stop() }
                        runCatching { encoder?.release() }
                        runCatching { surface?.release() }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Panzoid export failed", e)
            PanzoidExportResult(success = false, format = format, message = e.localizedMessage ?: "Export failed")
        }
    }

    private fun drain(encoder: MediaCodec, muxer: MediaMuxer, info: MediaCodec.BufferInfo, eos: Boolean, onTrack: (Int) -> Int) {
        var tr = -1
        while (true) {
            val st = encoder.dequeueOutputBuffer(info, if (eos) 10_000L else 2_000L)
            if (st == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!eos) break
            } else if (st == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                tr = onTrack(muxer.addTrack(encoder.outputFormat))
            } else if (st >= 0) {
                val buf = encoder.getOutputBuffer(st)
                if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) info.size = 0
                if (info.size != 0 && buf != null) {
                    buf.position(info.offset)
                    buf.limit(info.offset + info.size)
                    muxer.writeSampleData(if (tr != -1) tr else onTrack(0), buf, info)
                }
                encoder.releaseOutputBuffer(st, false)
                if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
            }
        }
    }

    private fun saveImageToMediaStore(context: Context, file: File, name: String, mime: String): Uri? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val vals = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VYRA Studio")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, vals) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { out -> FileInputStream(file).use { it.copyTo(out) } }
            uri
        } else null
    }.getOrNull()

    private fun saveVideoToMediaStore(context: Context, file: File, name: String, mime: String): Uri? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val vals = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, mime)
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VYRA Studio")
            }
            val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, vals) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { out -> FileInputStream(file).use { it.copyTo(out) } }
            uri
        } else null
    }.getOrNull()

    private fun alignTo16(v: Int): Int = ((v + 15) / 16) * 16
}
