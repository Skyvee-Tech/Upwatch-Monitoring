package com.upwatch.app.domain.logic

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes ambang deteksi perangkat rendah untuk hint performa efek kaca. */
class DevicePerformanceTest {
    private val gb = 1024L * 1024 * 1024

    @Test
    fun `low ram flag or small ram or few cores is low spec`() {
        assertTrue(DevicePerformance.isLowSpec(2 * gb, 8, false))
        assertTrue(DevicePerformance.isLowSpec(4 * gb, 4, false))
        assertTrue(DevicePerformance.isLowSpec(8 * gb, 8, true))
    }

    @Test
    fun `modern device is not low spec`() {
        assertFalse(DevicePerformance.isLowSpec(4 * gb, 8, false))
        assertFalse(DevicePerformance.isLowSpec(3 * gb, 6, false))
        // RAM tidak diketahui (0) tidak dianggap rendah hanya karena RAM.
        assertFalse(DevicePerformance.isLowSpec(0L, 8, false))
    }
}
