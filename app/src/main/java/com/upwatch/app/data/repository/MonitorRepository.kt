package com.upwatch.app.data.repository

import com.upwatch.app.data.local.dao.AlertEventDao
import com.upwatch.app.data.local.dao.CheckResultDao
import com.upwatch.app.data.local.dao.GroupDao
import com.upwatch.app.data.local.dao.IncidentDao
import com.upwatch.app.data.local.dao.MonitorDao
import com.upwatch.app.data.local.entity.AlertEventEntity
import com.upwatch.app.data.local.entity.GroupEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.data.local.mapper.toDomain
import com.upwatch.app.data.local.mapper.toEntity
import com.upwatch.app.domain.logic.AlertContent
import com.upwatch.app.domain.logic.AlertTextBuilder
import com.upwatch.app.domain.logic.CheckOutcome
import com.upwatch.app.domain.logic.CheckRunner
import com.upwatch.app.domain.logic.Downsampler
import com.upwatch.app.domain.logic.SslEvaluator
import com.upwatch.app.domain.logic.StatusEvaluation
import com.upwatch.app.domain.logic.StatusEvaluator
import com.upwatch.app.domain.logic.UptimeCalculator
import com.upwatch.app.domain.model.AlertEvent
import com.upwatch.app.domain.model.AlertType
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Group
import com.upwatch.app.domain.model.Incident
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorEvent
import com.upwatch.app.domain.model.ResponseStats
import com.upwatch.app.domain.model.SeriesBucket
import com.upwatch.app.domain.model.WeekdayHourFailures
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.ceil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Hasil satu kali checkMonitor: sukses dievaluasi + event buat notifikasi, atau di-skip. */
sealed interface CheckRunResult {
    data class Completed(
        val monitor: Monitor,
        val result: CheckResult,
        val event: MonitorEvent,
        val alerts: List<AlertEvent> = emptyList(),
    ) : CheckRunResult

    data object SkippedOffline : CheckRunResult
    data object SkippedPaused : CheckRunResult
    data object MonitorDeleted : CheckRunResult
}

/**
 * Satu pintu akses data monitor, riwayat check, insiden, grup, dan feed alert (PRD §5 & §6).
 * Semua penulisan hasil check + evaluasi status dijalankan atomik dalam transaksi dan Mutex per monitor.
 */
class MonitorRepository(
    private val monitorDao: MonitorDao,
    private val checkResultDao: CheckResultDao,
    private val incidentDao: IncidentDao,
    private val checkRunner: CheckRunner,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
    private val groupDao: GroupDao? = null,
    private val alertEventDao: AlertEventDao? = null,
    private val alertDispatcher: AlertDispatcher? = null,
) {
    // Satu Mutex per monitorId supaya worker & cek manual ngevaluasi hasil yang sama dua kali.
    private val monitorMutexes = ConcurrentHashMap<Long, Mutex>()

    private fun mutexFor(monitorId: Long): Mutex =
        monitorMutexes.computeIfAbsent(monitorId) { Mutex() }

    // --- CRUD monitor ---

    fun observeMonitors(): Flow<List<Monitor>> =
        monitorDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    fun observeMonitor(id: Long): Flow<Monitor?> =
        monitorDao.observeById(id).map { it?.toDomain() }

    suspend fun getMonitor(id: Long): Monitor? = monitorDao.getById(id)?.toDomain()

    suspend fun addMonitor(monitor: Monitor): Long = monitorDao.insert(monitor.toEntity())

    suspend fun updateMonitor(monitor: Monitor) {
        monitorDao.update(monitor.toEntity())
    }

    suspend fun deleteMonitor(id: Long) {
        monitorDao.deleteById(id)
    }

    suspend fun setMonitorActive(id: Long, isActive: Boolean) {
        monitorDao.setActive(id, isActive)
    }

    // --- Grup (PRD §6, FR-17) ---

    fun observeGroups(): Flow<List<Group>> =
        groupDao?.observeAll()?.map { list -> list.map { it.toDomain() } } ?: flowOf(emptyList())

    suspend fun getAllGroups(): List<Group> = groupDao?.getAll()?.map { it.toDomain() }.orEmpty()

    suspend fun addGroup(name: String, iconKey: String = "folder"): Long {
        val dao = groupDao ?: return 0L
        val order = dao.getAll().maxOfOrNull { it.sortOrder }?.plus(1) ?: 0
        return dao.insert(
            GroupEntity(name = name.trim().take(30), iconKey = iconKey, sortOrder = order, isDefault = false),
        )
    }

    suspend fun updateGroup(group: Group) {
        groupDao?.update(group.toEntity())
    }

    /** Hapus grup; monitor di dalamnya jadi "Tanpa grup" (PRD edge case 13). */
    suspend fun deleteGroup(groupId: Long) {
        val dao = groupDao ?: return
        runInTransaction {
            monitorDao.clearGroup(groupId)
            dao.deleteById(groupId)
        }
    }

    /** Seed 3 grup default saat pertama install (idempotent). */
    suspend fun ensureDefaultGroups() {
        val dao = groupDao ?: return
        if (dao.count() > 0) return
        DEFAULT_GROUPS.forEachIndexed { index, (name, icon) ->
            dao.insert(GroupEntity(name = name, iconKey = icon, sortOrder = index, isDefault = true))
        }
    }

    // --- Feed alert (PRD §6, §9.4) ---

    fun observeAlerts(): Flow<List<AlertEvent>> =
        alertEventDao?.observeAll()?.map { list -> list.map { it.toDomain() } } ?: flowOf(emptyList())

    fun observeUnreadAlertCount(): Flow<Int> = alertEventDao?.observeUnreadCount() ?: flowOf(0)

    suspend fun markAllAlertsRead() {
        alertEventDao?.markAllRead()
    }

    suspend fun markAlertRead(id: Long) {
        alertEventDao?.markRead(id)
    }

    /** Hapus seluruh riwayat notifikasi saja; riwayat cek dan insiden tidak tersentuh. */
    suspend fun clearAlertHistory() {
        alertEventDao?.deleteAll()
    }

    // --- Jalankan check + simpan + evaluasi ---

    suspend fun checkMonitor(monitorId: Long): CheckRunResult = mutexFor(monitorId).withLock {
        val monitor = monitorDao.getById(monitorId)?.toDomain()
            ?: return@withLock CheckRunResult.MonitorDeleted
        if (!monitor.isActive) return@withLock CheckRunResult.SkippedPaused

        return@withLock when (val outcome = checkRunner.run(monitor)) {
            CheckOutcome.SkippedOffline -> CheckRunResult.SkippedOffline
            is CheckOutcome.Completed -> persistCheckOutcome(monitorId, outcome.result)
        }
    }

    private suspend fun persistCheckOutcome(monitorId: Long, result: CheckResult): CheckRunResult {
        var evaluation: StatusEvaluation? = null
        var savedMonitor: Monitor? = null
        val createdAlerts = mutableListOf<AlertEvent>()
        val alertContents = mutableListOf<AlertContent>()
        runInTransaction {
            // Baca ulang di dalam transaksi: monitor bisa kehapus saat check jaringan masih jalan (§14.6).
            val current = monitorDao.getById(monitorId) ?: return@runInTransaction
            val currentDomain = current.toDomain()
            val next = StatusEvaluator.evaluate(currentDomain, result)

            checkResultDao.insert(result.toEntity(monitorId))

            // Insiden cuma dibuka saat transisi ke DOWN dan ditutup saat pulih dari DOWN (PRD §8.4).
            when (next.event) {
                MonitorEvent.WentDown -> incidentDao.insert(
                    IncidentEntity(
                        monitorId = monitorId,
                        startedAt = result.timestamp,
                        endedAt = null,
                        reason = result.errorType?.name ?: CheckErrorType.UNKNOWN.name,
                    ),
                )
                is MonitorEvent.Recovered -> incidentDao.closeOpen(monitorId, result.timestamp)
                else -> Unit
            }

            // Info SSL diperbarui saat handshake sukses (PRD §8.6); bukan penyebab DOWN.
            val sslInfo = result.sslInfo?.takeIf { result.isSuccess && current.checkSsl }
            val finalMonitor = if (sslInfo != null) {
                next.monitor.copy(
                    sslNotAfter = sslInfo.notAfterMs,
                    sslIssuer = sslInfo.issuer,
                    sslCheckedAt = result.timestamp,
                    sslProtocol = sslInfo.protocol,
                )
            } else {
                next.monitor
            }
            monitorDao.update(finalMonitor.toEntity())

            // Setiap event transisi + event SSL selalu jadi satu AlertEvent (PRD §9.4).
            val contents = mutableListOf<AlertContent>()
            AlertTextBuilder.fromMonitorEvent(result, next.event)?.let { contents += it }
            if (sslInfo != null) {
                val daysLeft = SslEvaluator.daysLeft(sslInfo.notAfterMs, result.timestamp)
                AlertTextBuilder.sslAlert(daysLeft, sslInfo.issuer, current.sslWarnDays)?.let { sslAlert ->
                    val dayAgo = result.timestamp - SslEvaluator.DAY_MS
                    val duplicate = alertEventDao?.countByTypeSince(monitorId, sslAlert.type.name, dayAgo) ?: 0
                    if (duplicate == 0) contents += sslAlert
                }
            }
            contents.forEach { content ->
                val entity = AlertEventEntity(
                    monitorId = monitorId,
                    monitorName = finalMonitor.name,
                    type = content.type.name,
                    title = content.title,
                    message = content.message,
                    timestamp = result.timestamp,
                    isRead = false,
                )
                val id = alertEventDao?.insert(entity) ?: 0L
                createdAlerts += entity.copy(id = id).toDomain()
                alertContents += content
            }
            savedMonitor = finalMonitor
            evaluation = next
        }

        val monitor = savedMonitor ?: return CheckRunResult.MonitorDeleted
        // Pengiriman saluran di luar transaksi; kegagalannya tidak membatalkan data tersimpan.
        if (alertDispatcher != null) {
            try {
                alertDispatcher.dispatch(monitor, result, evaluation?.event ?: MonitorEvent.None, alertContents)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Kegagalan saluran tidak boleh mengganggu worker/check manual.
            }
        }
        return CheckRunResult.Completed(
            monitor = monitor,
            result = result,
            event = evaluation?.event ?: MonitorEvent.None,
            alerts = createdAlerts,
        )
    }

    // --- Retensi (FR-13) ---

    /** Hapus riwayat check, insiden selesai, dan alert lama sebelum [cutoffMillis]. */
    suspend fun cleanupOldData(cutoffMillis: Long): Int =
        checkResultDao.deleteOlderThan(cutoffMillis) +
            incidentDao.deleteCompletedOlderThan(cutoffMillis) +
            (alertEventDao?.deleteOlderThan(cutoffMillis) ?: 0)

    /** Hapus semua riwayat check, insiden, dan alert lalu reset status monitor; monitor tetap ada. */
    suspend fun clearAllHistory() {
        runInTransaction {
            checkResultDao.deleteAllChecks()
            incidentDao.deleteAllIncidents()
            alertEventDao?.deleteAll()
            monitorDao.resetRuntimeState()
        }
    }

    // --- Query agregasi PRD §6 ---

    suspend fun uptimePercent(monitorId: Long, sinceMillis: Long): Double? =
        UptimeCalculator.uptimePercent(
            checkResultDao.getSince(monitorId, sinceMillis).map { it.toDomain() },
        )

    suspend fun responseStats(monitorId: Long, sinceMillis: Long): ResponseStats? {
        val values = checkResultDao.getSince(monitorId, sinceMillis)
            .asSequence()
            .filter { it.isSuccess }
            .mapNotNull { it.responseTimeMs }
            .sorted()
            .toList()
        if (values.isEmpty()) return null

        // p95 nearest-rank: ambil nilai ke-ceil(0.95 * n) pada data terurut.
        val rank = ceil(values.size * 0.95).toInt().coerceAtLeast(1)
        val p95 = values[(rank - 1).coerceIn(0, values.lastIndex)]
        return ResponseStats(
            averageMs = values.sumOf { it.toLong() }.toDouble() / values.size,
            minMs = values.first(),
            maxMs = values.last(),
            p95Ms = p95,
        )
    }

    suspend fun series(
        monitorId: Long,
        sinceMillis: Long,
        bucketCount: Int = DEFAULT_BUCKET_COUNT,
        untilMillis: Long = System.currentTimeMillis(),
    ): List<SeriesBucket> {
        val monitor = monitorDao.getById(monitorId)?.toDomain() ?: return emptyList()
        val checks = checkResultDao.getSince(monitorId, sinceMillis).map { it.toDomain() }
        return Downsampler.downsample(
            results = checks,
            fromMillis = sinceMillis,
            toMillis = untilMillis,
            bucketCount = bucketCount,
            slowThresholdMs = monitor.slowThresholdMs,
        )
    }

    suspend fun recentChecks(monitorId: Long, limit: Int = DEFAULT_RECENT_LIMIT): List<CheckResult> =
        checkResultDao.recent(monitorId, limit).map { it.toDomain() }

    suspend fun incidents(monitorId: Long): List<Incident> =
        incidentDao.getForMonitor(monitorId).map { it.toDomain() }

    suspend fun allIncidents(sinceMillis: Long): List<Incident> =
        incidentDao.getSince(sinceMillis).map { it.toDomain() }

    /**
     * Semua check sejak [sinceMillis] dikelompokkan per monitor.
     * Grouping dilakukan dari entity karena model domain [CheckResult] tidak menyimpan monitorId.
     */
    suspend fun checksSince(sinceMillis: Long): Map<Long, List<CheckResult>> =
        checkResultDao.getAllSince(sinceMillis)
            .groupBy({ it.monitorId }, { it.toDomain() })

    suspend fun failuresByWeekdayHour(
        sinceMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<WeekdayHourFailures> {
        // Indeks 1..7 mengikuti DayOfWeek.value (Senin=1, Minggu=7).
        val counts = Array(8) { IntArray(24) }
        checkResultDao.getAllSince(sinceMillis)
            .asSequence()
            .filter { !it.isSuccess }
            .forEach { check ->
                val localTime = Instant.ofEpochMilli(check.timestamp).atZone(zoneId)
                counts[localTime.dayOfWeek.value][localTime.hour]++
            }
        return buildList(7 * 24) {
            for (day in 1..7) {
                for (hour in 0..23) {
                    add(WeekdayHourFailures(dayOfWeek = day, hour = hour, failureCount = counts[day][hour]))
                }
            }
        }
    }

    companion object {
        const val DEFAULT_BUCKET_COUNT = 90
        const val DEFAULT_RECENT_LIMIT = 50
        val DEFAULT_GROUPS = listOf(
            "Website" to "language",
            "Jaringan & Router" to "lan",
            "PC & Laptop Rumah" to "computer",
        )
    }
}
