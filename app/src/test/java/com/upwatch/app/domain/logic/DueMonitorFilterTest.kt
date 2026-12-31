package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes logika "jatuh tempo" worker (PRD §9.1): toleransi 1 menit, paused, null, dan jam mundur. */
class DueMonitorFilterTest {

    private val now = 1_800_000_000_000L

    private fun monitor(
        id: Long = 1L,
        intervalMinutes: Int = 15,
        lastCheckedAt: Long? = null,
        isActive: Boolean = true,
    ) = Monitor(
        id = id,
        name = "Monitor $id",
        type = MonitorType.HTTP,
        target = "https://contoh.id",
        intervalMinutes = intervalMinutes,
        isActive = isActive,
        lastCheckedAt = lastCheckedAt,
        createdAt = 100L,
    )

    @Test
    fun `never checked active monitor is due`() {
        assertTrue(isMonitorDue(monitor(lastCheckedAt = null), now))
    }

    @Test
    fun `paused monitor is never due even when overdue or never checked`() {
        assertFalse(isMonitorDue(monitor(lastCheckedAt = null, isActive = false), now))
        assertFalse(isMonitorDue(monitor(lastCheckedAt = now - 60 * 60_000L, isActive = false), now))
    }

    @Test
    fun `fifteen minute interval is due after fourteen minutes including exact boundary`() {
        assertTrue(isMonitorDue(monitor(intervalMinutes = 15, lastCheckedAt = now - 14 * 60_000L), now))
        assertFalse(isMonitorDue(monitor(intervalMinutes = 15, lastCheckedAt = now - 14 * 60_000L + 1L), now))
        assertTrue(isMonitorDue(monitor(intervalMinutes = 15, lastCheckedAt = now - 15 * 60_000L), now))
    }

    @Test
    fun `thirty sixty and one hundred eighty minute intervals subtract one minute tolerance`() {
        assertTrue(isMonitorDue(monitor(intervalMinutes = 30, lastCheckedAt = now - 29 * 60_000L), now))
        assertFalse(isMonitorDue(monitor(intervalMinutes = 30, lastCheckedAt = now - 28 * 60_000L - 59_000L), now))
        assertTrue(isMonitorDue(monitor(intervalMinutes = 60, lastCheckedAt = now - 59 * 60_000L), now))
        assertFalse(isMonitorDue(monitor(intervalMinutes = 60, lastCheckedAt = now - 58 * 60_000L), now))
        assertTrue(isMonitorDue(monitor(intervalMinutes = 180, lastCheckedAt = now - 179 * 60_000L), now))
        assertFalse(isMonitorDue(monitor(intervalMinutes = 180, lastCheckedAt = now - 178 * 60_000L), now))
    }

    @Test
    fun `one minute interval has zero threshold and is due immediately`() {
        assertTrue(isMonitorDue(monitor(intervalMinutes = 1, lastCheckedAt = now), now))
        assertFalse(isMonitorDue(monitor(intervalMinutes = 1, lastCheckedAt = now + 1L), now))
    }

    @Test
    fun `clock moved backwards makes monitor not due`() {
        assertFalse(isMonitorDue(monitor(lastCheckedAt = now + 5 * 60_000L), now))
    }

    @Test
    fun `dueMonitors keeps only due active monitors in original order`() {
        val notDue = monitor(id = 1L, lastCheckedAt = now - 5 * 60_000L)
        val dueFirst = monitor(id = 2L, lastCheckedAt = now - 20 * 60_000L)
        val paused = monitor(id = 3L, lastCheckedAt = now - 20 * 60_000L, isActive = false)
        val dueSecond = monitor(id = 4L, lastCheckedAt = null, intervalMinutes = 30)
        val result = dueMonitors(listOf(notDue, dueFirst, paused, dueSecond), now)
        assertEquals(listOf(2L, 4L), result.map { it.id })
    }
}
