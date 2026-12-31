package com.upwatch.app.data.repository

import com.upwatch.app.data.local.dao.AlertEventDao
import com.upwatch.app.data.local.dao.CheckResultDao
import com.upwatch.app.data.local.dao.GroupDao
import com.upwatch.app.data.local.dao.IncidentDao
import com.upwatch.app.data.local.dao.MonitorDao
import com.upwatch.app.data.local.entity.AlertEventEntity
import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.GroupEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.data.local.entity.MonitorEntity
import com.upwatch.app.data.prefs.DemoIdStore
import com.upwatch.app.data.prefs.SecretStore
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.domain.model.AlertType
import com.upwatch.app.domain.model.SecurityConfig
import com.upwatch.app.domain.model.SecurityProvider
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.DeviceKind
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Random
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pengisi data demo khusus debug (FR-14): 6 monitor contoh yang sama dengan desain Stitch
 * (3 grup, riwayat 7 hari, insiden, 5 alert). Deterministik dari `nowMillis`.
 */
class DemoDataSeeder(
    private val monitorDao: MonitorDao,
    private val checkResultDao: CheckResultDao,
    private val incidentDao: IncidentDao,
    private val demoIdStore: DemoIdStore,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
    private val groupDao: GroupDao? = null,
    private val alertEventDao: AlertEventDao? = null,
    private val settingsStore: SettingsStore? = null,
    private val secretStore: SecretStore? = null,
) : DemoDataController {

    override val securityDemoActive = demoIdStore.securityDemoActive

    private data class DemoSpec(
        val name: String,
        val type: MonitorType,
        val target: String,
        val deviceKind: DeviceKind,
        val groupName: String,
        val slowThresholdMs: Int,
        val timeoutMs: Int = 10_000,
        val isActive: Boolean = true,
        val baseLatencyMs: Int,
        val jitterMs: Int,
        val diurnalSpreadMs: Int = 0,
        val checkCount: Int = HISTORY_POINTS,
        val pauseDaysAgo: Long = 0,
        val failureRanges: List<IntRange> = emptyList(),
        val slowTailCount: Int = 0,
        val slowTailMs: Int = 2_400,
    )

    private data class GeneratedMonitor(
        val monitor: MonitorEntity,
        val checks: List<CheckResultEntity>,
        val incidents: List<IncidentEntity>,
    )

    override suspend fun seedDemoData(nowMillis: Long): List<Long> {
        var insertedIds: List<Long> = emptyList()
        runInTransaction {
            deleteDemoDataInternal()
            insertedIds = insertDemoData(nowMillis)
        }
        demoIdStore.saveIds(insertedIds.toSet())
        // Data demo keamanan mulai dari konfigurasi bersih (zona/aturan contoh diisi SecurityLogic).
        runCatching { settingsStore?.setSecurityConfig(SecurityConfig()) }
        demoIdStore.saveSecurityDemoActive(true)
        return insertedIds
    }

    override suspend fun deleteDemoData(): Int {
        val recordedIds = demoIdStore.getIds()
        var deleted = 0
        runInTransaction {
            for (id in recordedIds) {
                if (monitorDao.getById(id) != null) {
                    monitorDao.deleteById(id)
                    deleted++
                }
            }
            if (recordedIds.isNotEmpty()) alertEventDao?.deleteByMonitorIds(recordedIds.toList())
        }
        demoIdStore.saveIds(emptySet())
        // Hapus data demo juga mengembalikan konfigurasi & token keamanan ke kondisi awal.
        runCatching { settingsStore?.setSecurityConfig(SecurityConfig()) }
        for (provider in SecurityProvider.entries) {
            runCatching { secretStore?.put(provider.secretKey, null) }
        }
        demoIdStore.saveSecurityDemoActive(false)
        return deleted
    }

    private suspend fun deleteDemoDataInternal() {
        val recorded = demoIdStore.getIds()
        for (id in recorded) monitorDao.deleteById(id)
        if (recorded.isNotEmpty()) alertEventDao?.deleteByMonitorIds(recorded.toList())
    }

    private suspend fun insertDemoData(nowMillis: Long): List<Long> {
        val groupIds = ensureGroups()
        val random = Random(SEED)
        val ids = mutableListOf<Long>()
        val nameToId = mutableMapOf<String, Long>()
        for ((index, spec) in DEMO_SPECS.withIndex()) {
            val generated = generateMonitor(spec, nowMillis, index, random, groupIds[spec.groupName])
            val monitorId = monitorDao.insert(generated.monitor)
            ids += monitorId
            nameToId[spec.name] = monitorId
            checkResultDao.insertAllChecks(generated.checks.map { it.copy(monitorId = monitorId) })
            if (generated.incidents.isNotEmpty()) {
                incidentDao.insertAllIncidents(generated.incidents.map { it.copy(monitorId = monitorId) })
            }
        }
        seedAlerts(nowMillis, nameToId)
        return ids
    }

    private suspend fun ensureGroups(): Map<String, Long> {
        val dao = groupDao ?: return emptyMap()
        val existing = dao.getAll()
        val result = mutableMapOf<String, Long>()
        for ((index, pair) in MonitorRepository.DEFAULT_GROUPS.withIndex()) {
            val found = existing.firstOrNull { it.name == pair.first && it.isDefault }
                ?: existing.firstOrNull { it.name == pair.first }
            result[pair.first] = found?.id ?: dao.insert(
                GroupEntity(name = pair.first, iconKey = pair.second, sortOrder = index, isDefault = true),
            )
        }
        return result
    }

    private fun generateMonitor(
        spec: DemoSpec,
        nowMillis: Long,
        sortOrder: Int,
        random: Random,
        groupId: Long?,
    ): GeneratedMonitor {
        val intervalMs = INTERVAL_MINUTES * 60_000L
        val lastCheckAt = if (spec.isActive) {
            nowMillis - 2 * 60_000L
        } else {
            nowMillis - spec.pauseDaysAgo * DAY_MS
        }
        val total = spec.checkCount
        val firstAt = lastCheckAt - (total - 1) * intervalMs
        val timestamps = LongArray(total) { index -> firstAt + index * intervalMs }
        val failures = BooleanArray(total) { index -> spec.failureRanges.any { index in it } }

        val checks = ArrayList<CheckResultEntity>(total)
        for (index in 0 until total) {
            val isFailure = failures[index]
            val tailFromEnd = total - 1 - index
            val isSlow = !isFailure && tailFromEnd < spec.slowTailCount
            checks += if (isFailure) {
                val errorType = if (spec.type == MonitorType.TCP) CheckErrorType.CONNECTION else CheckErrorType.TIMEOUT
                CheckResultEntity(
                    monitorId = 0L,
                    timestamp = timestamps[index],
                    isSuccess = false,
                    statusCode = null,
                    responseTimeMs = null,
                    errorType = errorType.name,
                    errorMessage = if (errorType == CheckErrorType.CONNECTION) "Koneksi ditolak" else "Koneksi timeout",
                    attempts = 3,
                )
            } else {
                val responseMs = if (isSlow) {
                    spec.slowTailMs
                } else {
                    val phase = 2 * PI * ((index % 96) / 96.0)
                    val value = spec.baseLatencyMs +
                        (if (spec.diurnalSpreadMs > 0) sin(phase) * spec.diurnalSpreadMs else 0.0) +
                        random.nextInt(spec.jitterMs + 1)
                    value.roundToInt().coerceAtLeast(1)
                }
                CheckResultEntity(
                    monitorId = 0L,
                    timestamp = timestamps[index],
                    isSuccess = true,
                    statusCode = if (spec.type == MonitorType.HTTP) 200 else null,
                    responseTimeMs = responseMs,
                    errorType = null,
                    errorMessage = null,
                    attempts = 1,
                )
            }
        }

        // Insiden = satu run kegagalan beruntun.
        val incidents = mutableListOf<IncidentEntity>()
        var runStart = -1
        for (index in 0 until total) {
            if (failures[index]) {
                if (runStart < 0) runStart = index
            } else if (runStart >= 0) {
                incidents += IncidentEntity(
                    monitorId = 0L,
                    startedAt = timestamps[runStart],
                    endedAt = timestamps[index],
                    reason = CheckErrorType.TIMEOUT.name,
                )
                runStart = -1
            }
        }
        if (runStart >= 0) {
            incidents += IncidentEntity(
                monitorId = 0L,
                startedAt = timestamps[runStart],
                endedAt = null,
                reason = CheckErrorType.TIMEOUT.name,
            )
        }

        var trailingFailures = 0
        for (index in total - 1 downTo 0) {
            if (!failures[index]) break
            trailingFailures++
        }
        var trailingSlow = 0
        if (trailingFailures == 0) {
            for (index in total - 1 downTo 0) {
                val check = checks[index]
                if (!check.isSuccess || (check.responseTimeMs ?: 0) <= spec.slowThresholdMs) break
                trailingSlow++
            }
        }

        val currentStatus = when {
            trailingFailures > 0 -> MonitorStatus.DOWN
            trailingSlow > 0 -> MonitorStatus.DEGRADED
            else -> MonitorStatus.UP
        }
        val lastStatusChangeAt = when {
            currentStatus == MonitorStatus.DOWN -> timestamps[total - trailingFailures]
            currentStatus == MonitorStatus.DEGRADED -> timestamps[total - trailingSlow]
            else -> incidents.mapNotNull { it.endedAt }.maxOrNull() ?: timestamps.first()
        }
        val lastCheck = checks.last()
        val https = spec.target.startsWith("https://")
        val sslNotAfter = if (https) nowMillis + spec.sslDaysLeft * DAY_MS else null
        val monitor = MonitorEntity(
            name = spec.name,
            type = spec.type.name,
            target = spec.target,
            httpMethod = HttpMethod.GET.name,
            intervalMinutes = INTERVAL_MINUTES,
            timeoutMs = spec.timeoutMs,
            expectedStatusMin = 200,
            expectedStatusMax = 399,
            keyword = null,
            slowThresholdMs = spec.slowThresholdMs,
            failureThreshold = 1,
            ignoreSslErrors = false,
            isActive = spec.isActive,
            currentStatus = if (spec.isActive) currentStatus.name else MonitorStatus.UP.name,
            consecutiveFailures = if (currentStatus == MonitorStatus.DOWN) trailingFailures else 0,
            lastCheckedAt = if (spec.isActive) lastCheckAt else null,
            lastStatusChangeAt = lastStatusChangeAt,
            lastResponseTimeMs = if (spec.isActive) lastCheck.responseTimeMs else null,
            sortOrder = sortOrder,
            createdAt = timestamps.first() - DAY_MS,
            deviceKind = spec.deviceKind.name,
            groupId = groupId,
            checkSsl = https,
            sslWarnDays = 14,
            sslNotAfter = sslNotAfter,
            sslIssuer = if (https) spec.sslIssuer else null,
            sslCheckedAt = if (https && spec.isActive) lastCheckAt else null,
            sslProtocol = if (https) "TLSv1.3" else null,
        )
        return GeneratedMonitor(monitor = monitor, checks = checks, incidents = incidents)
    }

    private suspend fun seedAlerts(nowMillis: Long, monitorIds: Map<String, Long>) {
        val dao = alertEventDao ?: return
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        fun at(date: LocalDate, hour: Int, minute: Int): Long =
            date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

        // Jam tetap seperti desain; kalau jatuh di masa depan, geser mundur bertahap.
        fun todayClamped(hour: Int, minute: Int, order: Int): Long {
            val target = at(today, hour, minute)
            return if (target > nowMillis - 60_000L) nowMillis - (order + 1) * 10 * 60_000L else target
        }

        val alerts = listOf(
            AlertEventEntity(
                monitorId = monitorIds["blog.example.org"],
                monitorName = "blog.example.org",
                type = AlertType.DOWN.name,
                title = "Down",
                message = "Timeout · Tidak merespons",
                timestamp = todayClamped(14, 32, 0),
                isRead = false,
            ),
            AlertEventEntity(
                monitorId = monitorIds["shop.example.com"],
                monitorName = "shop.example.com",
                type = AlertType.SLOW.name,
                title = "Lambat",
                message = "Respons 2,4 s",
                timestamp = todayClamped(13, 15, 1),
                isRead = false,
            ),
            AlertEventEntity(
                monitorId = monitorIds["api.example.com"],
                monitorName = "api.example.com",
                type = AlertType.SSL_EXPIRING.name,
                title = "SSL akan kedaluwarsa",
                message = "Sisa 6 hari · Let's Encrypt (R3)",
                timestamp = todayClamped(10, 5, 2),
                isRead = false,
            ),
            AlertEventEntity(
                monitorId = monitorIds["api.example.com"],
                monitorName = "api.example.com",
                type = AlertType.RECOVERED.name,
                title = "Pulih",
                message = "Kembali normal setelah 4 mnt",
                timestamp = at(today.minusDays(1), 21, 40),
                isRead = true,
            ),
            AlertEventEntity(
                monitorId = monitorIds["db-server:5432"],
                monitorName = "db-server:5432",
                type = AlertType.RECOVERED.name,
                title = "Pulih",
                message = "Kembali normal setelah 2 mnt",
                timestamp = at(today.minusDays(3), 16, 20),
                isRead = true,
            ),
        )
        dao.insertAll(alerts)
    }

    companion object {
        private const val SEED = 20261229L
        private const val INTERVAL_MINUTES = 15
        private const val DAY_MS = 24L * 60L * 60L * 1_000L
        private const val HISTORY_POINTS = 7 * 96 // 7 hari x 96 check/15 menit

        private val DemoSpec.sslDaysLeft: Int
            get() = when (name) {
                "api.example.com" -> 68
                "shop.example.com" -> 210
                "blog.example.org" -> 145
                else -> 90
            }

        private val DemoSpec.sslIssuer: String
            get() = when (name) {
                "api.example.com" -> "Let's Encrypt (R3)"
                "shop.example.com" -> "Let's Encrypt (R3)"
                else -> "Google Trust Services"
            }

        private val DEMO_SPECS = listOf(
            DemoSpec(
                name = "blog.example.org",
                type = MonitorType.HTTP,
                target = "https://blog.example.org",
                deviceKind = DeviceKind.WEBSITE_API,
                groupName = "Website",
                slowThresholdMs = 2_000,
                baseLatencyMs = 132,
                jitterMs = 28,
                diurnalSpreadMs = 18,
                // 35 check gagal (satu insiden lama) + check terakhir gagal (insiden terbuka).
                failureRanges = listOf(300..334, HISTORY_POINTS - 1..HISTORY_POINTS - 1),
            ),
            DemoSpec(
                name = "shop.example.com",
                type = MonitorType.HTTP,
                target = "https://shop.example.com",
                deviceKind = DeviceKind.WEBSITE_API,
                groupName = "Website",
                slowThresholdMs = 2_000,
                baseLatencyMs = 318,
                jitterMs = 60,
                failureRanges = listOf(430..441),
                slowTailCount = 4,
            ),
            DemoSpec(
                name = "api.example.com",
                type = MonitorType.HTTP,
                target = "https://api.example.com/health",
                deviceKind = DeviceKind.WEBSITE_API,
                groupName = "Website",
                slowThresholdMs = 500,
                baseLatencyMs = 140,
                jitterMs = 22,
                failureRanges = listOf(310..310),
                slowTailCount = 0,
            ),
            DemoSpec(
                name = "db-server:5432",
                type = MonitorType.TCP,
                target = "192.168.1.10:5432",
                deviceKind = DeviceKind.ROUTER_NETWORK,
                groupName = "Jaringan & Router",
                slowThresholdMs = 50,
                baseLatencyMs = 33,
                jitterMs = 10,
            ),
            DemoSpec(
                name = "PC Kerja — Rumah",
                type = MonitorType.TCP,
                target = "192.168.1.42:3389",
                deviceKind = DeviceKind.HOME_DEVICE,
                groupName = "PC & Laptop Rumah",
                slowThresholdMs = 100,
                baseLatencyMs = 4,
                jitterMs = 4,
                failureRanges = listOf(480..480),
            ),
            DemoSpec(
                name = "backup.example.com",
                type = MonitorType.HTTP,
                target = "https://backup.example.com",
                deviceKind = DeviceKind.ROUTER_NETWORK,
                groupName = "Jaringan & Router",
                slowThresholdMs = 2_000,
                isActive = false,
                pauseDaysAgo = 3,
                baseLatencyMs = 84,
                jitterMs = 18,
                checkCount = 4 * 96,
                failureRanges = listOf(150..152),
            ),
        )
    }
}
