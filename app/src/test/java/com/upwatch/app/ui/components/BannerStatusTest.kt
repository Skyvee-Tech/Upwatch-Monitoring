package com.upwatch.app.ui.components

import com.upwatch.app.ui.dashboard.DashboardSummary
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tes pemilihan nada banner global dari ringkasan dashboard. */
class BannerStatusTest {

    @Test
    fun `down services produce critical banner with down count`() {
        val summary = DashboardSummary(total = 7, up = 4, down = 2, averageResponseMs = 200)
        assertEquals(BannerStatus(BannerTone.CRITICAL, 2), bannerStatusFor(summary))
    }

    @Test
    fun `healthy only when every visible service is up`() {
        val summary = DashboardSummary(total = 4, up = 4, down = 0, averageResponseMs = 150)
        assertEquals(BannerStatus(BannerTone.HEALTHY, 0), bannerStatusFor(summary))
    }

    @Test
    fun `degraded paused or unknown services fall into warning count`() {
        val summary = DashboardSummary(total = 5, up = 3, down = 0, averageResponseMs = null)
        assertEquals(BannerStatus(BannerTone.WARNING, 2), bannerStatusFor(summary))
    }
}
