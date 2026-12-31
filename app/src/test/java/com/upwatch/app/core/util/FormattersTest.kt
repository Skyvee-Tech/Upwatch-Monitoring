package com.upwatch.app.core.util

import com.upwatch.app.domain.model.MonitorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tes format angka/waktu gaya Indonesia dan ringkasan target buat kartu monitor. */
class FormattersTest {

    @Test
    fun `formatPercent uses indonesian decimal comma and two decimals`() {
        assertEquals("99,87%", formatPercent(99.87))
        assertEquals("100,00%", formatPercent(100.0))
        assertEquals("0,50%", formatPercent(0.5))
    }

    @Test
    fun `formatPercent shows em dash when data is missing`() {
        assertEquals("—", formatPercent(null))
    }

    @Test
    fun `formatCount groups thousands with dot`() {
        assertEquals("1.234", formatCount(1234))
        assertEquals("7", formatCount(7))
        assertEquals("—", formatCount(null))
    }

    @Test
    fun `formatMs adds indonesian grouped milliseconds`() {
        assertEquals("245 ms", formatMs(245))
        assertEquals("1.234 ms", formatMs(1234))
        assertEquals("—", formatMs(null))
    }

    @Test
    fun `displayTarget strips scheme and trailing slash for http monitors`() {
        assertEquals("api.upwatch.id/health", displayTarget("https://api.upwatch.id/health", MonitorType.HTTP))
        assertEquals("192.168.1.1:8080", displayTarget("http://192.168.1.1:8080/", MonitorType.HTTP))
        assertEquals("db.contoh.id:5432", displayTarget("db.contoh.id:5432", MonitorType.TCP))
        assertEquals("localhost:8080", displayTarget("localhost:8080", MonitorType.TCP))
    }

    @Test
    fun `relativeTime returns null without timestamp`() {
        assertNull(relativeTime(null, 10_000L))
    }

    @Test
    fun `relativeTime treats future timestamps and fresh checks as just now`() {
        val now = 1_000_000L
        assertEquals(RelativeTime.JustNow, relativeTime(now + 5_000L, now))
        assertEquals(RelativeTime.JustNow, relativeTime(now, now))
        assertEquals(RelativeTime.JustNow, relativeTime(now - 9_999L, now))
    }

    @Test
    fun `relativeTime picks seconds minutes hours and days`() {
        val now = 10L * 86_400_000L
        assertEquals(RelativeTime.Seconds(10), relativeTime(now - 10_000L, now))
        assertEquals(RelativeTime.Seconds(59), relativeTime(now - 59_000L, now))
        assertEquals(RelativeTime.Minutes(1), relativeTime(now - 60_000L, now))
        assertEquals(RelativeTime.Minutes(2), relativeTime(now - 125_000L, now))
        assertEquals(RelativeTime.Minutes(59), relativeTime(now - 59L * 60_000L - 59_000L, now))
        assertEquals(RelativeTime.Hours(1), relativeTime(now - 60L * 60_000L, now))
        assertEquals(RelativeTime.Hours(23), relativeTime(now - 23L * 3_600_000L, now))
        assertEquals(RelativeTime.Days(1), relativeTime(now - 24L * 3_600_000L, now))
        assertEquals(RelativeTime.Days(3), relativeTime(now - 3L * 86_400_000L - 5_000L, now))
    }
}
