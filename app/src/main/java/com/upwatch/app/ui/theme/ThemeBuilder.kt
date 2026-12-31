package com.upwatch.app.ui.theme

import com.upwatch.app.domain.model.AppSettings
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Preset aksen PRD §11.3; nilai disimpan sebagai varian tema gelap. */
enum class AccentPreset(
    val id: String,
    val label: String,
    val darkArgb: Long,
    val lightArgb: Long,
) {
    MERAH("merah", "Merah", 0xFFE5333AL, 0xFFD42A31L),
    CYAN("cyan", "Cyan", 0xFF22D3EEL, 0xFF22D3EEL),
    BIRU("biru", "Biru", 0xFF3B82F6L, 0xFF3B82F6L),
    UNGU("ungu", "Ungu", 0xFF8B5CF6L, 0xFF8B5CF6L),
    HIJAU("hijau", "Hijau", 0xFF22C55EL, 0xFF22C55EL),
    ORANYE("oranye", "Oranye", 0xFFF97316L, 0xFFF97316L),
    PINK("pink", "Pink", 0xFFEC4899L, 0xFFEC4899L),
    MONOKROM("monokrom", "Monokrom", 0xFFF5F5F5L, 0xFF111113L),
    ;

    companion object {
        fun fromStoredArgb(argb: Long): AccentPreset? =
            entries.firstOrNull { it.darkArgb == argb }
    }
}

/** Palet hasil derivasi ThemeBuilder (ARGB murni Kotlin supaya bisa di-unit-test di JVM). */
data class BuiltThemeArgb(
    val dark: Boolean,
    val amoled: Boolean,
    val background: Long,
    val surface: Long,
    val surfaceVariant: Long,
    val outline: Long,
    val onSurface: Long,
    val onSurfaceMuted: Long,
    val accent: Long,
    val onPrimary: Long,
    val statusNormal: Long,
    val statusSlow: Long,
    val statusDown: Long,
    val statusPaused: Long,
    val errorContainer: Long,
    val errorBorder: Long,
    val onErrorContainer: Long,
    val onError: Long,
    val contrastAdjusted: Boolean,
    val chartSeries: List<Long>,
)

/**
 * Derivasi palet PRD §11.5: token tema + aksen pilihan user + penjaga kontras.
 * Semua perhitungan warna murni Kotlin (tanpa Android) supaya bisa dites di JVM.
 */
object ThemeBuilder {

    const val DEFAULT_ACCENT_ARGB: Long = 0xFFE5333AL
    const val MIN_ON_PRIMARY_CONTRAST = 4.5
    const val MIN_UI_ACCENT_CONTRAST = 3.0
    const val MIN_TEXT_CONTRAST = 4.5
    const val MAX_SAVED_CUSTOM_COLORS = 5

    // Token dasar PRD §10.2 + penyesuaian Light AA (lihat upwatch_design_system.md).
    private const val DARK_BG = 0xFF0B0B0CL
    private const val DARK_SURFACE = 0xFF171717L
    private const val DARK_VARIANT = 0xFF222224L
    private const val DARK_OUTLINE = 0xFF2A2A2CL
    private const val DARK_ON_SURFACE = 0xFFF5F5F5L
    private const val DARK_MUTED = 0xFF9A9AA0L
    private const val DARK_NORMAL = 0xFF3FB97AL
    private const val DARK_SLOW = 0xFFE0A526L
    private const val DARK_DOWN = 0xFFF0434BL
    private const val DARK_PAUSED = 0xFF8E8E93L
    private const val DARK_ERROR_CONTAINER = 0xFF1A0B0CL
    private const val DARK_ERROR_BORDER = 0xFF5C2326L

    private const val AMOLED_BG = 0xFF000000L
    private const val AMOLED_SURFACE = 0xFF0D0D0DL
    private const val AMOLED_VARIANT = 0xFF161616L
    private const val AMOLED_OUTLINE = 0xFF1F1F21L
    private const val AMOLED_MUTED = 0xFF8E8E93L

    private const val LIGHT_BG = 0xFFF6F6F7L
    private const val LIGHT_SURFACE = 0xFFFFFFFFL
    private const val LIGHT_VARIANT = 0xFFEFEFF1L
    private const val LIGHT_OUTLINE = 0xFFE4E4E7L
    private const val LIGHT_ON_SURFACE = 0xFF111113L
    private const val LIGHT_MUTED = 0xFF6B6B73L
    private const val LIGHT_NORMAL = 0xFF17734AL
    private const val LIGHT_SLOW = 0xFF955600L
    private const val LIGHT_DOWN = 0xFFC9252DL
    private const val LIGHT_PAUSED = 0xFF6B6B73L
    private const val LIGHT_ERROR_CONTAINER = 0xFFFDF2F2L
    private const val LIGHT_ERROR_BORDER = 0xFFF5C2C4L

    // Palet ramah buta warna PRD §10.2.
    private const val CB_NORMAL_DARK = 0xFF4C9BFFL
    private const val CB_NORMAL_LIGHT = 0xFF1F6FD1L
    private const val CB_SLOW_DARK = 0xFFF2C94CL
    private const val CB_SLOW_LIGHT = 0xFFA67C00L
    private const val CB_DOWN_DARK = 0xFFFF7A45L
    private const val CB_DOWN_LIGHT = 0xFFD9531EL

    fun effectiveDark(settings: AppSettings, systemDark: Boolean): Boolean =
        settings.themeMode.isDark(systemDark)

    fun effectiveAmoled(settings: AppSettings, systemDark: Boolean): Boolean =
        effectiveDark(settings, systemDark) && settings.amoled

    /** Aksen preset mengikuti tema; aksen kustom melewati penjaga kontras UI (>= 3:1). */
    fun resolveAccent(
        settings: AppSettings,
        dark: Boolean,
        background: Long,
        surfaceVariant: Long,
    ): Triple<Long, Long, Boolean> {
        val preset = AccentPreset.fromStoredArgb(settings.accentArgb)
        val base = when {
            preset != null -> if (dark) preset.darkArgb else preset.lightArgb
            else -> settings.accentArgb
        }
        // Penjaga kontras UI: aksen vs background >= 3:1, dan vs surfaceVariant (chip/tile) cukup 3:1.
        var guarded = adjustForAllContrasts(base, MIN_UI_ACCENT_CONTRAST, background, surfaceVariant)
        // Warna teks di atas aksen dipilih otomatis yang kontrasnya tertinggi; kalau belum >= 4.5:1
        // (mis. ungu medium di tema terang), geser lightness aksen sedikit sampai keduanya lolos.
        var onPrimary = bestOnColor(guarded, dark)
        if (contrastRatio(onPrimary, guarded) < MIN_ON_PRIMARY_CONTRAST) {
            val (h, s, l) = argbToHsl(guarded)
            val start = (l * 100.0).toInt().coerceIn(0, 100)
            val lightText = 0xFFFFFFFFL
            val darkText = if (dark) 0xFF0D0D0DL else 0xFF111113L
            for (delta in 1..100) {
                val candidates = listOf(start + delta, start - delta).filter { it in 0..100 }
                val found = candidates.map { hslToArgb(h, s, it / 100.0, alphaOf(guarded)) }
                    .firstOrNull { candidate ->
                        contrastRatio(candidate, background) >= MIN_UI_ACCENT_CONTRAST &&
                            contrastRatio(candidate, surfaceVariant) >= MIN_UI_ACCENT_CONTRAST &&
                            maxOf(contrastRatio(lightText, candidate), contrastRatio(darkText, candidate)) >= MIN_ON_PRIMARY_CONTRAST
                    }
                if (found != null) {
                    guarded = found
                    onPrimary = bestOnColor(found, dark)
                    break
                }
            }
        }
        val adjusted = guarded != base
        return Triple(guarded, onPrimary, adjusted)
    }

    fun build(settings: AppSettings, systemDark: Boolean): BuiltThemeArgb {
        val dark = effectiveDark(settings, systemDark)
        val amoled = dark && settings.amoled
        val background = if (dark) (if (amoled) AMOLED_BG else DARK_BG) else LIGHT_BG
        val surface = if (dark) (if (amoled) AMOLED_SURFACE else DARK_SURFACE) else LIGHT_SURFACE
        val variant = if (dark) (if (amoled) AMOLED_VARIANT else DARK_VARIANT) else LIGHT_VARIANT
        val outline = if (dark) (if (amoled) AMOLED_OUTLINE else DARK_OUTLINE) else LIGHT_OUTLINE
        val onSurface = if (dark) DARK_ON_SURFACE else LIGHT_ON_SURFACE
        val muted = if (dark) (if (amoled) AMOLED_MUTED else DARK_MUTED) else LIGHT_MUTED

        val (accent, onPrimary, adjusted) = resolveAccent(settings, dark, background, variant)

        val baseNormal = when {
            settings.colorBlindSafe -> if (dark) CB_NORMAL_DARK else CB_NORMAL_LIGHT
            dark -> DARK_NORMAL
            else -> LIGHT_NORMAL
        }
        val baseSlow = when {
            settings.colorBlindSafe -> if (dark) CB_SLOW_DARK else CB_SLOW_LIGHT
            dark -> DARK_SLOW
            else -> LIGHT_SLOW
        }
        val baseDown = when {
            settings.colorBlindSafe -> if (dark) CB_DOWN_DARK else CB_DOWN_LIGHT
            dark -> DARK_DOWN
            else -> LIGHT_DOWN
        }
        val basePaused = if (dark) DARK_PAUSED else LIGHT_PAUSED

        // Override user tetap melewati penjaga kontras teks (>= 4.5:1 di background & surface).
        fun guardStatus(base: Long, override: Long?): Long =
            adjustForAllContrasts(override ?: base, MIN_TEXT_CONTRAST, background, surface)

        val statusNormal = guardStatus(baseNormal, settings.statusNormalArgb)
        val statusSlow = guardStatus(baseSlow, settings.statusSlowArgb)
        val statusDown = guardStatus(baseDown, settings.statusDownArgb)
        val statusPaused = guardStatus(basePaused, settings.statusPausedArgb)

        val errorContainer = if (dark) DARK_ERROR_CONTAINER else LIGHT_ERROR_CONTAINER
        val errorBorder = if (dark) DARK_ERROR_BORDER else LIGHT_ERROR_BORDER
        val onErrorContainer = onSurface
        val onError = bestOnColor(statusDown, dark)

        return BuiltThemeArgb(
            dark = dark,
            amoled = amoled,
            background = background,
            surface = surface,
            surfaceVariant = variant,
            outline = outline,
            onSurface = onSurface,
            onSurfaceMuted = muted,
            accent = accent,
            onPrimary = onPrimary,
            statusNormal = statusNormal,
            statusSlow = statusSlow,
            statusDown = statusDown,
            statusPaused = statusPaused,
            errorContainer = errorContainer,
            errorBorder = errorBorder,
            onErrorContainer = onErrorContainer,
            onError = onError,
            contrastAdjusted = adjusted,
            chartSeries = listOf(statusNormal, statusSlow, accent, statusDown, muted),
        )
    }

    /** Pilih putih atau hitam (tema) dengan kontras tertinggi; minimal 4.5:1 untuk warna wajar. */
    fun bestOnColor(background: Long, darkTheme: Boolean): Long {
        val light = 0xFFFFFFFFL
        val dark = if (darkTheme) 0xFF0D0D0DL else 0xFF111113L
        return if (contrastRatio(light, background) >= contrastRatio(dark, background)) light else dark
    }

    /** Geser lightness sampai kontras warna terhadap semua latar memenuhi [minRatio]. */
    fun adjustForAllContrasts(color: Long, minRatio: Double, vararg backgrounds: Long): Long {
        if (backgrounds.all { contrastRatio(color, it) >= minRatio }) return color
        val (h, s, l) = argbToHsl(color)
        val lightenFirst = relativeLuminance(backgrounds.first()) < 0.5
        val start = (l * 100.0).toInt().coerceIn(0, 100)
        val ordered = if (lightenFirst) (start..100) else (start downTo 0)
        for (step in ordered) {
            val candidate = hslToArgb(h, s, step / 100.0, alphaOf(color))
            if (backgrounds.all { contrastRatio(candidate, it) >= minRatio }) return candidate
        }
        return color
    }

    // --- Utilitas warna ARGB murni Kotlin ---

    fun alphaOf(argb: Long): Int = ((argb shr 24) and 0xFF).toInt()
    fun redOf(argb: Long): Int = ((argb shr 16) and 0xFF).toInt()
    fun greenOf(argb: Long): Int = ((argb shr 8) and 0xFF).toInt()
    fun blueOf(argb: Long): Int = (argb and 0xFF).toInt()

    /** Susun ARGB opaque dari komponen 0..255; alpha dari [alpha] atau 255. */
    fun rgb(red: Int, green: Int, blue: Int, alpha: Int = 0xFF): Long =
        ((alpha and 0xFF).toLong() shl 24) or
            ((red.coerceIn(0, 255).toLong()) shl 16) or
            ((green.coerceIn(0, 255).toLong()) shl 8) or
            (blue.coerceIn(0, 255).toLong())

    /** Normalisasi input hex (#RRGGBB / #AARRGGBB / tanpa #) jadi ARGB opaque. */
    fun parseHex(input: String): Long? {
        val raw = input.trim().removePrefix("#")
        if (raw.isEmpty() || raw.length !in setOf(6, 8) || raw.any { it.digitToIntOrNull(16) == null }) return null
        val value = raw.toLong(16)
        // Selalu opaque: 6 digit = RRGGBB, 8 digit = AARRGGBB yang alpha-nya dipaksa FF.
        return (value and 0xFFFFFFL) or 0xFF000000L
    }

    fun toHex(argb: Long): String =
        "#%06X".format(argb and 0xFFFFFFL)

    fun relativeLuminance(argb: Long): Double {
        fun channel(value: Int): Double {
            val c = value / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(redOf(argb)) +
            0.7152 * channel(greenOf(argb)) +
            0.0722 * channel(blueOf(argb))
    }

    /** Rasio kontras WCAG 2.x (1..21). */
    fun contrastRatio(foreground: Long, background: Long): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    /** RGB (0..1) ke HSL (h 0..360, s/l 0..1). */
    fun rgbToHsl(red: Int, green: Int, blue: Int): Triple<Double, Double, Double> {
        val r = red / 255.0
        val g = green / 255.0
        val b = blue / 255.0
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val l = (maxC + minC) / 2.0
        val d = maxC - minC
        if (d == 0.0) return Triple(0.0, 0.0, l)
        val s = d / (1.0 - abs(2.0 * l - 1.0))
        val h = when (maxC) {
            r -> 60.0 * (((g - b) / d) % 6.0)
            g -> 60.0 * (((b - r) / d) + 2.0)
            else -> 60.0 * (((r - g) / d) + 4.0)
        }.let { if (it < 0) it + 360.0 else it }
        return Triple(h, s, l)
    }

    fun hslToRgb(hue: Double, saturation: Double, lightness: Double): Triple<Int, Int, Int> {
        val h = ((hue % 360.0) + 360.0) % 360.0
        val s = saturation.coerceIn(0.0, 1.0)
        val l = lightness.coerceIn(0.0, 1.0)
        val c = (1.0 - abs(2.0 * l - 1.0)) * s
        val x = c * (1.0 - abs(((h / 60.0) % 2.0) - 1.0))
        val m = l - c / 2.0
        val (r1, g1, b1) = when {
            h < 60 -> Triple(c, x, 0.0)
            h < 120 -> Triple(x, c, 0.0)
            h < 180 -> Triple(0.0, c, x)
            h < 240 -> Triple(0.0, x, c)
            h < 300 -> Triple(x, 0.0, c)
            else -> Triple(c, 0.0, x)
        }
        return Triple(
            ((r1 + m) * 255.0).toInt().coerceIn(0, 255),
            ((g1 + m) * 255.0).toInt().coerceIn(0, 255),
            ((b1 + m) * 255.0).toInt().coerceIn(0, 255),
        )
    }

    fun argbToHsl(argb: Long): Triple<Double, Double, Double> =
        rgbToHsl(redOf(argb), greenOf(argb), blueOf(argb))

    fun hslToArgb(hue: Double, saturation: Double, lightness: Double, alpha: Int = 0xFF): Long {
        val (r, g, b) = hslToRgb(hue, saturation, lightness)
        return rgb(r, g, b, alpha)
    }
}
