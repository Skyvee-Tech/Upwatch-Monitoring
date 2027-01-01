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
}
