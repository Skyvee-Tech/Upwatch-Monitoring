package com.upwatch.app.ui.dashboard

import com.upwatch.app.core.live.LiveModeController
import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.testing.FakeSettingsStore
import com.upwatch.app.testing.FakeUpWatchDao
import com.upwatch.app.testing.LambdaChecker
import com.upwatch.app.testing.createRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes DashboardViewModel: state loading/empty/content/error, filter, refresh, pause/resume, hapus + undo. */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private fun monitor(
        name: String,
        currentStatus: MonitorStatus = MonitorStatus.UNKNOWN,
        isActive: Boolean = true,
        lastResponseTimeMs: Int? = null,
        lastCheckedAt: Long? = null,
        sortOrder: Int = 0,
        failureThreshold: Int = 1,
    ) = Monitor(
        name = name,
        type = MonitorType.HTTP,
        target = "https://contoh.id",
        isActive = isActive,
        currentStatus = currentStatus,
        failureThreshold = failureThreshold,
        lastResponseTimeMs = lastResponseTimeMs,
        lastCheckedAt = lastCheckedAt,
        sortOrder = sortOrder,
        createdAt = 100L,
    )

    private fun success(timestamp: Long, responseTimeMs: Int = 100) = CheckResult(
        timestamp = timestamp,
        isSuccess = true,
        statusCode = 200,
        responseTimeMs = responseTimeMs,
    )

    private fun viewModelFor(
        repo: MonitorRepository,
        settingsStore: FakeSettingsStore = FakeSettingsStore(),
    ): DashboardViewModel = DashboardViewModel(
        repository = repo,
        liveModeController = LiveModeController(
            settings = MutableStateFlow(AppSettings()),
            checkActiveMonitors = {},
            scope = CoroutineScope(Job()),
        ),
        settingsStore = settingsStore,
    )

    private fun runDashboardTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private suspend fun MonitorRepository.addCheck(
        monitorId: Long,
        timestamp: Long,
        isSuccess: Boolean,
        responseTimeMs: Int?,
        dao: FakeUpWatchDao,
    ) {
        dao.insert(
            CheckResultEntity(
                monitorId = monitorId,
                timestamp = timestamp,
                isSuccess = isSuccess,
                responseTimeMs = responseTimeMs,
                attempts = if (isSuccess) 1 else 3,
            ),
        )
    }

    @Test
    fun `onboarding done comes from settings and can be marked`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val store = FakeSettingsStore()
        val viewModel = viewModelFor(repo, store)

        assertNull(viewModel.onboardingDone.value)
        advanceUntilIdle()
        assertEquals(false, viewModel.onboardingDone.value)

        viewModel.markOnboardingDone()
        advanceUntilIdle()

        assertTrue(store.current.onboardingDone)
        assertEquals(true, viewModel.onboardingDone.value)
    }

    @Test
    fun `persisted onboarding done is loaded from settings`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val viewModel = viewModelFor(repo, FakeSettingsStore(AppSettings(onboardingDone = true)))

        advanceUntilIdle()

        assertEquals(true, viewModel.onboardingDone.value)
    }

    @Test
    fun `starts loading then empty when there are no monitors`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })

        val viewModel = viewModelFor(repo)

        assertEquals(DashboardUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(DashboardUiState.Empty, viewModel.uiState.value)
        assertNull(viewModel.pendingDeletion.value)
    }

    @Test
    fun `observe failure exposes error state`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        dao.observeFailure = IllegalStateException("Database rusak")
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })

        val viewModel = viewModelFor(repo)
        advanceUntilIdle()

        assertEquals(DashboardUiState.Error("Database rusak"), viewModel.uiState.value)
    }

    @Test
    fun `content exposes summary monitor details sparkline and uptime`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val now = System.currentTimeMillis()
        val upId = repo.addMonitor(
            monitor("Up", currentStatus = MonitorStatus.UP, lastResponseTimeMs = 100, sortOrder = 0),
        )
        val downId = repo.addMonitor(
            monitor("Down", currentStatus = MonitorStatus.DOWN, sortOrder = 1),
        )
        val slowId = repo.addMonitor(
            monitor("Slow", currentStatus = MonitorStatus.DEGRADED, lastResponseTimeMs = 2_500, sortOrder = 2),
        )
        val pausedId = repo.addMonitor(
            monitor(
                "Paused",
                currentStatus = MonitorStatus.UP,
                isActive = false,
                lastResponseTimeMs = 300,
                sortOrder = 3,
            ),
        )

        // 35 check terakhir (satu per menit), satu gagal di dalam 24 jam.
        for (i in 0 until 35) {
            val timestamp = now - (35 - i) * 60_000L
            val ok = i != 10
            repo.addCheck(upId, timestamp, ok, if (ok) 100 + i else null, dao)
        }
        // 5 kegagalan lama di luar jendela 24 jam harus diabaikan uptime 24 jam.
        for (i in 0 until 5) {
            repo.addCheck(upId, now - 25L * 3_600_000L - i * 60_000L, false, null, dao)
        }
        // Paused cuma punya data lama, jadi uptime 24 jam = null.
        repo.addCheck(pausedId, now - 48L * 3_600_000L, true, 200, dao)

        val viewModel = viewModelFor(repo)
        advanceUntilIdle()

        val content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(DashboardFilter.ALL, content.activeFilter)
        assertFalse(content.isRefreshing)
        assertEquals(4, content.summary.total)
        assertEquals(1, content.summary.up)
        assertEquals(1, content.summary.down)
        assertEquals(967, content.summary.averageResponseMs)
        assertEquals(listOf(upId, downId, slowId, pausedId), content.monitors.map { it.monitor.id })

        val up = content.monitors.single { it.monitor.id == upId }
        assertEquals(MonitorDisplayStatus.UP, up.displayStatus)
        assertEquals(30, up.sparkline.size)
        assertEquals(now - 30 * 60_000L, up.sparkline.first().timestamp)
        assertEquals(now - 60_000L, up.sparkline.last().timestamp)
        assertTrue(up.sparkline.zipWithNext().all { (a, b) -> a.timestamp < b.timestamp })
        assertTrue(up.sparkline.any { !it.isSuccess })
        assertEquals(34.0 / 35.0 * 100.0, up.uptime24hPercent!!, 0.0001)

        val down = content.monitors.single { it.monitor.id == downId }
        assertEquals(MonitorDisplayStatus.DOWN, down.displayStatus)
        assertNull(down.uptime24hPercent)

        val slow = content.monitors.single { it.monitor.id == slowId }
        assertEquals(MonitorDisplayStatus.DEGRADED, slow.displayStatus)
        assertTrue(slow.sparkline.isEmpty())
        assertNull(slow.uptime24hPercent)

        val paused = content.monitors.single { it.monitor.id == pausedId }
        assertEquals(MonitorDisplayStatus.PAUSED, paused.displayStatus)
        assertNull(paused.uptime24hPercent)
        assertEquals(1, paused.sparkline.size)
    }

    @Test
    fun `summary exposes latest check time and hides monitor pending deletion`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val firstId = repo.addMonitor(
            monitor("Pertama", currentStatus = MonitorStatus.UP, lastCheckedAt = 1_000L, sortOrder = 0),
        )
        val secondId = repo.addMonitor(
            monitor("Kedua", currentStatus = MonitorStatus.UP, lastCheckedAt = 2_000L, sortOrder = 1),
        )
        val newestId = repo.addMonitor(
            monitor("Terbaru", currentStatus = MonitorStatus.UP, lastCheckedAt = 3_000L, sortOrder = 2),
        )

        val viewModel = viewModelFor(repo)
        advanceUntilIdle()

        var content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(3_000L, content.summary.lastCheckedAt)

        viewModel.deleteMonitor(newestId)
        content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(2, content.summary.total)
        assertEquals(2_000L, content.summary.lastCheckedAt)

        viewModel.undoDelete()
        content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(3, content.summary.total)
        assertEquals(3_000L, content.summary.lastCheckedAt)
        assertEquals(listOf(firstId, secondId, newestId), content.monitors.map { it.monitor.id })
    }

    @Test
    fun `filter narrows monitor list and stores active filter`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val upId = repo.addMonitor(monitor("Up", currentStatus = MonitorStatus.UP, sortOrder = 0))
        val downId = repo.addMonitor(monitor("Down", currentStatus = MonitorStatus.DOWN, sortOrder = 1))
        val slowId = repo.addMonitor(monitor("Slow", currentStatus = MonitorStatus.DEGRADED, sortOrder = 2))
        val pausedId = repo.addMonitor(
            monitor("Paused", currentStatus = MonitorStatus.UP, isActive = false, sortOrder = 3),
        )

        val viewModel = viewModelFor(repo)
        advanceUntilIdle()

        viewModel.setFilter(DashboardFilter.DOWN)
        var content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(DashboardFilter.DOWN, content.activeFilter)
        assertEquals(listOf(downId), content.monitors.map { it.monitor.id })
        assertEquals(4, content.summary.total)

        viewModel.setFilter(DashboardFilter.SLOW)
        content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(listOf(slowId), content.monitors.map { it.monitor.id })

        viewModel.setFilter(DashboardFilter.UP)
        content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(listOf(upId), content.monitors.map { it.monitor.id })

        viewModel.setFilter(DashboardFilter.PAUSED)
        content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(listOf(pausedId), content.monitors.map { it.monitor.id })

        viewModel.setFilter(DashboardFilter.ALL)
        content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(listOf(upId, downId, slowId, pausedId), content.monitors.map { it.monitor.id })
    }

    @Test
    fun `refreshAll checks active monitors only and clears refreshing flag`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val checkedIds = mutableListOf<Long>()
        val checker = LambdaChecker { monitor ->
            checkedIds += monitor.id
            success(timestamp = System.currentTimeMillis(), responseTimeMs = 88)
        }
        val repo = createRepository(dao, checker)
        val firstId = repo.addMonitor(monitor("Pertama", currentStatus = MonitorStatus.UNKNOWN, sortOrder = 0))
        val secondId = repo.addMonitor(monitor("Kedua", currentStatus = MonitorStatus.UNKNOWN, sortOrder = 1))
        val pausedId = repo.addMonitor(
            monitor("Dijeda", currentStatus = MonitorStatus.UNKNOWN, isActive = false, sortOrder = 2),
        )

        val viewModel = viewModelFor(repo)
        advanceUntilIdle()
        assertTrue(checkedIds.isEmpty())

        viewModel.refreshAll()
        advanceUntilIdle()

        assertEquals(setOf(firstId, secondId), checkedIds.toSet())
        assertEquals(2, checkedIds.size)
        assertFalse(checkedIds.contains(pausedId))
        val content = viewModel.uiState.value as DashboardUiState.Content
        assertFalse(content.isRefreshing)
        assertEquals(MonitorDisplayStatus.UP, content.monitors.single { it.monitor.id == firstId }.displayStatus)
        assertEquals(MonitorDisplayStatus.UP, content.monitors.single { it.monitor.id == secondId }.displayStatus)
        assertEquals(
            MonitorDisplayStatus.PAUSED,
            content.monitors.single { it.monitor.id == pausedId }.displayStatus,
        )
        assertEquals(2, content.summary.up)
    }

    @Test
    fun `pause and resume update persisted monitor and displayed state`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val id = repo.addMonitor(
            monitor("Website", currentStatus = MonitorStatus.UP, lastResponseTimeMs = 100),
        )
        val viewModel = viewModelFor(repo)
        advanceUntilIdle()

        viewModel.pauseMonitor(id)
        advanceUntilIdle()

        assertFalse(dao.getById(id)!!.isActive)
        var content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(MonitorDisplayStatus.PAUSED, content.monitors.single().displayStatus)
        assertEquals(0, content.summary.up)
        assertEquals(MonitorStatus.UP.name, dao.getById(id)!!.currentStatus)

        viewModel.resumeMonitor(id)
        advanceUntilIdle()

        assertTrue(dao.getById(id)!!.isActive)
        content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(MonitorDisplayStatus.UP, content.monitors.single().displayStatus)
        assertEquals(1, content.summary.up)
    }

    @Test
    fun `delete hides monitor immediately then permanently deletes after undo timeout`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val firstId = repo.addMonitor(monitor("Pertama", currentStatus = MonitorStatus.UP, sortOrder = 0))
        val secondId = repo.addMonitor(monitor("Kedua", currentStatus = MonitorStatus.UP, sortOrder = 1))
        val viewModel = viewModelFor(repo)
        advanceUntilIdle()

        viewModel.deleteMonitor(firstId)

        assertEquals(PendingDeletion(firstId, "Pertama"), viewModel.pendingDeletion.value)
        var content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(listOf(secondId), content.monitors.map { it.monitor.id })
        assertEquals(1, content.summary.total)
        assertNotNull(dao.getById(firstId))

        advanceTimeBy(4_999L)
        runCurrent()
        assertNotNull(dao.getById(firstId))
        assertEquals(firstId, viewModel.pendingDeletion.value?.monitorId)

        advanceTimeBy(5L)
        runCurrent()
        advanceUntilIdle()

        assertNull(dao.getById(firstId))
        assertNull(viewModel.pendingDeletion.value)
        content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(1, content.monitors.size)
        assertEquals(secondId, content.monitors.single().monitor.id)
    }

    @Test
    fun `undo delete cancels permanent deletion and restores monitor`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val firstId = repo.addMonitor(monitor("Pertama", currentStatus = MonitorStatus.UP, sortOrder = 0))
        val secondId = repo.addMonitor(monitor("Kedua", currentStatus = MonitorStatus.UP, sortOrder = 1))
        val viewModel = viewModelFor(repo)
        advanceUntilIdle()

        viewModel.deleteMonitor(firstId)
        viewModel.undoDelete()

        assertNull(viewModel.pendingDeletion.value)
        var content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(listOf(firstId, secondId), content.monitors.map { it.monitor.id })
        assertEquals(2, content.summary.total)

        advanceTimeBy(10_000L)
        runCurrent()
        advanceUntilIdle()

        assertNotNull(dao.getById(firstId))
        assertEquals(2, dao.monitorCount())
        content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(2, content.monitors.size)
    }

    @Test
    fun `deleting last monitor shows empty and undo restores content`() = runDashboardTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success(1_000L) })
        val id = repo.addMonitor(monitor("Satu-satunya", currentStatus = MonitorStatus.UP))
        val viewModel = viewModelFor(repo)
        advanceUntilIdle()

        viewModel.deleteMonitor(id)

        assertEquals(DashboardUiState.Empty, viewModel.uiState.value)
        assertNotNull(viewModel.pendingDeletion.value)

        viewModel.undoDelete()

        val content = viewModel.uiState.value as DashboardUiState.Content
        assertEquals(1, content.summary.total)
        assertEquals(id, content.monitors.single().monitor.id)
    }
}
