package com.upwatch.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.graphics.scale
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Simpan foto latar pilihan pengguna ke penyimpanan internal (satu file, diganti saat pilih ulang). */
object AppBackgroundStore {
    private const val MAX_DIMENSION_PX = 1600
    private const val DIR = "backgrounds"
    private const val FILE = "custom.jpg"

    fun file(context: Context): File = File(File(context.filesDir, DIR), FILE)

    suspend fun save(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false

            var sample = 1
            while (bounds.outWidth / (sample * 2) >= MAX_DIMENSION_PX || bounds.outHeight / (sample * 2) >= MAX_DIMENSION_PX) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@runCatching false
            val scale = minOf(1f, MAX_DIMENSION_PX.toFloat() / maxOf(bitmap.width, bitmap.height))
            val output = if (scale < 1f) {
                bitmap.scale(
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                )
            } else {
                bitmap
            }
            val dir = File(context.filesDir, DIR).apply { mkdirs() }
            val temp = File(dir, "$FILE.tmp")
            val saved = FileOutputStream(temp).use { out ->
                output.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (output !== bitmap) output.recycle()
            bitmap.recycle()
            if (!saved) {
                temp.delete()
                return@runCatching false
            }
            val target = File(dir, FILE)
            target.delete()
            if (!temp.renameTo(target)) {
                temp.delete()
                return@runCatching false
            }
            true
        }.getOrDefault(false)
    }

    fun load(context: Context): Bitmap? {
        val file = file(context)
        if (!file.isFile) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 1440 || bounds.outHeight / (sample * 2) >= 1440) {
                sample *= 2
            }
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }
}
