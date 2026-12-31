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

    @Test
    fun `seconds interval uses tolerance capped at interval for worker due`() {
        // Interval di bawah 1 menit: toleransi dibatasi interval itu sendiri (ambang nol), sama seperti 1 menit.
        val secondMonitor = monitor(id = 7L, lastCheckedAt = now - 1_000L).copy(intervalSeconds = 5)
        assertTrue(isMonitorDue(secondMonitor, now))
        assertTrue(isMonitorDue(secondMonitor.copy(lastCheckedAt = now), now))
        // Interval 1 menit: toleransi terbatas 1 menit sehingga ambang nol (selalu due), sama seperti sebelumnya.
        val minuteMonitor = monitor(id = 8L, lastCheckedAt = now).copy(intervalSeconds = 60)
        assertTrue(isMonitorDue(minuteMonitor, now))
        // Interval 2 menit: toleransi 1 menit, due tepat di ambang 60 detik.
        val twoMinute = monitor(id = 10L, lastCheckedAt = now).copy(intervalSeconds = 120)
        assertFalse(isMonitorDue(twoMinute, now + 59_000L))
        assertTrue(isMonitorDue(twoMinute, now + 60_000L))
        // Interval 15 menit ke atas tetap memakai toleransi 1 menit seperti sebelumnya.
        val longMonitor = monitor(id = 9L).copy(intervalSeconds = 900)
        assertTrue(isMonitorDue(longMonitor.copy(lastCheckedAt = now - 14 * 60_000L), now))
    }

    @Test
    fun `foregroundDueMonitors only takes sub-15-minute intervals without tolerance`() {
        val oneSecond = monitor(id = 1L, lastCheckedAt = now - 1_000L).copy(intervalSeconds = 1)
        val almostDue = monitor(id = 2L, lastCheckedAt = now - 4_000L).copy(intervalSeconds = 5)
        val due = monitor(id = 3L, lastCheckedAt = now - 5_000L).copy(intervalSeconds = 5)
        val paused = monitor(id = 4L, lastCheckedAt = now - 10_000L, isActive = false).copy(intervalSeconds = 5)
        val workerRange = monitor(id = 5L, lastCheckedAt = now - 20 * 60_000L).copy(intervalSeconds = 900)
        val result = foregroundDueMonitors(
            listOf(oneSecond, almostDue, due, paused, workerRange),
            now,
        )
        assertEquals(listOf(1L, 3L), result.map { it.id })
        // Belum pernah dicek dianggap due untuk ticker foreground.
        val never = monitor(id = 6L, lastCheckedAt = null).copy(intervalSeconds = 10)
        assertEquals(listOf(6L), foregroundDueMonitors(listOf(never), now).map { it.id })
    }
}
