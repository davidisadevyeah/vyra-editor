package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.BatchTaskItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Real batch media processor for images (resize, rename, format convert PNG/JPEG/WEBP) saved to app exports directory.
 */
object BatchProcessorEngine {

    suspend fun processBatchItem(
        context: Context,
        item: BatchTaskItem
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val outDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "vyra_batch").apply { mkdirs() }
            val uri = Uri.parse(item.sourceUri)
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("Cannot open source media URI.")
            val original = inputStream.use { BitmapFactory.decodeStream(it) }
                ?: error("Selected file is not a decodable image. Use Render Queue for video files.")

            val baseName = item.fileName.substringBeforeLast('.')
            val outFile: File
            val processed: Bitmap

            when (item.operation.uppercase()) {
                "RESIZE" -> {
                    val dims = item.targetValue.split("x")
                    val targetW = dims.getOrNull(0)?.toIntOrNull()?.coerceIn(64, 4096) ?: 1080
                    val targetH = dims.getOrNull(1)?.toIntOrNull()?.coerceIn(64, 4096) ?: 1920
                    processed = Bitmap.createScaledBitmap(original, targetW, targetH, true)
                    outFile = File(outDir, "${baseName}_${targetW}x${targetH}.png")
                    FileOutputStream(outFile).use { processed.compress(Bitmap.CompressFormat.PNG, 95, it) }
                }
                "CONVERT" -> {
                    val fmt = item.targetValue.uppercase()
                    val (compFmt, ext) = when (fmt) {
                        "JPEG", "JPG" -> Bitmap.CompressFormat.JPEG to "jpg"
                        "WEBP" -> Bitmap.CompressFormat.WEBP_LOSSY to "webp"
                        else -> Bitmap.CompressFormat.PNG to "png"
                    }
                    processed = original
                    outFile = File(outDir, "${baseName}_conv.$ext")
                    FileOutputStream(outFile).use { processed.compress(compFmt, 92, it) }
                }
                else -> { // RENAME or PRESET
                    val safeName = item.targetValue.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "${baseName}_vyra" }
                    processed = original
                    outFile = File(outDir, "$safeName.png")
                    FileOutputStream(outFile).use { processed.compress(Bitmap.CompressFormat.PNG, 95, it) }
                }
            }
            if (processed != original) processed.recycle()
            original.recycle()
            outFile.absolutePath
        }
    }
}
