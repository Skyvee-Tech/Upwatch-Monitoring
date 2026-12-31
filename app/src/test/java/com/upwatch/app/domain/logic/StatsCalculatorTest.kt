package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.domain.model.WeekdayHourFailures
import kotlin.math.ceil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes StatsCalculator: ringkasan, distribusi status, bar uptime, multi-seri, heatmap, dan ranking. */
class StatsCalculatorTest {

    private val now = 10_000_000L
    private val range = MonitorRange.HOURS_24

    private fun monitor(
        id: Long,
        name: String,
        status: MonitorStatus = MonitorStatus.UP,
        isActive: Boolean = true,
        slowThresholdMs: Int = 2_000,
    ) = Monitor(
        id = id,
        name = name,
        type = MonitorType.HTTP,
        target = "https://contoh.id/$id",
        isActive = isActive,
        currentStatus = status,
        slowThresholdMs = slowThresholdMs,
        createdAt = 1L,
    )

    private fun ok(timestamp: Long, responseTimeMs: Int = 120) = CheckResult(
        timestamp = timestamp,
        isSuccess = true,
        statusCode = 200,
        responseTimeMs = responseTimeMs,
    )

    private fun fail(timestamp: Long) = CheckResult(
        timestamp = timestamp,
        isSuccess = false,
        statusCode = 503,
    )

    private fun incident(
        id: Long = 0L,
        monitorId: Long,
        startedAt: Long,
        endedAt: Long?,
    ) = Incident(id = id, monitorId = monitorId, startedAt = startedAt, endedAt = endedAt, reason = "TIMEOUT")

    @Test
    fun `summary aggregates uptime incidents average response and longest downtime`() {
        val monitors = listOf(
            monitor(1, "A"),
            monitor(2, "B"),
        )
        val checks = mapOf(
            1L to listOf(
                ok(now - 4_000, 100),
                fail(now - 3_000),
                ok(now - 2_000, 300),
                fail(now - range.durationMillis - 1_000),
            ),
            2L to listOf(ok(now - 1_000, 200)),
        )
        val incidents = listOf(
            incident(1, 1, startedAt = now - 8_000, endedAt = now - 4_000),
            incident(2, 2, startedAt = now - 3_000, endedAt = null),
            incident(3, 1, startedAt = now - range.durationMillis - 5_000, endedAt = now - 10_000),
        )

        val data = StatsCalculator.build(
            monitors = monitors,
            checksByMonitor = checks,
            incidents = incidents,
            range = range,
            nowMillis = now,
            heatmapFailures = emptyList(),
        )

        assertEquals(75.0, data.summary.overallUptimePercent!!, 0.0001)
        assertEquals(2, data.summary.totalIncidents)
        assertEquals(200.0, data.summary.averageResponseMs!!, 0.0001)
        assertEquals(4_000L, data.summary.longestDowntimeMs)
        assertEquals(range, data.range)
    }

    @Test
    fun `empty data produces null metrics zero counts and empty charts`() {
        val monitors = listOf(monitor(2, "B"), monitor(1, "A"))
        val data = StatsCalculator.build(
            monitors = monitors,
            checksByMonitor = emptyMap(),
            incidents = emptyList(),
            range = range,
            nowMillis = now,
            heatmapFailures = emptyList(),
        )

        assertNull(data.summary.overallUptimePercent)
        assertEquals(0, data.summary.totalIncidents)
        assertNull(data.summary.averageResponseMs)
        assertNull(data.summary.longestDowntimeMs)
        assertEquals(2, data.totalMonitors)
        assertEquals(listOf(2L, 1L), data.uptimeBars.map { it.monitorId })
        assertTrue(data.uptimeBars.all { it.uptimePercent == null })
        assertTrue(data.statusCounts.single().let { it.status == MonitorDisplayStatus.UP && it.count == 2 })
        assertTrue(data.multiLine.series.isEmpty())
        assertEquals(100.0, data.multiLine.maxY, 0.0001)
        assertEquals(168, data.heatmap.cells.size)
        assertEquals(0, data.heatmap.maxCount)
        assertEquals(0, data.heatmap.totalFailures)
        assertNull(data.heatmap.peakCell)
        assertTrue(data.slowestRanking.isEmpty())
        assertTrue(data.mostDownRanking.isEmpty())
    }

    @Test
    fun `uptime bars sort lowest first and put monitors without data last`() {
        val monitors = listOf(
            monitor(1, "A"),
            monitor(2, "B"),
            monitor(3, "C", isActive = false),
        )
        val checks = mapOf(
            1L to listOf(ok(now - 3_000, 100), ok(now - 2_000, 100)),
            2L to listOf(ok(now - 3_000, 100), fail(now - 2_000)),
            3L to emptyList(),
        )

        val data = StatsCalculator.build(monitors, checks, emptyList(), range, now, emptyList())
        val bars = data.uptimeBars

        assertEquals(listOf(2L, 1L, 3L), bars.map { it.monitorId })
        assertEquals(50.0, bars[0].uptimePercent!!, 0.0001)
        assertEquals(100.0, bars[1].uptimePercent!!, 0.0001)
        assertNull(bars[2].uptimePercent)
        assertEquals("B", bars[0].monitorName)
    }

    @Test
    fun `status counts group current display status in fixed order`() {
        val monitors = listOf(
            monitor(1, "Up 1"),
            monitor(2, "Up 2"),
            monitor(3, "Lambat", MonitorStatus.DEGRADED),
            monitor(4, "Down", MonitorStatus.DOWN),
            monitor(5, "Dijeda", MonitorStatus.UP, isActive = false),
            monitor(6, "Belum", MonitorStatus.UNKNOWN),
        )

        val data = StatsCalculator.build(monitors, emptyMap(), emptyList(), range, now, emptyList())

        assertEquals(6, data.totalMonitors)
        assertEquals(
            listOf(
                StatusCount(MonitorDisplayStatus.UP, 2),
                StatusCount(MonitorDisplayStatus.DEGRADED, 1),
                StatusCount(MonitorDisplayStatus.DOWN, 1),
                StatusCount(MonitorDisplayStatus.PAUSED, 1),
                StatusCount(MonitorDisplayStatus.UNKNOWN, 1),
            ),
            data.statusCounts,
        )
    }

    @Test
    fun `multi line keeps five slowest monitors with points and rounded maxY`() {
        val monitors = (1L..7L).map { id -> monitor(id, "M$id") }
        val responses = mapOf(1L to 100, 2L to 1_000, 3L to 200, 4L to 300, 5L to 400, 6L to 500)
        val checks = responses.mapValues { (_, response) ->
            listOf(ok(now - 60_000, response))
        }

        val data = StatsCalculator.build(monitors, checks, emptyList(), range, now, emptyList())
        val multi = data.multiLine

        assertEquals(listOf(2L, 6L, 5L, 4L, 3L), multi.series.map { it.monitorId })
        assertEquals(listOf(1000.0, 500.0, 400.0, 300.0, 200.0), multi.series.map { it.averageMs })
        val expectedMaxY = ceil(1_000.0 * 1.15 / 100.0) * 100.0
        assertEquals(expectedMaxY, multi.maxY, 0.0001)
        assertEquals(now - range.durationMillis, multi.windowStartMillis)
        assertEquals(now, multi.windowEndMillis)
        assertEquals(range.bucketCount, multi.bucketCount)
        val firstPoint = multi.series.first().points.single()
        assertEquals(1000.0, firstPoint.y, 0.0001)
        assertTrue(firstPoint.x in 0 until range.bucketCount)
        assertTrue(multi.hasAnyPoint)

        assertEquals(
            listOf(2L, 6L, 5L),
            data.slowestRanking.map { it.monitorId },
        )
    }

    @Test
    fun `multi line maxY never drops below 100 ms`() {
        val monitors = listOf(monitor(1, "Cepat"))
        val checks = mapOf(1L to listOf(ok(now - 10_000, 40)))

        val data = StatsCalculator.build(monitors, checks, emptyList(), range, now, emptyList())

        assertEquals(100.0, data.multiLine.maxY, 0.0001)
    }

    @Test
    fun `heatmap normalizes to 7 by 24 cells and finds peak`() {
        val input = listOf(
            WeekdayHourFailures(dayOfWeek = 3, hour = 14, failureCount = 5),
            WeekdayHourFailures(dayOfWeek = 1, hour = 0, failureCount = 2),
            WeekdayHourFailures(dayOfWeek = 3, hour = 14, failureCount = 1),
        )

        val data = StatsCalculator.build(emptyList(), emptyMap(), emptyList(), range, now, input)
        val heatmap = data.heatmap

        assertEquals(7 * 24, heatmap.cells.size)
        assertEquals(8, heatmap.totalFailures)
        assertEquals(6, heatmap.maxCount)
        assertEquals(HeatmapCell(3, 14, 6), heatmap.peakCell)
        assertEquals(6, heatmap.cells.single { it.dayOfWeek == 3 && it.hour == 14 }.count)
        assertEquals(2, heatmap.cells.single { it.dayOfWeek == 1 && it.hour == 0 }.count)
        assertEquals(0, heatmap.cells.single { it.dayOfWeek == 7 && it.hour == 23 }.count)
    }

    @Test
    fun `rankings pick top three with deterministic tie break and skip zero incidents`() {
        val monitors = (1L..5L).map { id -> monitor(id, "M$id") }
        val checks = mapOf(
            1L to listOf(ok(now - 60_000, 300)),
            2L to listOf(ok(now - 60_000, 500)),
            3L to listOf(ok(now - 60_000, 300)),
            4L to listOf(ok(now - 60_000, 300)),
            5L to listOf(ok(now - 60_000, 100)),
        )
        val incidents = listOf(
            incident(1, monitorId = 2, startedAt = now - 50_000, endedAt = now - 40_000),
            incident(2, monitorId = 2, startedAt = now - 30_000, endedAt = now - 20_000),
            incident(3, monitorId = 4, startedAt = now - 50_000, endedAt = now - 40_000),
            incident(4, monitorId = 3, startedAt = now - 50_000, endedAt = now - 40_000),
            incident(5, monitorId = 5, startedAt = now - range.durationMillis - 1_000, endedAt = now - 1_000),
        )

        val data = StatsCalculator.build(monitors, checks, incidents, range, now, emptyList())

        assertEquals(listOf(2L, 1L, 3L), data.slowestRanking.map { it.monitorId })
        assertEquals(500.0, data.slowestRanking.first().averageMs, 0.0001)
        assertEquals(listOf(2L, 3L, 4L), data.mostDownRanking.map { it.monitorId })
        assertEquals(listOf(2, 1, 1), data.mostDownRanking.map { it.incidentCount })
        assertEquals("M2", data.mostDownRanking.first().monitorName)
    }
}
