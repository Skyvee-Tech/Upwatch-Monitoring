package com.upwatch.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.ThemeMode

/**
 * Root theme UpWatch v2 (PRD §11): palet diturunkan ThemeBuilder dari AppSettings.
 * Perubahan setting langsung berlaku karena MainActivity mengumpulkan StateFlow settings di sini.
 */
@Composable
fun UpWatchTheme(
    settings: AppSettings,
    systemDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val built = ThemeBuilder.build(settings, systemDark)
    val baseColors = built.toUpWatchColors()
    val context = LocalContext.current
    val useDynamic = settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val (upWatchColors, colorScheme) = if (useDynamic) {
        val dynamic = if (built.dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        // Warna dinamis hanya mengganti permukaan & aksen; warna status tetap dari token UpWatch.
        val mappedColors = baseColors.copy(
            background = dynamic.background,
            surface = dynamic.surface,
            surfaceContainer = dynamic.surfaceContainer,
            surfaceContainerHigh = dynamic.surfaceContainerHigh,
            outline = dynamic.outlineVariant,
            onSurface = dynamic.onSurface,
            onSurfaceMuted = dynamic.onSurfaceVariant,
            primary = dynamic.primary,
            onPrimary = dynamic.onPrimary,
            contrastAdjusted = false,
        )
        mappedColors to mappedColors.toColorScheme()
    } else {
        val scheme = baseColors.toColorScheme()
        // Map warna dinamis/aksen M3 ke primary agar komponen Material memakai aksen user.
        baseColors to scheme
    }

    ApplySystemBarAppearance(dark = built.dark)

    CompositionLocalProvider(
        LocalUpWatchColors provides upWatchColors,
        LocalUpWatchTypography provides UpWatchTypography(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = InterTypography,
            shapes = UpWatchShapes,
            content = content,
        )
    }
}

/**
 * Overload kompatibilitas untuk preview & komponen v1 yang belum dimigrasi.
 * Mengikuti mode DARK/LIGHT murni tanpa membaca DataStore.
 */
@Composable
fun UpWatchTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    UpWatchTheme(
        settings = AppSettings(
            themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        ),
        systemDark = darkTheme,
        content = content,
    )
}

@Composable
private fun ApplySystemBarAppearance(dark: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
}

// Ekstensi biar composable gampang ambil token: MaterialTheme.upWatchColors.primary, dll.
val MaterialTheme.upWatchColors: UpWatchColors
    @Composable @ReadOnlyComposable get() = LocalUpWatchColors.current

val MaterialTheme.upWatchTypography: UpWatchTypography
    @Composable @ReadOnlyComposable get() = LocalUpWatchTypography.current
