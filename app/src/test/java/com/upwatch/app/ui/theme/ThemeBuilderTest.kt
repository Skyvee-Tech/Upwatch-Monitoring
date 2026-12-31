package com.upwatch.app.ui.theme

import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes penjaga kontras ThemeBuilder (PRD §11.5 & §16): onPrimary >= 4.5:1, aksen >= 3:1. */
class ThemeBuilderTest {

    private val themes = listOf(
        AppSettings(themeMode = ThemeMode.DARK),
        AppSettings(themeMode = ThemeMode.DARK, amoled = true),
        AppSettings(themeMode = ThemeMode.LIGHT),
    )

    @Test
    fun `every preset meets onPrimary contrast and accent UI contrast in all themes`() {
        for (base in themes) {
            for (preset in AccentPreset.entries) {
                val built = ThemeBuilder.build(base.copy(accentArgb = preset.darkArgb), systemDark = false)
                val label = "${preset.name} dark=${built.dark} amoled=${built.amoled}"
                assertTrue("$label onPrimary ${ThemeBuilder.contrastRatio(built.onPrimary, built.accent)}",
                    ThemeBuilder.contrastRatio(built.onPrimary, built.accent) >= 4.5)
                assertTrue("$label accent vs bg ${ThemeBuilder.contrastRatio(built.accent, built.background)}",
                    ThemeBuilder.contrastRatio(built.accent, built.background) >= 3.0)
                assertTrue("$label accent vs variant ${ThemeBuilder.contrastRatio(built.accent, built.surfaceVariant)}",
                    ThemeBuilder.contrastRatio(built.accent, built.surfaceVariant) >= 3.0)
                assertTrue("$label onError", ThemeBuilder.contrastRatio(built.onError, built.statusDown) >= 4.5)
            }
        }
    }

    @Test
    fun `low contrast custom accent is lightened and flagged as adjusted`() {
        // Biru sangat gelap di tema gelap: kontras ke background jauh di bawah 3:1.
        val dark = ThemeBuilder.build(
            AppSettings(themeMode = ThemeMode.DARK, accentArgb = 0xFF101830L),
            systemDark = false,
        )
        assertTrue(dark.contrastAdjusted)
        assertTrue(ThemeBuilder.contrastRatio(dark.accent, dark.background) >= 3.0)
        assertTrue(ThemeBuilder.contrastRatio(dark.onPrimary, dark.accent) >= 4.5)
        assertTrue(dark.accent != 0xFF101830L)
    }

    @Test
    fun `good accent is kept as is and not flagged`() {
        val built = ThemeBuilder.build(
            AppSettings(themeMode = ThemeMode.DARK, accentArgb = AccentPreset.MERAH.darkArgb),
            systemDark = false,
        )
        assertEquals(0xFFE5333AL, built.accent)
        assertFalse(built.contrastAdjusted)
        assertEquals(0xFF0D0D0DL, built.onPrimary)
    }

    @Test
    fun `default token values match PRD`() {
        val dark = ThemeBuilder.build(themes[0], systemDark = false)
        assertEquals(0xFF0B0B0CL, dark.background)
        assertEquals(0xFF171717L, dark.surface)
        assertEquals(0xFF222224L, dark.surfaceVariant)
        assertEquals(0xFF2A2A2CL, dark.outline)
        assertEquals(0xFFF5F5F5L, dark.onSurface)
        assertEquals(0xFF9A9AA0L, dark.onSurfaceMuted)
        assertEquals(0xFF3FB97AL, dark.statusNormal)
        assertEquals(0xFFE0A526L, dark.statusSlow)
        assertEquals(0xFFF0434BL, dark.statusDown)
        assertEquals(0xFF8E8E93L, dark.statusPaused)
        assertEquals(0xFF1A0B0CL, dark.errorContainer)
        assertEquals(0xFF5C2326L, dark.errorBorder)

        val amoled = ThemeBuilder.build(themes[1], systemDark = false)
        assertEquals(0xFF000000L, amoled.background)
        assertEquals(0xFF0D0D0DL, amoled.surface)
        assertEquals(0xFF161616L, amoled.surfaceVariant)
        assertEquals(0xFF1F1F21L, amoled.outline)
        assertEquals(0xFF8E8E93L, amoled.onSurfaceMuted)
        assertTrue(amoled.amoled)

        val light = ThemeBuilder.build(themes[2], systemDark = false)
        assertEquals(0xFFF6F6F7L, light.background)
        assertEquals(0xFFFFFFFFL, light.surface)
        assertEquals(0xFFEFEFF1L, light.surfaceVariant)
        assertEquals(0xFFE4E4E7L, light.outline)
        assertEquals(0xFF111113L, light.onSurface)
        assertEquals(0xFF6B6B73L, light.onSurfaceMuted)
        assertEquals(0xFF17734AL, light.statusNormal)
        assertEquals(0xFF955600L, light.statusSlow)
        assertEquals(0xFFC9252DL, light.statusDown)
        assertFalse(light.dark)
    }

    @Test
    fun `system theme follows systemDark and amoled only applies when dark`() {
        val system = ThemeBuilder.build(AppSettings(themeMode = ThemeMode.SYSTEM, amoled = true), systemDark = true)
        assertTrue(system.dark)
        assertTrue(system.amoled)
        val systemLight = ThemeBuilder.build(AppSettings(themeMode = ThemeMode.SYSTEM, amoled = true), systemDark = false)
        assertFalse(systemLight.dark)
        assertFalse(systemLight.amoled)
        assertEquals(0xFFF6F6F7L, systemLight.background)
    }

    @Test
    fun `accent never changes status colors and color blind palette is distinct`() {
        val merah = ThemeBuilder.build(AppSettings(themeMode = ThemeMode.DARK, accentArgb = AccentPreset.MERAH.darkArgb), false)
        val cyan = ThemeBuilder.build(AppSettings(themeMode = ThemeMode.DARK, accentArgb = AccentPreset.CYAN.darkArgb), false)
        assertEquals(merah.statusNormal, cyan.statusNormal)
        assertEquals(merah.statusSlow, cyan.statusSlow)
        assertEquals(merah.statusDown, cyan.statusDown)

        val cb = ThemeBuilder.build(AppSettings(themeMode = ThemeMode.DARK, colorBlindSafe = true), false)
        assertEquals(0xFF4C9BFFL, cb.statusNormal)
        assertEquals(0xFFF2C94CL, cb.statusSlow)
        assertEquals(0xFFFF7A45L, cb.statusDown)
    }

    @Test
    fun `status overrides pass contrast guard`() {
        val built = ThemeBuilder.build(
            AppSettings(themeMode = ThemeMode.DARK, statusNormalArgb = 0xFF051505L),
            systemDark = false,
        )
        assertTrue(built.statusNormal != 0xFF051505L)
        assertTrue(ThemeBuilder.contrastRatio(built.statusNormal, built.background) >= 4.5)
        assertTrue(ThemeBuilder.contrastRatio(built.statusNormal, built.surface) >= 4.5)
    }

    @Test
    fun `parseHex and toHex round trip`() {
        assertEquals(0xFFE5333AL, ThemeBuilder.parseHex("#E5333A"))
        assertEquals(0xFFE5333AL, ThemeBuilder.parseHex("e5333a"))
        assertEquals(0xFF223344L, ThemeBuilder.parseHex("#11223344"))
        assertEquals("#E5333A", ThemeBuilder.toHex(0xFFE5333AL))
        assertNotNull(ThemeBuilder.parseHex("ABC123"))
        assertEquals(null, ThemeBuilder.parseHex("#12345"))
        assertEquals(null, ThemeBuilder.parseHex("zzzzzz"))
    }
}
