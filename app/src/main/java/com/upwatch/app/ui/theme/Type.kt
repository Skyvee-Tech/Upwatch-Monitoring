package com.upwatch.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.upwatch.app.R

// Dua keluarga font ini ada di res/font (Inter untuk UI, JetBrains Mono untuk angka/URL).
val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

private val DefaultTypography = Typography()

/**
 * Typography tambahan di luar Material3: [numeric] pakai JetBrains Mono
 * buat angka, URL, dan waktu respons (PRD §10.2).
 */
@Immutable
data class UpWatchTypography(
    val numeric: TextStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        // tnum bikin lebar digit sama semua, jadi angka nggak goyang saat update.
        fontFeatureSettings = "tnum",
    ),
)

val LocalUpWatchTypography = staticCompositionLocalOf { UpWatchTypography() }

// Semua gaya Material3 pakai Inter; ukuran & line-height ikut default Material3 dulu.
val InterTypography = Typography(
    displayLarge = DefaultTypography.displayLarge.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold),
    displayMedium = DefaultTypography.displayMedium.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Bold),
    displaySmall = DefaultTypography.displaySmall.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold),
    headlineLarge = DefaultTypography.headlineLarge.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold),
    headlineMedium = DefaultTypography.headlineMedium.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold),
    headlineSmall = DefaultTypography.headlineSmall.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold),
    titleLarge = DefaultTypography.titleLarge.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold),
    titleMedium = DefaultTypography.titleMedium.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium),
    titleSmall = DefaultTypography.titleSmall.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium),
    bodyLarge = DefaultTypography.bodyLarge.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Normal),
    bodyMedium = DefaultTypography.bodyMedium.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Normal),
    bodySmall = DefaultTypography.bodySmall.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Normal),
    labelLarge = DefaultTypography.labelLarge.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium),
    labelMedium = DefaultTypography.labelMedium.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium),
    labelSmall = DefaultTypography.labelSmall.copy(fontFamily = InterFontFamily, fontWeight = FontWeight.Medium),
)
