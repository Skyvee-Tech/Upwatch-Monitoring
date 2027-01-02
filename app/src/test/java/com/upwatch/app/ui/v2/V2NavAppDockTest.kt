package com.upwatch.app.ui.v2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V2NavAppDockTest {

    @Test
    fun geser_jari_ke_kanan_mendorong_halaman_berikutnya() {
        assertTrue(dockDragDelta(dragAmount = 12f, dragScale = 4.5f) > 0f)
    }

    @Test
    fun geser_jari_ke_kiri_mendorong_halaman_sebelumnya() {
        assertTrue(dockDragDelta(dragAmount = -12f, dragScale = 4.5f) < 0f)
    }

    @Test
    fun skala_delta_mengikuti_lebar_layar_dan_tab() {
        assertEquals(4.5f, dockDragScale(windowWidthPx = 720, tabWidthPx = 160f, tabCount = 4), 0.001f)
        assertEquals(4f, dockDragScale(windowWidthPx = 0, tabWidthPx = 160f, tabCount = 4), 0.001f)
    }

    @Test
    fun fling_kanan_ke_halaman_berikutnya() {
        assertEquals(2, dockSettleTarget(velocityX = 900f, flingThreshold = 300f, fractionalPage = 1.2f))
    }

    @Test
    fun fling_kiri_ke_halaman_sebelumnya() {
        assertEquals(0, dockSettleTarget(velocityX = -900f, flingThreshold = 300f, fractionalPage = 0.8f))
    }

    @Test
    fun tanpa_fling_snap_ke_halaman_terdekat() {
        assertEquals(0, dockSettleTarget(velocityX = 0f, flingThreshold = 300f, fractionalPage = 0.4f))
        assertEquals(1, dockSettleTarget(velocityX = 0f, flingThreshold = 300f, fractionalPage = 0.6f))
    }
}
