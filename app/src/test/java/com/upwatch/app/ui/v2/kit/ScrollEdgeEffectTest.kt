package com.upwatch.app.ui.v2.kit

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollEdgeEffectTest {

    @Test
    fun api_33_ke_atas_dengan_efek_dan_haze_memakai_blur() {
        assertTrue(
            scrollEdgeBlurAvailable(
                effectsEnabled = true,
                apiLevel = 33,
                hazeAvailable = true,
            ),
        )
    }

    @Test
    fun api_31_android_12_memakai_fade_tanpa_blur() {
        assertFalse(
            scrollEdgeBlurAvailable(
                effectsEnabled = true,
                apiLevel = 31,
                hazeAvailable = true,
            ),
        )
    }

    @Test
    fun efek_dimatikan_memakai_fade_tanpa_blur() {
        assertFalse(
            scrollEdgeBlurAvailable(
                effectsEnabled = false,
                apiLevel = 34,
                hazeAvailable = true,
            ),
        )
    }

    @Test
    fun haze_tidak_tersedia_memakai_fade_tanpa_blur() {
        assertFalse(
            scrollEdgeBlurAvailable(
                effectsEnabled = true,
                apiLevel = 34,
                hazeAvailable = false,
            ),
        )
    }
}
