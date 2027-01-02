package com.upwatch.app.ui.v2.kit

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassSurfaceTest {

    @Test
    fun solid_selalu_solid() {
        assertEquals(
            GlassRendering.Solid,
            resolveGlassRendering(
                level = GlassLevel.Solid,
                nested = false,
                effectsEnabled = true,
                blurSupported = true,
                hazeAvailable = true,
            ),
        )
    }

    @Test
    fun glass_di_dalam_kaca_turun_ke_solid() {
        assertEquals(
            GlassRendering.Solid,
            resolveGlassRendering(
                level = GlassLevel.Glass,
                nested = true,
                effectsEnabled = true,
                blurSupported = true,
                hazeAvailable = true,
            ),
        )
    }

    @Test
    fun efek_dimatikan_turun_ke_solid() {
        assertEquals(
            GlassRendering.Solid,
            resolveGlassRendering(
                level = GlassLevel.Glass,
                nested = false,
                effectsEnabled = false,
                blurSupported = true,
                hazeAvailable = true,
            ),
        )
    }

    @Test
    fun api_31_ke_atas_dengan_haze_memakai_blur() {
        assertEquals(
            GlassRendering.Blur,
            resolveGlassRendering(
                level = GlassLevel.Glass,
                nested = false,
                effectsEnabled = true,
                blurSupported = true,
                hazeAvailable = true,
            ),
        )
    }

    @Test
    fun api_di_bawah_31_memakai_fallback_tanpa_blur() {
        assertEquals(
            GlassRendering.Translucent,
            resolveGlassRendering(
                level = GlassLevel.Glass,
                nested = false,
                effectsEnabled = true,
                blurSupported = false,
                hazeAvailable = true,
            ),
        )
    }

    @Test
    fun haze_tidak_tersedia_memakai_fallback_tanpa_blur() {
        assertEquals(
            GlassRendering.Translucent,
            resolveGlassRendering(
                level = GlassLevel.Glass,
                nested = false,
                effectsEnabled = true,
                blurSupported = true,
                hazeAvailable = false,
            ),
        )
    }

    @Test
    fun opasitas_terkendali_memiliki_batas_bawah_agar_teks_tetap_terbaca() {
        assertEquals(0.58f, controlledGlassFillAlpha(dark = false, amoled = false, fillAlphaScale = 0f), 0.001f)
        assertEquals(0.68f, controlledGlassFillAlpha(dark = true, amoled = false, fillAlphaScale = 0f), 0.001f)
        assertEquals(0.92f, controlledGlassFillAlpha(dark = false, amoled = false, fillAlphaScale = 1f), 0.001f)
        assertEquals(0.90f, controlledGlassFillAlpha(dark = true, amoled = false, fillAlphaScale = 1f), 0.001f)
        assertEquals(0.92f, controlledGlassFillAlpha(dark = true, amoled = true, fillAlphaScale = 1f), 0.001f)
    }

    @Test
    fun opasitas_terkendali_naik_monoton_dan_di_clamp() {
        val lightLow = controlledGlassFillAlpha(dark = false, amoled = false, fillAlphaScale = 0.3f)
        val lightHigh = controlledGlassFillAlpha(dark = false, amoled = false, fillAlphaScale = 1f)
        val darkLow = controlledGlassFillAlpha(dark = true, amoled = false, fillAlphaScale = 0.3f)
        val darkHigh = controlledGlassFillAlpha(dark = true, amoled = false, fillAlphaScale = 1f)
        assert(lightLow in 0.58f..lightHigh && lightHigh <= 0.92f)
        assert(darkLow in 0.68f..darkHigh && darkHigh <= 0.92f)
        assertEquals(
            controlledGlassFillAlpha(dark = false, amoled = false, fillAlphaScale = 0f),
            controlledGlassFillAlpha(dark = false, amoled = false, fillAlphaScale = -1f),
            0.001f,
        )
        assertEquals(
            controlledGlassFillAlpha(dark = false, amoled = false, fillAlphaScale = 1f),
            controlledGlassFillAlpha(dark = false, amoled = false, fillAlphaScale = 2f),
            0.001f,
        )
    }
}
