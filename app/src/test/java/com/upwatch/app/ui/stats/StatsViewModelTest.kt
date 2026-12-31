package com.upwatch.app.ui.stats

import androidx.lifecycle.SavedStateHandle
import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.MonitorRange
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorDisplayStatus
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes StatsViewModel: loading/empty/content/error, rentang tersimpan, dan refresh. */
@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModelTest {

    private val now = System.currentTimeMillis()
    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour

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
        name: String = "Website",
        status: MonitorStatus = MonitorStatus.UP,
        isActive: Boolean = true,
    ): Long = repo.addMonitor(
        Monitor(
            name = name,
            type = MonitorType.HTTP,
            target = "https://upwatch.id/${name.lowercase()}",
            isActive = isActive,
            currentStatus = status,
            slowThresholdMs = 2_000,
            createdAt = now - 30 * day,
        ),
    )

    private suspend fun FakeUpWatchDao.insertCheck(
        monitorId: Long,
        timestamp: Long,
        isSuccess: Boolean,
        responseTimeMs: Int?,
    ) {
        insert(
            CheckResultEntity(
                monitorId = monitorId,
                timestamp = timestamp,
                isSuccess = isSuccess,
                statusCode = if (isSuccess) 200 else 503,
                responseTimeMs = responseTimeMs,
                errorType = if (isSuccess) null else CheckErrorType.TIMEOUT.name,
                attempts = if (isSuccess) 1 else 3,
            ),
        )
    }

    private suspend fun FakeUpWatchDao.insertIncident(
        monitorId: Long,
        startedAt: Long,
        endedAt: Long?,
    ) {
        insert(IncidentEntity(monitorId = monitorId, startedAt = startedAt, endedAt = endedAt, reason = "TIMEOUT"))
    }

    @Test
    fun `starts loading then empty when there are no monitors`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { ok() })

        val viewModel = StatsViewModel(SavedStateHandle(), repo)

        assertEquals(StatsUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()
        assertEquals(StatsUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `observe failure exposes error state`() = runVmTest {
        val dao = FakeUpWatchDao()
        dao.observeFailure = IllegalStateException("Database rusak")
        val repo = createRepository(dao, LambdaChecker { ok() })

        val viewModel = StatsViewModel(SavedStateHandle(), repo)
        advanceUntilIdle()

        assertEquals(StatsUiState.Error("Database rusak"), viewModel.uiState.value)
    }

    @Test
    fun `content aggregates selected range and 30 day heatmap`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { ok() })
        val websiteId = seedMonitor(repo, "Website", MonitorStatus.UP)
        val serverId = seedMonitor(repo, "Server", MonitorStatus.DOWN)
        val pausedId = seedMonitor(repo, "Lama", MonitorStatus.UP, isActive = false)

        dao.insertCheck(websiteId, now - 30 * minute, true, 180)
        dao.insertCheck(websiteId, now - 20 * minute, true, 220)
        dao.insertCheck(websiteId, now - 10 * minute, false, null)
        dao.insertCheck(websiteId, now - 3 * day, false, null)
        dao.insertCheck(serverId, now - 15 * minute, true, 60)
        // Sengaja 2 jam lalu (beda jam dengan gagal website -10 mnt) biar sel heatmap nggak
        // bertabrakan tergantung jam dinding saat tes jalan.
        dao.insertCheck(serverId, now - 2 * hour, false, null)
        dao.insertIncident(websiteId, now - 10 * minute, now - 5 * minute)
        dao.insertIncident(serverId, now - 40 * minute, now - 30 * minute)
        dao.insertIncident(serverId, now - 20 * minute, now - 18 * minute)

        val viewModel = StatsViewModel(SavedStateHandle(), repo)
        advanceUntilIdle()

        val content = viewModel.uiState.value as StatsUiState.Content
        assertEquals(MonitorRange.HOURS_24, content.range)
        val data = content.data
        assertEquals(MonitorRange.HOURS_24, data.range)
        assertEquals(3.0 / 5.0 * 100.0, data.summary.overallUptimePercent!!, 0.0001)
        assertEquals(3, data.summary.totalIncidents)
        assertEquals((180 + 220 + 60) / 3.0, data.summary.averageResponseMs!!, 0.0001)
        assertEquals(10 * minute, data.summary.longestDowntimeMs)
        assertEquals(3, data.totalMonitors)
        assertEquals(
            listOf(
                websiteId to MonitorDisplayStatus.UP,
                serverId to MonitorDisplayStatus.DOWN,
                pausedId to MonitorDisplayStatus.PAUSED,
            ).map { it.second },
            listOf(
                data.statusCounts.single { it.status == MonitorDisplayStatus.UP }.status,
                data.statusCounts.single { it.status == MonitorDisplayStatus.DOWN }.status,
                data.statusCounts.single { it.status == MonitorDisplayStatus.PAUSED }.status,
            ),
        )
        assertEquals(3, data.statusCounts.sumOf { it.count })

        assertEquals(listOf(serverId, websiteId, pausedId), data.uptimeBars.map { it.monitorId })
        assertEquals(50.0, data.uptimeBars[0].uptimePercent!!, 0.0001)
        assertEquals(2.0 / 3.0 * 100.0, data.uptimeBars[1].uptimePercent!!, 0.0001)
        assertNull(data.uptimeBars[2].uptimePercent)

        assertEquals(listOf(websiteId, serverId), data.multiLine.series.map { it.monitorId })
        assertTrue(data.multiLine.series.all { it.points.isNotEmpty() })

        // Failure 3 hari lalu tetap masuk heatmap 30 hari walau rentang terpilih 24 jam.
        assertEquals(3, data.heatmap.totalFailures)
        assertEquals(1, data.heatmap.maxCount)

        assertEquals(listOf(websiteId, serverId), data.slowestRanking.map { it.monitorId })
        assertEquals(listOf(serverId, websiteId), data.mostDownRanking.map { it.monitorId })
        assertEquals(listOf(2, 1), data.mostDownRanking.map { it.incidentCount })
    }

    @Test
    fun `monitors without checks produce content with empty charts`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { ok() })
        seedMonitor(repo, "Baru", MonitorStatus.UNKNOWN)

        val viewModel = StatsViewModel(SavedStateHandle(), repo)
        advanceUntilIdle()

        val content = viewModel.uiState.value as StatsUiState.Content
        assertNull(content.data.summary.overallUptimePercent)
        assertEquals(0, content.data.summary.totalIncidents)
        assertNull(content.data.summary.averageResponseMs)
        assertNull(content.data.summary.longestDowntimeMs)
        assertFalse(content.data.multiLine.hasAnyPoint)
        assertEquals(0, content.data.heatmap.totalFailures)
        assertTrue(content.data.slowestRanking.isEmpty())
        assertTrue(content.data.mostDownRanking.isEmpty())
    }

    @Test
    fun `setRange reloads window and saves selection in SavedStateHandle`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { ok() })
        val id = seedMonitor(repo)
        dao.insertCheck(id, now - 30 * minute, true, 200)
        dao.insertCheck(id, now - 3 * day, false, null)
        val savedState = SavedStateHandle()

        val viewModel = StatsViewModel(savedState, repo)
        advanceUntilIdle()
        assertEquals(100.0, (viewModel.uiState.value as StatsUiState.Content).data.summary.overallUptimePercent!!, 0.0001)

        viewModel.setRange(MonitorRange.DAYS_7)
        advanceUntilIdle()

        val sevenDay = viewModel.uiState.value as StatsUiState.Content
        assertEquals(MonitorRange.DAYS_7, sevenDay.range)
        assertEquals(50.0, sevenDay.data.summary.overallUptimePercent!!, 0.0001)
        assertEquals("DAYS_7", savedState.get<String>("range"))

        viewModel.setRange(MonitorRange.HOURS_1)
        advanceUntilIdle()
        assertEquals(MonitorRange.DAYS_7, (viewModel.uiState.value as StatsUiState.Content).range)
        assertEquals("DAYS_7", savedState.get<String>("range"))

        val restored = StatsViewModel(savedState, repo)
        advanceUntilIdle()
        val restoredContent = restored.uiState.value as StatsUiState.Content
        assertEquals(MonitorRange.DAYS_7, restoredContent.range)
        assertEquals(50.0, restoredContent.data.summary.overallUptimePercent!!, 0.0001)
    }

    @Test
    fun `refresh reloads content without switching to loading`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { ok() })
        val id = seedMonitor(repo)
        dao.insertCheck(id, now - 30 * minute, true, 100)
        val viewModel = StatsViewModel(SavedStateHandle(), repo)
        advanceUntilIdle()
        assertEquals(100.0, (viewModel.uiState.value as StatsUiState.Content).data.summary.overallUptimePercent!!, 0.0001)

        dao.insertCheck(id, now - 5 * minute, false, null)
        viewModel.refresh()

        assertTrue(viewModel.uiState.value is StatsUiState.Content)
        advanceUntilIdle()
        val updated = viewModel.uiState.value as StatsUiState.Content
        assertEquals(50.0, updated.data.summary.overallUptimePercent!!, 0.0001)
    }

    private fun ok() = com.upwatch.app.domain.model.CheckResult(
        timestamp = System.currentTimeMillis(),
        isSuccess = true,
        statusCode = 200,
        responseTimeMs = 100,
    )
}
