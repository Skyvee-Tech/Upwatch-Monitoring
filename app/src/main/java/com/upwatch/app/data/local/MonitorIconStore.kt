package com.upwatch.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.graphics.scale
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Simpan ikon monitor pilihan pengguna ke penyimpanan internal (maks 256 px, JPEG). */
object MonitorIconStore {
    private const val MAX_SIZE_PX = 256
    private const val ICON_DIR = "monitor_icons"

    suspend fun save(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_SIZE_PX || bounds.outHeight / (sample * 2) >= MAX_SIZE_PX) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@runCatching null
            val scale = minOf(1f, MAX_SIZE_PX.toFloat() / maxOf(bitmap.width, bitmap.height))
            val output = if (scale < 1f) {
                bitmap.scale(
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                )
            } else {
                bitmap
            }
            val dir = File(context.filesDir, ICON_DIR).apply { mkdirs() }
            val file = File(dir, "icon_${UUID.randomUUID()}.jpg")
            val saved = FileOutputStream(file).use { out ->
                output.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            if (output !== bitmap) output.recycle()
            bitmap.recycle()
            if (!saved) {
                file.delete()
                return@runCatching null
            }
            file.absolutePath
        }.getOrNull()
    }

    fun delete(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }
}
