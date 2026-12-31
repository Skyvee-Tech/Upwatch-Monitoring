package com.upwatch.app.ui.monitor

import androidx.lifecycle.SavedStateHandle
import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.testing.FakeUpWatchDao
import com.upwatch.app.testing.LambdaChecker
import com.upwatch.app.testing.createRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes MonitorDetailViewModel: muat data, ganti rentang, cek sekarang, jeda, hapus, SavedStateHandle. */
@OptIn(ExperimentalCoroutinesApi::class)
class MonitorDetailViewModelTest {

    private val now = System.currentTimeMillis()
    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour

    private fun handle(monitorId: Long = 1L) = SavedStateHandle(mapOf("monitorId" to monitorId))

    private fun runVmTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private suspend fun seedMonitor(
        repo: MonitorRepository,
        isActive: Boolean = true,
        status: MonitorStatus = MonitorStatus.UP,
        lastCheckedAt: Long? = now - minute,
    ): Long = repo.addMonitor(
        Monitor(
            name = "Website Utama",
            type = com.upwatch.app.domain.model.MonitorType.HTTP,
            target = "https://upwatch.id",
            isActive = isActive,
            currentStatus = status,
            slowThresholdMs = 2_000,
            lastCheckedAt = lastCheckedAt,
            lastResponseTimeMs = 120,
            createdAt = now - 30 * day,
        ),
    )

    private suspend fun FakeUpWatchDao.insertCheck(
        monitorId: Long,
        timestamp: Long,
        isSuccess: Boolean,
        responseTimeMs: Int?,
        errorType: CheckErrorType? = null,
    ) {
        insert(
            CheckResultEntity(
                monitorId = monitorId,
                timestamp = timestamp,
                isSuccess = isSuccess,
                statusCode = if (isSuccess) 200 else 503,
                responseTimeMs = responseTimeMs,
                errorType = errorType?.name,
                attempts = if (isSuccess) 1 else 3,
            ),
        )
    }

    private suspend fun FakeUpWatchDao.insertIncident(
        monitorId: Long,
        startedAt: Long,
        endedAt: Long?,
        reason: String = "TIMEOUT",
    ) {
        insert(IncidentEntity(monitorId = monitorId, startedAt = startedAt, endedAt = endedAt, reason = reason))
    }

    @Test
    fun `range options cover one hour to thirty days`() {
        assertEquals(90, MonitorRange.HOURS_24.bucketCount)
        assertEquals(hour, MonitorRange.HOURS_1.durationMillis)
        assertEquals(day, MonitorRange.HOURS_24.durationMillis)
        assertEquals(7 * day, MonitorRange.DAYS_7.durationMillis)
        assertEquals(30 * day, MonitorRange.DAYS_30.durationMillis)
    }

    @Test
    fun `loads monitor with 24h aggregates and full recent history`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { CheckResult(now, true, 200, 100) })
        val id = seedMonitor(repo)
        dao.insertCheck(id, now - 30 * minute, true, 120)
        dao.insertCheck(id, now - 3 * day, false, null, CheckErrorType.TIMEOUT)
        dao.insertIncident(id, now - 3 * day, now - 3 * day + hour)
        val viewModel = MonitorDetailViewModel(handle(id), repo)

        assertTrue(viewModel.uiState.value.isLoading)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.monitor)
        assertEquals(MonitorRange.HOURS_24, state.range)
        assertEquals(100.0, state.uptimePercent!!, 0.0001)
        assertEquals(120.0, state.stats!!.averageMs, 0.0001)
        assertEquals(1, state.incidents.size)
        assertEquals(2, state.recentChecks.size)
        assertEquals(90, state.series.size)
        assertFalse(state.notFound)
    }

    @Test
    fun `switching range reloads window and survives restore`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { CheckResult(now, true, 200, 100) })
        val id = seedMonitor(repo)
        dao.insertCheck(id, now - 30 * minute, true, 120)
        dao.insertCheck(id, now - 4 * day, true, 220)
        dao.insertCheck(id, now - 3 * day, false, null, CheckErrorType.CONNECTION)
        val savedState = handle(id)
        val viewModel = MonitorDetailViewModel(savedState, repo)
        advanceUntilIdle()

        assertEquals(100.0, viewModel.uiState.value.uptimePercent!!, 0.0001)

        viewModel.setRange(MonitorRange.DAYS_7)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        val stats = state.stats!!
        assertEquals(MonitorRange.DAYS_7, state.range)
        assertEquals(2.0 / 3.0 * 100.0, state.uptimePercent!!, 0.0001)
        assertEquals(170.0, stats.averageMs, 0.0001)
        assertEquals(120, stats.minMs)
        assertEquals(220, stats.maxMs)
        assertEquals(220, stats.p95Ms)
        assertEquals("DAYS_7", savedState.get<String>("range"))

        val restored = MonitorDetailViewModel(savedState, repo)
        advanceUntilIdle()
        assertEquals(MonitorRange.DAYS_7, restored.uiState.value.range)
        assertEquals(2.0 / 3.0 * 100.0, restored.uiState.value.uptimePercent!!, 0.0001)
    }

    @Test
    fun `check now runs one check refreshes data and ignores double tap`() = runVmTest {
        val dao = FakeUpWatchDao()
        val checker = LambdaChecker {
            CheckResult(
                timestamp = System.currentTimeMillis(),
                isSuccess = true,
                statusCode = 204,
                responseTimeMs = 80,
            )
        }
        val repo = createRepository(dao, checker)
        val id = seedMonitor(repo, lastCheckedAt = null)
        val viewModel = MonitorDetailViewModel(handle(id), repo)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.monitor!!.lastCheckedAt)

        viewModel.checkNow()
        assertTrue(viewModel.uiState.value.isChecking)
        viewModel.checkNow()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isChecking)
        assertEquals(1, checker.calls)
        assertEquals(1, state.checkCompletedCount)
        assertEquals(1, dao.checkCount(id))
        assertEquals("UP", dao.getById(id)!!.currentStatus)
        assertEquals(80, state.monitor!!.lastResponseTimeMs)
        assertEquals(1, state.recentChecks.size)
    }

    @Test
    fun `check now offline is skipped and signaled`() = runVmTest {
        val dao = FakeUpWatchDao()
        val checker = LambdaChecker { CheckResult(now, true, 200, 100) }
        val repo = createRepository(dao, checker, online = false)
        val id = seedMonitor(repo, lastCheckedAt = null)
        val viewModel = MonitorDetailViewModel(handle(id), repo)
        advanceUntilIdle()

        viewModel.checkNow()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isChecking)
        assertEquals(1, state.offlineSkippedCount)
        assertEquals(0, state.checkCompletedCount)
        assertEquals(0, checker.calls)
        assertEquals(0, dao.checkCount(id))
    }

    @Test
    fun `check now on paused monitor is ignored`() = runVmTest {
        val dao = FakeUpWatchDao()
        val checker = LambdaChecker { CheckResult(now, true, 200, 100) }
        val repo = createRepository(dao, checker)
        val id = seedMonitor(repo, isActive = false, status = MonitorStatus.UNKNOWN, lastCheckedAt = null)
        val viewModel = MonitorDetailViewModel(handle(id), repo)
        advanceUntilIdle()

        viewModel.checkNow()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isChecking)
        assertEquals(0, state.checkCompletedCount)
        assertEquals(0, state.offlineSkippedCount)
        assertEquals(0, checker.calls)
        assertFalse(state.monitor!!.isActive)
    }

    @Test
    fun `refresh reloads monitor edited elsewhere`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { CheckResult(now, true, 200, 100) })
        val id = seedMonitor(repo)
        val viewModel = MonitorDetailViewModel(handle(id), repo)
        advanceUntilIdle()
        assertEquals("Website Utama", viewModel.uiState.value.monitor!!.name)

        val edited = viewModel.uiState.value.monitor!!.copy(name = "Website Baru", slowThresholdMs = 5_000)
        repo.updateMonitor(edited)
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Website Baru", state.monitor!!.name)
        assertEquals(5_000, state.monitor.slowThresholdMs)
    }

    @Test
    fun `toggle active pauses and resumes monitor`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { CheckResult(now, true, 200, 100) })
        val id = seedMonitor(repo)
        val viewModel = MonitorDetailViewModel(handle(id), repo)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.monitor!!.isActive)

        viewModel.toggleActive()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.monitor!!.isActive)
        assertFalse(dao.getById(id)!!.isActive)

        viewModel.toggleActive()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.monitor!!.isActive)
        assertTrue(dao.getById(id)!!.isActive)
    }

    @Test
    fun `delete removes monitor and marks screen deleted`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { CheckResult(now, true, 200, 100) })
        val id = seedMonitor(repo)
        val viewModel = MonitorDetailViewModel(handle(id), repo)
        advanceUntilIdle()

        viewModel.delete()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.deleted)
        assertFalse(state.notFound)
        assertEquals(0, dao.monitorCount())
    }

    @Test
    fun `missing monitor exposes not found state`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { CheckResult(now, true, 200, 100) })
        val viewModel = MonitorDetailViewModel(handle(999L), repo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.notFound)
        assertNull(state.monitor)
    }
}
