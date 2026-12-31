package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.WeekdayHourFailures
import com.upwatch.app.domain.model.displayStatus
import kotlin.math.ceil
import kotlin.math.max

/** Ringkasan angka Statistik untuk rentang aktif (PRD 10.4-D & 10.5). */
data class StatsSummary(
    val overallUptimePercent: Double?,
    val totalIncidents: Int,
    val averageResponseMs: Double?,
    val longestDowntimeMs: Long?,
)

/** Satu irisan donut: status tampilan monitor saat ini + jumlahnya. */
data class StatusCount(val status: MonitorDisplayStatus, val count: Int)

/** Satu bar uptime per monitor; [uptimePercent] null kalau belum ada check di rentang. */
data class MonitorUptimeBar(
    val monitorId: Long,
    val monitorName: String,
    val uptimePercent: Double?,
)

/** Satu seri multi-line: rata-rata respons monitor + titik bucket hasil Downsampler. */
data class MultiLineSeries(
    val monitorId: Long,
    val monitorName: String,
    val averageMs: Double,
    val points: List<ChartPoint>,
)

/** Data siap gambar untuk line multi-seri respons (PRD 10.5). */
data class MultiLineChartData(
    val series: List<MultiLineSeries>,
    val maxY: Double,
    val windowStartMillis: Long,
    val windowEndMillis: Long,
    val bucketCount: Int,
) {
    val hasAnyPoint: Boolean get() = series.any { it.points.isNotEmpty() }
}

/** Satu sel heatmap 7x24; [dayOfWeek] 1 = Senin ... 7 = Minggu, [hour] 0-23. */
data class HeatmapCell(
    val dayOfWeek: Int,
    val hour: Int,
    val count: Int,
)

/** Data heatmap ternormalisasi 168 sel + total, nilai maksimum, dan sel puncak. */
data class HeatmapData(
    val cells: List<HeatmapCell>,
    val totalFailures: Int,
    val maxCount: Int,
    val peakCell: HeatmapCell?,
)

/** Satu baris ranking "3 paling lambat". */
data class SlowestMonitor(
    val monitorId: Long,
    val monitorName: String,
    val averageMs: Double,
)

/** Satu baris ranking "3 paling sering down". */
data class MostDownMonitor(
    val monitorId: Long,
    val monitorName: String,
    val incidentCount: Int,
)

/** Seluruh data layar Statistik yang sudah dihitung untuk satu rentang. */
data class StatsData(
    val range: MonitorRange,
    val summary: StatsSummary,
    val totalMonitors: Int,
    val statusCounts: List<StatusCount>,
    val uptimeBars: List<MonitorUptimeBar>,
    val multiLine: MultiLineChartData,
    val heatmap: HeatmapData,
    val slowestRanking: List<SlowestMonitor>,
    val mostDownRanking: List<MostDownMonitor>,
)

/**
 * Kalkulator murni untuk layar Statistik. Semua angka mengikuti jendela rentang aktif
 * `[now - durasi, now]`; heatmap selalu 30 hari karena datanya memang berasal dari query 30 hari.
 */
object StatsCalculator {

    private val StatusOrder = listOf(
        MonitorDisplayStatus.UP,
        MonitorDisplayStatus.DEGRADED,
        MonitorDisplayStatus.DOWN,
        MonitorDisplayStatus.PAUSED,
        MonitorDisplayStatus.UNKNOWN,
    )
    private const val MIN_BASELINE_MS = 100.0
    private const val HEADROOM = 1.15
    private const val ROUND_STEP_MS = 100.0
    private const val TOP_RANKING_LIMIT = 3
    private const val TOP_SERIES_LIMIT = 5

    fun build(
        monitors: List<Monitor>,
        checksByMonitor: Map<Long, List<CheckResult>>,
        incidents: List<Incident>,
        range: MonitorRange,
        nowMillis: Long,
        heatmapFailures: List<WeekdayHourFailures>,
    ): StatsData {
        val windowStart = range.sinceMillis(nowMillis)
        val monitorIds = monitors.mapTo(HashSet()) { it.id }
        val inWindowChecks = monitors.associate { monitor ->
            monitor.id to checksByMonitor[monitor.id].orEmpty().filterInWindow(windowStart, nowMillis)
        }
        val inWindowIncidents = incidents.filter {
            it.startedAt in windowStart..nowMillis && it.monitorId in monitorIds
        }

        val allChecks = inWindowChecks.values.flatten()
        val overallUptime = if (allChecks.isEmpty()) {
            null
        } else {
            allChecks.count { it.isSuccess } * 100.0 / allChecks.size
        }
        val successResponses = allChecks
            .asSequence()
            .filter { it.isSuccess }
            .mapNotNull { it.responseTimeMs }
            .toList()
        val averageResponse = successResponses.takeIf { it.isNotEmpty() }?.average()
        val longestDowntime = inWindowIncidents.maxOfOrNull { incident ->
            ((incident.endedAt ?: nowMillis) - incident.startedAt).coerceAtLeast(0L)
        }

        val averageByMonitor = LinkedHashMap<Long, Double>()
        val bucketsByMonitor = LinkedHashMap<Long, List<ChartPoint>>()
        monitors.forEach { monitor ->
            val checks = inWindowChecks.getValue(monitor.id)
            val responses = checks
                .asSequence()
                .filter { it.isSuccess }
                .mapNotNull { it.responseTimeMs }
                .toList()
            if (responses.isNotEmpty()) {
                averageByMonitor[monitor.id] = responses.average()
            }
            val buckets = Downsampler.downsample(
                results = checks,
                fromMillis = windowStart,
                toMillis = nowMillis,
                bucketCount = range.bucketCount,
                slowThresholdMs = monitor.slowThresholdMs,
            )
            val points = buckets.mapIndexedNotNull { index, bucket ->
                bucket.averageResponseMs?.let { ChartPoint(index, it) }
            }
            if (points.isNotEmpty()) bucketsByMonitor[monitor.id] = points
        }

        val statusCounts = StatusOrder.mapNotNull { status ->
            val count = monitors.count { it.displayStatus() == status }
            if (count > 0) StatusCount(status, count) else null
        }

        val uptimeBars = monitors
            .map { monitor ->
                MonitorUptimeBar(
                    monitorId = monitor.id,
                    monitorName = monitor.name,
                    uptimePercent = UptimeCalculator.uptimePercent(inWindowChecks.getValue(monitor.id)),
                )
            }
            .sortedWith(
                compareBy<MonitorUptimeBar> { it.uptimePercent == null }
                    .thenBy { it.uptimePercent ?: 0.0 },
            )

        val multiLineSeries = monitors
            .mapNotNull { monitor ->
                val points = bucketsByMonitor[monitor.id] ?: return@mapNotNull null
                val average = averageByMonitor[monitor.id] ?: return@mapNotNull null
                MultiLineSeries(
                    monitorId = monitor.id,
                    monitorName = monitor.name,
                    averageMs = average,
                    points = points,
                )
            }
            .sortedWith(compareByDescending<MultiLineSeries> { it.averageMs }.thenBy { it.monitorId })
            .take(TOP_SERIES_LIMIT)
        val highestPoint = multiLineSeries.maxOfOrNull { series -> series.points.maxOf { it.y } } ?: 0.0
        val maxY = max(
            MIN_BASELINE_MS,
            ceil(highestPoint * HEADROOM / ROUND_STEP_MS) * ROUND_STEP_MS,
        )

        val heatmap = normalizeHeatmap(heatmapFailures)

        val slowestRanking = monitors
            .mapNotNull { monitor ->
                averageByMonitor[monitor.id]?.let { average ->
                    SlowestMonitor(monitor.id, monitor.name, average)
                }
            }
            .sortedWith(compareByDescending<SlowestMonitor> { it.averageMs }.thenBy { it.monitorId })
            .take(TOP_RANKING_LIMIT)

        val incidentCounts = inWindowIncidents.groupingBy { it.monitorId }.eachCount()
        val mostDownRanking = monitors
            .mapNotNull { monitor ->
                val count = incidentCounts[monitor.id]?.takeIf { it > 0 } ?: return@mapNotNull null
                MostDownMonitor(monitor.id, monitor.name, count)
            }
            .sortedWith(compareByDescending<MostDownMonitor> { it.incidentCount }.thenBy { it.monitorId })
            .take(TOP_RANKING_LIMIT)

        return StatsData(
            range = range,
            summary = StatsSummary(
                overallUptimePercent = overallUptime,
                totalIncidents = inWindowIncidents.size,
                averageResponseMs = averageResponse,
                longestDowntimeMs = longestDowntime,
            ),
            totalMonitors = monitors.size,
            statusCounts = statusCounts,
            uptimeBars = uptimeBars,
            multiLine = MultiLineChartData(
                series = multiLineSeries,
                maxY = maxY,
                windowStartMillis = windowStart,
                windowEndMillis = nowMillis,
                bucketCount = range.bucketCount,
            ),
            heatmap = heatmap,
            slowestRanking = slowestRanking,
            mostDownRanking = mostDownRanking,
        )
    }

    private fun List<CheckResult>.filterInWindow(fromMillis: Long, toMillis: Long): List<CheckResult> =
        filter { it.timestamp in fromMillis..toMillis }

    private fun normalizeHeatmap(input: List<WeekdayHourFailures>): HeatmapData {
        val counts = Array(8) { IntArray(24) }
        input.forEach { item ->
            if (item.dayOfWeek !in 1..7 || item.hour !in 0..23 || item.failureCount <= 0) return@forEach
            counts[item.dayOfWeek][item.hour] += item.failureCount
        }
        val cells = buildList(7 * 24) {
            for (day in 1..7) {
                for (hour in 0..23) {
                    add(HeatmapCell(dayOfWeek = day, hour = hour, count = counts[day][hour]))
                }
            }
        }
        val total = cells.sumOf { it.count }
        val maxCount = cells.maxOfOrNull { it.count } ?: 0
        val peak = if (maxCount > 0) cells.firstOrNull { it.count == maxCount } else null
        return HeatmapData(
            cells = cells,
            totalFailures = total,
            maxCount = maxCount,
            peakCell = peak,
        )
    }
}
