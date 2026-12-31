package com.upwatch.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.upwatch.app.domain.model.AppSettings

/**
 * Token warna UpWatch v2 (PRD §10.2 & §11) yang sudah diturunkan ThemeBuilder.
 * Field legacy (accent, up, down, degraded, paused, unknown, surfaceElevated) dipertahankan
 * untuk komponen lama yang belum dimigrasi; komponen baru pakai nama semantik v2.
 */
@Immutable
data class UpWatchColors(
    val dark: Boolean,
    val amoled: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val outline: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val primary: Color,
    val onPrimary: Color,
    val statusNormal: Color,
    val statusSlow: Color,
    val statusDown: Color,
    val statusPaused: Color,
    val errorContainer: Color,
    val errorBorder: Color,
    val onErrorContainer: Color,
    val onError: Color,
    val contrastAdjusted: Boolean,
    val chartSeries: List<Color>,
) {
    val surfaceElevated: Color get() = surfaceContainerHigh
    val accent: Color get() = primary
    val up: Color get() = statusNormal
    val down: Color get() = statusDown
    val degraded: Color get() = statusSlow
    val paused: Color get() = statusPaused
    val unknown: Color get() = statusPaused
}

private fun Long.toColor(): Color = Color(this)

/** Ubah palet ARGB murni dari ThemeBuilder menjadi token Compose. */
fun BuiltThemeArgb.toUpWatchColors(): UpWatchColors = UpWatchColors(
    dark = dark,
    amoled = amoled,
    background = background.toColor(),
    surface = surface.toColor(),
    surfaceContainer = surface.toColor(),
    surfaceContainerHigh = surfaceVariant.toColor(),
    outline = outline.toColor(),
    onSurface = onSurface.toColor(),
    onSurfaceMuted = onSurfaceMuted.toColor(),
    primary = accent.toColor(),
    onPrimary = onPrimary.toColor(),
    statusNormal = statusNormal.toColor(),
    statusSlow = statusSlow.toColor(),
    statusDown = statusDown.toColor(),
    statusPaused = statusPaused.toColor(),
    errorContainer = errorContainer.toColor(),
    errorBorder = errorBorder.toColor(),
    onErrorContainer = onErrorContainer.toColor(),
    onError = onError.toColor(),
    contrastAdjusted = contrastAdjusted,
    chartSeries = chartSeries.map { it.toColor() },
)

/** Helper untuk @Preview & komponen lama; nilai mengikuti token v2. */
val DarkUpWatchColors: UpWatchColors =
    ThemeBuilder.build(AppSettings(themeMode = com.upwatch.app.domain.model.ThemeMode.DARK), systemDark = false)
        .toUpWatchColors()

val AmoledUpWatchColors: UpWatchColors =
    ThemeBuilder.build(
        AppSettings(themeMode = com.upwatch.app.domain.model.ThemeMode.DARK, amoled = true),
        systemDark = false,
    ).toUpWatchColors()

val LightUpWatchColors: UpWatchColors =
    ThemeBuilder.build(AppSettings(themeMode = com.upwatch.app.domain.model.ThemeMode.LIGHT), systemDark = false)
        .toUpWatchColors()

val LocalUpWatchColors = staticCompositionLocalOf { DarkUpWatchColors }

// Aksen dicampur 16% ke surface untuk primaryContainer (PRD §11.5).
private fun blend(foreground: Color, background: Color, fraction: Float): Color = Color(
    red = foreground.red * fraction + background.red * (1f - fraction),
    green = foreground.green * fraction + background.green * (1f - fraction),
    blue = foreground.blue * fraction + background.blue * (1f - fraction),
    alpha = 1f,
)

/** Semua token Material3 diisi dari token UpWatch supaya nggak ada ungu default Material yang bocor. */
fun UpWatchColors.toColorScheme(): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = blend(primary, surface, 0.16f),
        onPrimaryContainer = onSurface,
        secondary = primary,
        onSecondary = onPrimary,
        secondaryContainer = surfaceContainerHigh,
        onSecondaryContainer = onSurface,
        tertiary = statusSlow,
        onTertiary = if (dark) Color(0xFF0D0D0D) else Color(0xFFFFFFFF),
        tertiaryContainer = surfaceContainerHigh,
        onTertiaryContainer = statusSlow,
        background = background,
        onBackground = onSurface,
        surface = background,
        onSurface = onSurface,
        surfaceVariant = surfaceContainerHigh,
        onSurfaceVariant = onSurfaceMuted,
        surfaceTint = primary,
        surfaceBright = if (dark) surfaceContainerHigh else surface,
        surfaceDim = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHigh,
        inverseSurface = onSurface,
        inverseOnSurface = background,
        inversePrimary = primary,
        error = statusDown,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outline,
        scrim = Color.Black,
    )
}

val DarkColorScheme: ColorScheme = DarkUpWatchColors.toColorScheme()
val LightColorScheme: ColorScheme = LightUpWatchColors.toColorScheme()
val AmoledColorScheme: ColorScheme = AmoledUpWatchColors.toColorScheme()
