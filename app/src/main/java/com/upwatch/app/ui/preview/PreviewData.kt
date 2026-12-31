package com.upwatch.app.ui.preview

import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.logic.StatsCalculator
import com.upwatch.app.domain.logic.StatsData
import com.upwatch.app.domain.model.BucketStatus
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.domain.model.ResponseStats
import com.upwatch.app.domain.model.SeriesBucket
import com.upwatch.app.domain.model.WeekdayHourFailures
import com.upwatch.app.ui.dashboard.DashboardFilter
import com.upwatch.app.ui.dashboard.DashboardMonitorItem
import com.upwatch.app.ui.dashboard.DashboardSummary
import com.upwatch.app.ui.dashboard.DashboardUiState
import com.upwatch.app.ui.monitor.MonitorDetailUiState
import com.upwatch.app.ui.stats.StatsUiState
import kotlin.math.roundToInt

/**
 * Data palsu deterministik buat @Preview (dark & light) dan screenshot dokumentasi.
 * Jamnya tetap supaya label relatif seperti "1 menit lalu" nggak berubah tiap preview.
 */
object PreviewData {
    const val NOW = 1_800_000_000_000L

    private const val MINUTE_MS = 60_000L
    private const val DAY_MS = 86_400_000L

    /** 30 check terakhir berurutan lama -> baru; indeks di [failures] dibikin gagal. */
    fun sparkline(
        failures: Set<Int> = emptySet(),
        baseMs: Int = 180,
        count: Int = 30,
        lastTimestamp: Long = NOW - MINUTE_MS,
    ): List<CheckResult> {
        val step = (baseMs / 18f).coerceAtLeast(2f)
        return List(count) { index ->
            val failed = index in failures
            val wave = ((index * 37) % 13) - 6
            CheckResult(
                timestamp = lastTimestamp - (count - 1 - index) * MINUTE_MS,
                isSuccess = !failed,
                statusCode = if (failed) 503 else 200,
                responseTimeMs = if (failed) null else (baseMs + wave * step).roundToInt().coerceAtLeast(35),
                errorType = if (failed) CheckErrorType.HTTP_STATUS else null,
                attempts = if (failed) 3 else 1,
            )
        }
    }

    fun item(
        id: Long,
        name: String,
        target: String,
        status: MonitorDisplayStatus,
        lastResponseTimeMs: Int?,
        uptime24hPercent: Double?,
        sparkline: List<CheckResult>,
        lastCheckedAt: Long? = NOW - 2 * MINUTE_MS,
        type: MonitorType = MonitorType.HTTP,
    ): DashboardMonitorItem {
        val currentStatus = when (status) {
            MonitorDisplayStatus.UP -> MonitorStatus.UP
            MonitorDisplayStatus.DOWN -> MonitorStatus.DOWN
            MonitorDisplayStatus.DEGRADED -> MonitorStatus.DEGRADED
            MonitorDisplayStatus.PAUSED, MonitorDisplayStatus.UNKNOWN -> MonitorStatus.UNKNOWN
        }
        val monitor = Monitor(
            id = id,
            name = name,
            type = type,
            target = target,
            isActive = status != MonitorDisplayStatus.PAUSED,
            currentStatus = currentStatus,
            lastCheckedAt = lastCheckedAt,
            lastResponseTimeMs = lastResponseTimeMs,
            sortOrder = id.toInt(),
            createdAt = NOW - 30 * DAY_MS,
        )
        return DashboardMonitorItem(
            monitor = monitor,
            displayStatus = status,
            sparkline = sparkline,
            uptime24hPercent = uptime24hPercent,
        )
    }

    val websiteItem = item(
        id = 1,
        name = "Website Utama",
        target = "https://upwatch.id",
        status = MonitorDisplayStatus.UP,
        lastResponseTimeMs = 218,
        uptime24hPercent = 99.92,
        sparkline = sparkline(baseMs = 210, lastTimestamp = NOW - MINUTE_MS),
        lastCheckedAt = NOW - MINUTE_MS,
    )

    val apiItem = item(
        id = 2,
        name = "API Publik",
        target = "https://api.upwatch.id/v1/health",
        status = MonitorDisplayStatus.UP,
        lastResponseTimeMs = 145,
        uptime24hPercent = 99.87,
        sparkline = sparkline(baseMs = 150, lastTimestamp = NOW - 2 * MINUTE_MS),
        lastCheckedAt = NOW - 2 * MINUTE_MS,
    )

    val statusPageItem = item(
        id = 3,
        name = "Status Page",
        target = "https://status.upwatch.id",
        status = MonitorDisplayStatus.UP,
        lastResponseTimeMs = 96,
        uptime24hPercent = 100.0,
        sparkline = sparkline(baseMs = 100, lastTimestamp = NOW - 2 * MINUTE_MS),
        lastCheckedAt = NOW - 2 * MINUTE_MS,
    )

    val emailItem = item(
        id = 4,
        name = "Layanan Email",
        target = "https://mail.upwatch.id",
        status = MonitorDisplayStatus.UP,
        lastResponseTimeMs = 312,
        uptime24hPercent = 99.74,
        sparkline = sparkline(failures = setOf(8), baseMs = 300, lastTimestamp = NOW - 2 * MINUTE_MS),
        lastCheckedAt = NOW - 2 * MINUTE_MS,
    )

    val shopItem = item(
        id = 5,
        name = "Toko Online",
        target = "https://toko.contoh.id",
        status = MonitorDisplayStatus.DEGRADED,
        lastResponseTimeMs = 2_460,
        uptime24hPercent = 98.61,
        sparkline = sparkline(baseMs = 2_400, lastTimestamp = NOW - MINUTE_MS),
        lastCheckedAt = NOW - MINUTE_MS,
    )

    val databaseItem = item(
        id = 6,
        name = "Server Database",
        target = "db.contoh.id:5432",
        status = MonitorDisplayStatus.DOWN,
        lastResponseTimeMs = null,
        uptime24hPercent = 95.20,
        sparkline = sparkline(
            failures = (24..29).toSet(),
            baseMs = 215,
            lastTimestamp = NOW - 2 * MINUTE_MS,
        ),
        lastCheckedAt = NOW - 2 * MINUTE_MS,
        type = MonitorType.TCP,
    )

    val oldServerItem = item(
        id = 7,
        name = "Server Lama",
        target = "http://192.168.1.10:8080",
        status = MonitorDisplayStatus.PAUSED,
        lastResponseTimeMs = 240,
        uptime24hPercent = null,
        sparkline = sparkline(baseMs = 245, lastTimestamp = NOW - 3 * DAY_MS),
        lastCheckedAt = NOW - 3 * DAY_MS,
    )

    val contentItems: List<DashboardMonitorItem> = listOf(
        websiteItem,
        apiItem,
        statusPageItem,
        emailItem,
        shopItem,
        databaseItem,
        oldServerItem,
    )

    fun summaryFor(items: List<DashboardMonitorItem>): DashboardSummary {
        val responses = items.mapNotNull { it.monitor.lastResponseTimeMs }
        return DashboardSummary(
            total = items.size,
            up = items.count { it.displayStatus == MonitorDisplayStatus.UP },
            down = items.count { it.displayStatus == MonitorDisplayStatus.DOWN },
            averageResponseMs = responses.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            lastCheckedAt = items.mapNotNull { it.monitor.lastCheckedAt }.maxOrNull(),
        )
    }

    val contentState = DashboardUiState.Content(
        summary = summaryFor(contentItems),
        monitors = contentItems,
        activeFilter = DashboardFilter.ALL,
        isRefreshing = false,
    )

    val emptyState: DashboardUiState = DashboardUiState.Empty
    val loadingState: DashboardUiState = DashboardUiState.Loading
    val errorState: DashboardUiState = DashboardUiState.Error(message = null)

    // --- Data layar Detail monitor (Fase 7) ---

    private val minuteMs = MINUTE_MS
    private val hourMs = 60 * minuteMs
    private val dayMs = DAY_MS

    /**
     * 90 bucket untuk satu rentang; [downIndices], [degradedIndices], [nodataIndices] menentukan
     * status per indeks (0 = paling lama). Nilai respons diberi gelombang deterministik.
     */
    fun detailBuckets(
        baseMs: Int,
        degradedMs: Int = baseMs,
        downIndices: Set<Int> = emptySet(),
        degradedIndices: Set<Int> = emptySet(),
        nodataIndices: Set<Int> = emptySet(),
        range: MonitorRange = MonitorRange.HOURS_24,
    ): List<SeriesBucket> {
        val start = NOW - range.durationMillis
        val width = range.durationMillis / range.bucketCount
        return List(range.bucketCount) { index ->
            val wave = (((index * 29) % 17) - 8) / 100.0
            val status = when {
                index in nodataIndices -> BucketStatus.NODATA
                index in downIndices -> BucketStatus.DOWN
                index in degradedIndices -> BucketStatus.DEGRADED
                else -> BucketStatus.UP
            }
            val average = when (status) {
                BucketStatus.NODATA, BucketStatus.DOWN -> null
                BucketStatus.DEGRADED -> (degradedMs * (1 + wave)).roundToInt()
                BucketStatus.UP -> (baseMs * (1 + wave)).roundToInt()
            }
            SeriesBucket(
                startMillis = start + index * width,
                endMillis = start + (index + 1) * width,
                status = status,
                averageResponseMs = average?.toDouble(),
                checkCount = if (status == BucketStatus.NODATA) 0 else 15,
            )
        }
    }

    /** Riwayat check terbaru dulu (sesuai urutan DAO); indeks [failures] dihitung dari yang terlama. */
    private fun detailChecks(
        failures: Set<Int> = emptySet(),
        baseMs: Int,
        count: Int = 50,
        lastTimestamp: Long = NOW - MINUTE_MS,
    ): List<CheckResult> = sparkline(
        failures = failures,
        baseMs = baseMs,
        count = count,
        lastTimestamp = lastTimestamp,
    ).reversed()

    val healthyDetailState = MonitorDetailUiState(
        isLoading = false,
        monitor = websiteItem.monitor,
        range = MonitorRange.HOURS_24,
        series = detailBuckets(baseMs = 214),
        uptimePercent = 99.92,
        stats = ResponseStats(averageMs = 218.4, minMs = 186, maxMs = 264, p95Ms = 252),
        incidents = emptyList(),
        recentChecks = detailChecks(baseMs = 210),
    )

    val incidentDetailState = MonitorDetailUiState(
        isLoading = false,
        monitor = shopItem.monitor,
        range = MonitorRange.HOURS_24,
        series = detailBuckets(
            baseMs = 240,
            degradedMs = 2_400,
            downIndices = setOf(22, 23),
            degradedIndices = (30..37).toSet() + (58..61).toSet(),
        ),
        uptimePercent = 98.61,
        stats = ResponseStats(averageMs = 412.6, minMs = 188, maxMs = 2_548, p95Ms = 2_380),
        incidents = listOf(
            Incident(
                id = 1L,
                monitorId = shopItem.monitor.id,
                startedAt = NOW - dayMs,
                endedAt = NOW - dayMs + 12 * minuteMs + 25_000L,
                reason = "TIMEOUT",
            ),
            Incident(
                id = 2L,
                monitorId = shopItem.monitor.id,
                startedAt = NOW - 5 * hourMs,
                endedAt = NOW - 5 * hourMs + 45 * minuteMs,
                reason = "HTTP_STATUS",
            ),
        ),
        recentChecks = detailChecks(failures = setOf(44, 45, 47), baseMs = 240),
    )

    val downDetailState = MonitorDetailUiState(
        isLoading = false,
        monitor = databaseItem.monitor,
        range = MonitorRange.HOURS_24,
        series = detailBuckets(
            baseMs = 232,
            degradedMs = 2_300,
            nodataIndices = (0..5).toSet(),
            degradedIndices = (70..74).toSet(),
            downIndices = (84..89).toSet(),
        ),
        uptimePercent = 91.48,
        stats = ResponseStats(averageMs = 268.9, minMs = 184, maxMs = 2_310, p95Ms = 1_240),
        incidents = listOf(
            Incident(
                id = 3L,
                monitorId = databaseItem.monitor.id,
                startedAt = NOW - 24 * minuteMs,
                endedAt = null,
                reason = "CONNECTION",
            ),
        ),
        recentChecks = detailChecks(
            failures = setOf(45, 46, 47, 48, 49),
            baseMs = 230,
            lastTimestamp = NOW - 2 * minuteMs,
        ),
    )

    val emptyDetailState = MonitorDetailUiState(
        isLoading = false,
        monitor = item(
            id = 8L,
            name = "Server Baru",
            target = "baru.contoh.id:8080",
            status = MonitorDisplayStatus.UNKNOWN,
            lastResponseTimeMs = null,
            uptime24hPercent = null,
            sparkline = emptyList(),
            lastCheckedAt = null,
            type = MonitorType.TCP,
        ).monitor,
        range = MonitorRange.HOURS_24,
        series = detailBuckets(baseMs = 0, nodataIndices = (0..89).toSet()),
        uptimePercent = null,
        stats = null,
        incidents = emptyList(),
        recentChecks = emptyList(),
    )

    val loadingDetailState = MonitorDetailUiState(isLoading = true)
    val notFoundDetailState = MonitorDetailUiState(isLoading = false, notFound = true)

    // --- Data layar Statistik (Fase 8) ---

    /** 96 check per 15 menit dalam 24 jam; [failures] berisi indeks (0 = paling lama). */
    private fun statsChecks(
        baseMs: Int,
        failures: Set<Int> = emptySet(),
        count: Int = 96,
        lastTimestamp: Long = NOW - 15 * minuteMs,
    ): List<CheckResult> {
        val step = 15 * minuteMs
        val variation = baseMs / 45.0
        return List(count) { index ->
            val failed = index in failures
            val wave = ((index * 37) % 13) - 6
            CheckResult(
                timestamp = lastTimestamp - (count - 1 - index) * step,
                isSuccess = !failed,
                statusCode = if (failed) 503 else 200,
                responseTimeMs = if (failed) null else (baseMs + wave * variation).roundToInt().coerceAtLeast(35),
                errorType = if (failed) CheckErrorType.HTTP_STATUS else null,
                attempts = if (failed) 3 else 1,
            )
        }
    }

    private val statsChecksByMonitor: Map<Long, List<CheckResult>> = mapOf(
        websiteItem.monitor.id to statsChecks(baseMs = 214),
        apiItem.monitor.id to statsChecks(baseMs = 148),
        statusPageItem.monitor.id to statsChecks(baseMs = 98),
        emailItem.monitor.id to statsChecks(baseMs = 304, failures = setOf(60)),
        shopItem.monitor.id to statsChecks(baseMs = 2_400),
        databaseItem.monitor.id to statsChecks(baseMs = 232, failures = (86..95).toSet()),
        oldServerItem.monitor.id to emptyList(),
    )

    private val statsIncidents: List<Incident> = listOf(
        Incident(
            id = 101L,
            monitorId = shopItem.monitor.id,
            startedAt = NOW - 5 * hourMs,
            endedAt = NOW - 5 * hourMs + 45 * minuteMs,
            reason = "HTTP_STATUS",
        ),
        Incident(
            id = 102L,
            monitorId = databaseItem.monitor.id,
            startedAt = NOW - 24 * minuteMs,
            endedAt = null,
            reason = "CONNECTION",
        ),
        Incident(
            id = 103L,
            monitorId = websiteItem.monitor.id,
            startedAt = NOW - 12 * hourMs,
            endedAt = NOW - 12 * hourMs + 35 * minuteMs,
            reason = "TIMEOUT",
        ),
    )

    private val statsHeatmapFailures: List<WeekdayHourFailures> = buildList {
        val peakDay = 3
        val peakHour = 14
        for (day in 1..7) {
            for (hour in 0..23 step 3) {
                val severity = (day * 7 + hour * 3) % 5
                if (severity > 0) add(WeekdayHourFailures(day, hour, severity))
            }
        }
        add(WeekdayHourFailures(peakDay, peakHour, 9))
        add(WeekdayHourFailures(5, 11, 7))
        add(WeekdayHourFailures(1, 10, 6))
    }

    private val statsData: StatsData = StatsCalculator.build(
        monitors = contentItems.map { it.monitor },
        checksByMonitor = statsChecksByMonitor,
        incidents = statsIncidents,
        range = MonitorRange.HOURS_24,
        nowMillis = NOW,
        heatmapFailures = statsHeatmapFailures,
    )

    val statsContentState: StatsUiState.Content = StatsUiState.Content(
        range = MonitorRange.HOURS_24,
        data = statsData,
    )
    val statsEmptyState: StatsUiState = StatsUiState.Empty
    val statsLoadingState: StatsUiState = StatsUiState.Loading
    val statsErrorState: StatsUiState = StatsUiState.Error(message = null)
}
