package com.upwatch.app.domain.logic

import kotlin.math.abs
import kotlin.math.roundToInt

/** Nilai HSV: hue 0..360, saturation 0..1, value 0..1. */
data class HsvColor(val hue: Float, val saturation: Float, val value: Float)

/** Konversi & normalisasi warna untuk pemilih warna kustom (murni Kotlin, bisa diuji di JVM). */
object ColorPickerLogic {

    fun argbToHsv(argb: Long): HsvColor {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val hue = when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val saturation = if (max == 0f) 0f else delta / max
        return HsvColor(hue = hue, saturation = saturation, value = max)
    }

    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Long {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        return 0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    /** Terima "#RRGGBB", "#RGB", atau tanpa "#"; hasil selalu ARGB opaque atau null bila tidak valid. */
    fun normalizeHex(input: String): Long? {
        var hex = input.trim()
        if (hex.startsWith("#")) hex = hex.substring(1)
        if (hex.length == 3) {
            hex = buildString { hex.forEach { append(it).append(it) } }
        }
        if (hex.length != 6) return null
        if (!hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        return 0xFF000000L or hex.toLong(16)
    }

    fun hexOf(argb: Long): String = "#%06X".format(0xFFFFFF and argb.toInt())
}
