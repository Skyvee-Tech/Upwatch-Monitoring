package com.upwatch.app.ui.theme

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/**
 * Satu anotasi buat bikin preview Dark + Light sekaligus (PRD §0.9).
 * Composable preview tinggal bungkus isinya dengan UpWatchTheme { ... }.
 */
@Preview(
    name = "Dark",
    group = "Theme",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
    backgroundColor = 0xFF0A0E14,
    widthDp = 360,
    heightDp = 640,
)
@Preview(
    name = "Light",
    group = "Theme",
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
    backgroundColor = 0xFFF5F7FA,
    widthDp = 360,
    heightDp = 640,
)
annotation class ThemePreviews
