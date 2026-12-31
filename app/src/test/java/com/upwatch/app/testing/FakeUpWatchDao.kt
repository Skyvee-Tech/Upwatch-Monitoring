package com.upwatch.app.testing

import com.upwatch.app.core.network.ConnectivityObserver
import com.upwatch.app.data.local.dao.CheckResultDao
import com.upwatch.app.data.local.dao.IncidentDao
import com.upwatch.app.data.local.dao.MonitorDao
import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.data.local.entity.MonitorEntity
import com.upwatch.app.data.prefs.DemoIdStore
import com.upwatch.app.data.remote.CheckerFactory
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.Checker
import com.upwatch.app.domain.logic.CheckRunner
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * Implementasi in-memory dari ketiga DAO Room buat unit test JVM.
 * Perilakunya meniru query yang dipakai repository (urut, limit, CASCADE saat delete).
 */
class FakeUpWatchDao : MonitorDao, CheckResultDao, IncidentDao {

    private val monitorRows = LinkedHashMap<Long, MonitorEntity>()
    private val checkRows = mutableListOf<CheckResultEntity>()
    private val incidentRows = mutableListOf<IncidentEntity>()
    private val monitorFlow = MutableStateFlow<List<MonitorEntity>>(emptyList())
    private var nextMonitorId = 1L
    private var nextCheckId = 1L
    private var nextIncidentId = 1L

    /** Kalau diisi, observeAll/observeById langsung melempar error (buat tes state Error). */
    var observeFailure: Throwable? = null

    private fun publish() {
        monitorFlow.value = sortedMonitors()
    }

    private fun sortedMonitors(): List<MonitorEntity> = monitorRows.values.sortedWith(
        compareBy<MonitorEntity> { it.sortOrder }.thenBy { it.createdAt }.thenBy { it.id },
    )

    // --- MonitorDao ---

    override fun observeAll(): Flow<List<MonitorEntity>> = flow {
        observeFailure?.let { throw it }
        emitAll(monitorFlow)
    }

    override fun observeById(id: Long): Flow<MonitorEntity?> = flow {
        observeFailure?.let { throw it }
        emitAll(monitorFlow.map { list -> list.firstOrNull { it.id == id } })
    }

    override suspend fun getAll(): List<MonitorEntity> = sortedMonitors()

    override suspend fun getById(id: Long): MonitorEntity? = monitorRows[id]

    override suspend fun insert(entity: MonitorEntity): Long {
        val id = if (entity.id == 0L) {
            nextMonitorId++
        } else {
            entity.id.also { if (it >= nextMonitorId) nextMonitorId = it + 1 }
        }
        monitorRows[id] = entity.copy(id = id)
        publish()
        return id
    }

    override suspend fun update(entity: MonitorEntity) {
        if (monitorRows.containsKey(entity.id)) {
            monitorRows[entity.id] = entity
            publish()
        }
    }

    override suspend fun deleteById(id: Long) {
        monitorRows.remove(id)
        // Tiru ON DELETE CASCADE di Room.
        checkRows.removeAll { it.monitorId == id }
        incidentRows.removeAll { it.monitorId == id }
        publish()
    }

    override suspend fun setActive(id: Long, isActive: Boolean) {
        val current = monitorRows[id] ?: return
        monitorRows[id] = current.copy(isActive = isActive)
        publish()
    }

    override suspend fun clearGroup(groupId: Long) {
        for ((id, current) in monitorRows) {
            if (current.groupId == groupId) monitorRows[id] = current.copy(groupId = null)
        }
        publish()
    }

    override suspend fun clearAllGroups() {
        for ((id, current) in monitorRows) {
            if (current.groupId != null) monitorRows[id] = current.copy(groupId = null)
        }
        publish()
    }

    override suspend fun resetRuntimeState() {
        for ((id, current) in monitorRows) {
            monitorRows[id] = current.copy(
                currentStatus = "UNKNOWN",
                consecutiveFailures = 0,
                lastCheckedAt = null,
                lastStatusChangeAt = null,
                lastResponseTimeMs = null,
            )
        }
        publish()
    }

    // --- CheckResultDao ---

    override suspend fun insert(entity: CheckResultEntity): Long {
        val id = nextCheckId++
        checkRows += entity.copy(id = id)
        return id
    }

    override suspend fun insertAllChecks(entities: List<CheckResultEntity>) {
        entities.forEach { insert(it) }
    }

    override suspend fun recent(monitorId: Long, limit: Int): List<CheckResultEntity> = checkRows
        .filter { it.monitorId == monitorId }
        .sortedWith(compareByDescending<CheckResultEntity> { it.timestamp }.thenByDescending { it.id })
        .take(limit)

    override suspend fun getSince(monitorId: Long, sinceMillis: Long): List<CheckResultEntity> = checkRows
        .filter { it.monitorId == monitorId && it.timestamp >= sinceMillis }
        .sortedWith(compareBy<CheckResultEntity> { it.timestamp }.thenBy { it.id })

    override suspend fun getAllSince(sinceMillis: Long): List<CheckResultEntity> = checkRows
        .filter { it.timestamp >= sinceMillis }
        .sortedWith(compareBy<CheckResultEntity> { it.timestamp }.thenBy { it.id })

    override suspend fun countBetween(fromMillis: Long, toMillis: Long): Int =
        checkRows.count { it.timestamp in fromMillis..toMillis }

    override suspend fun deleteOlderThan(cutoffMillis: Long): Int {
        val before = checkRows.size
        checkRows.removeAll { it.timestamp < cutoffMillis }
        return before - checkRows.size
    }

    override suspend fun deleteAllChecks(): Int {
        val before = checkRows.size
        checkRows.clear()
        return before
    }

    // --- IncidentDao ---

    override suspend fun insert(entity: IncidentEntity): Long {
        val id = nextIncidentId++
        incidentRows += entity.copy(id = id)
        return id
    }

    override suspend fun insertAllIncidents(entities: List<IncidentEntity>) {
        entities.forEach { insert(it) }
    }

    override suspend fun closeOpen(monitorId: Long, endedAt: Long): Int {
        var closed = 0
        for (index in incidentRows.indices) {
            val row = incidentRows[index]
            if (row.monitorId == monitorId && row.endedAt == null) {
                incidentRows[index] = row.copy(endedAt = endedAt)
                closed++
            }
        }
        return closed
    }

    override suspend fun getForMonitor(monitorId: Long): List<IncidentEntity> = incidentRows
        .filter { it.monitorId == monitorId }
        .sortedWith(compareByDescending<IncidentEntity> { it.startedAt }.thenByDescending { it.id })

    override suspend fun getSince(sinceMillis: Long): List<IncidentEntity> = incidentRows
        .filter { it.startedAt >= sinceMillis }
        .sortedWith(compareByDescending<IncidentEntity> { it.startedAt }.thenByDescending { it.id })

    override suspend fun deleteCompletedOlderThan(cutoffMillis: Long): Int {
        val before = incidentRows.size
        incidentRows.removeAll { it.endedAt != null && it.endedAt < cutoffMillis }
        return before - incidentRows.size
    }

    override suspend fun deleteAllIncidents(): Int {
        val before = incidentRows.size
        incidentRows.clear()
        return before
    }

    // --- Helper khusus test ---

    fun monitorCount(): Int = monitorRows.size

    fun checkCount(monitorId: Long? = null): Int =
        if (monitorId == null) checkRows.size else checkRows.count { it.monitorId == monitorId }

    fun checksFor(monitorId: Long): List<CheckResultEntity> = checkRows
        .filter { it.monitorId == monitorId }
        .sortedWith(compareBy<CheckResultEntity> { it.timestamp }.thenBy { it.id })

    fun incidentsFor(monitorId: Long): List<IncidentEntity> = incidentRows
        .filter { it.monitorId == monitorId }
        .sortedWith(compareByDescending<IncidentEntity> { it.startedAt }.thenByDescending { it.id })
}

/** Penyimpan ID monitor demo palsu di memori. */
class FakeDemoIdStore : DemoIdStore {
    var ids: Set<Long> = emptySet()
    private val demoActive = MutableStateFlow(false)
    override val securityDemoActive: StateFlow<Boolean> = demoActive

    override suspend fun getIds(): Set<Long> = ids

    override suspend fun saveIds(ids: Set<Long>) {
        this.ids = ids
    }

    override suspend fun saveSecurityDemoActive(active: Boolean) {
        demoActive.value = active
    }
}

/** Checker palsu yang perilakunya ditentukan lambda di test. */
class LambdaChecker(private val block: suspend (Monitor) -> CheckResult) : Checker {
    var calls: Int = 0
        private set

    override suspend fun check(monitor: Monitor): CheckResult {
        calls++
        return block(monitor)
    }
}

/**
 * Bikin MonitorRepository asli dengan DAO palsu dan CheckRunner asli.
 * Jeda retry dibuat nol supaya test cepat; connectivity bisa diatur online/offline.
 */
fun createRepository(
    dao: FakeUpWatchDao,
    checker: Checker,
    online: Boolean = true,
): MonitorRepository {
    val runner = CheckRunner(
        connectivityObserver = object : ConnectivityObserver {
            override suspend fun isOnline(): Boolean = online
        },
        checkerFactory = CheckerFactory(httpChecker = checker, tcpChecker = checker),
        delayFn = { _ -> },
    )
    return MonitorRepository(
        monitorDao = dao,
        checkResultDao = dao,
        incidentDao = dao,
        checkRunner = runner,
    )
}
