package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tes perkiraan ukuran ekspor JSON/CSV (Flying Card Ekspor Data 32/36). */
class ExportEstimatorTest {

    @Test
    fun `json estimate includes envelope monitors checks and incidents`() {
        val coverage = ExportCoverage(monitorCount = 2, checkCount = 10, incidentCount = 3)
        val expected = 512L + 10 * 96L + 2 * 260L + 3 * 160L
        assertEquals(expected, ExportEstimator.estimateBytes(coverage, json = true))
    }

    @Test
    fun `csv estimate counts header and checks only`() {
        val coverage = ExportCoverage(monitorCount = 12, checkCount = 1_000, incidentCount = 50)
        assertEquals(64L + 1_000 * 58L, ExportEstimator.estimateBytes(coverage, json = false))
    }

    @Test
    fun `negative counts are clamped to zero`() {
        val coverage = ExportCoverage(monitorCount = -1, checkCount = -5, incidentCount = -2)
        assertEquals(512L, ExportEstimator.estimateBytes(coverage, json = true))
        assertEquals(64L, ExportEstimator.estimateBytes(coverage, json = false))
    }

    @Test
    fun `formatSize handles loading small kb and mb`() {
        assertEquals("Menghitung...", ExportEstimator.formatSize(null))
        assertEquals("~<1 KB", ExportEstimator.formatSize(0))
        assertEquals("~<1 KB", ExportEstimator.formatSize(1023))
        assertEquals("~1 KB", ExportEstimator.formatSize(1024))
        assertEquals("~428 KB", ExportEstimator.formatSize(428L * 1024L))
        assertEquals("~1,2 MB", ExportEstimator.formatSize(1_200_000L))
    }
}
