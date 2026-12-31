package com.upwatch.app.ui.settings

import com.upwatch.app.data.local.entity.CheckResultEntity
import com.upwatch.app.data.local.entity.IncidentEntity
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.domain.model.ThemeMode
import com.upwatch.app.testing.FakeDemoDataController
import com.upwatch.app.testing.FakeSettingsStore
import com.upwatch.app.testing.FakeUpWatchDao
import com.upwatch.app.testing.LambdaChecker
import com.upwatch.app.testing.createRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes SettingsViewModel: muat setting, semua setter tersimpan, validasi opsi, hapus riwayat, data demo. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private fun runVmTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun repo(dao: FakeUpWatchDao = FakeUpWatchDao()) = createRepository(
        dao = dao,
        checker = LambdaChecker {
            com.upwatch.app.domain.model.CheckResult(timestamp = 1_000L, isSuccess = true, statusCode = 200)
        },
    )

    @Test
    fun `loads persisted settings from store`() = runVmTest {
        val persisted = AppSettings(
            themeMode = ThemeMode.LIGHT,
            defaultIntervalMinutes = 60,
            liveModeEnabled = true,
            liveModeIntervalSec = 60,
            notifyOnDown = false,
            notifyOnRecovery = false,
            notifyOnSlow = true,
            retentionDays = 90,
        )
        val viewModel = SettingsViewModel(FakeSettingsStore(persisted), repo(), FakeDemoDataController())

        advanceUntilIdle()

        assertEquals(persisted, viewModel.uiState.value.settings)
    }

    @Test
    fun `every setting update is saved and reflected in state`() = runVmTest {
        val store = FakeSettingsStore()
        val viewModel = SettingsViewModel(store, repo(), FakeDemoDataController())
        advanceUntilIdle()

        viewModel.setThemeMode(ThemeMode.LIGHT)
        viewModel.setDefaultIntervalMinutes(60)
        viewModel.setLiveModeEnabled(true)
        viewModel.setLiveModeIntervalSec(60)
        viewModel.setNotifyOnDown(false)
        viewModel.setNotifyOnRecovery(false)
        viewModel.setNotifyOnSlow(true)
        viewModel.setRetentionDays(90)
        advanceUntilIdle()

        assertEquals(ThemeMode.LIGHT, store.current.themeMode)
        assertEquals(60, store.current.defaultIntervalMinutes)
        assertTrue(store.current.liveModeEnabled)
        assertEquals(60, store.current.liveModeIntervalSec)
        assertFalse(store.current.notifyOnDown)
        assertFalse(store.current.notifyOnRecovery)
        assertTrue(store.current.notifyOnSlow)
        assertEquals(90, store.current.retentionDays)
        assertEquals(store.current, viewModel.uiState.value.settings)
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `invalid option values are ignored`() = runVmTest {
        val store = FakeSettingsStore()
        val viewModel = SettingsViewModel(store, repo(), FakeDemoDataController())
        advanceUntilIdle()

        viewModel.setDefaultIntervalMinutes(10)
        viewModel.setLiveModeIntervalSec(45)
        viewModel.setRetentionDays(15)
        advanceUntilIdle()

        assertEquals(AppSettings(), store.current)
        assertEquals(AppSettings(), viewModel.uiState.value.settings)
    }

    @Test
    fun `write failure shows error message and message can be consumed`() = runVmTest {
        val store = FakeSettingsStore().apply { writeFailure = IllegalStateException("disk penuh") }
        val viewModel = SettingsViewModel(store, repo(), FakeDemoDataController())
        advanceUntilIdle()

        viewModel.setThemeMode(ThemeMode.LIGHT)
        advanceUntilIdle()

        assertEquals(SettingsMessage.Error, viewModel.uiState.value.message)
        assertEquals(AppSettings(), viewModel.uiState.value.settings)

        viewModel.messageShown()
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `clear history removes checks and incidents but keeps monitors`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repository = repo(dao)
        val id = repository.addMonitor(
            Monitor(
                name = "Website",
                type = MonitorType.HTTP,
                target = "https://contoh.id",
                currentStatus = MonitorStatus.DOWN,
                consecutiveFailures = 2,
                lastCheckedAt = 5_000L,
                lastStatusChangeAt = 4_000L,
                lastResponseTimeMs = 321,
            ),
        )
        dao.insert(CheckResultEntity(monitorId = id, timestamp = 1_000L, isSuccess = true, responseTimeMs = 100))
        dao.insert(IncidentEntity(monitorId = id, startedAt = 3_000L, endedAt = null, reason = "TIMEOUT"))
        val viewModel = SettingsViewModel(FakeSettingsStore(), repository, FakeDemoDataController())
        advanceUntilIdle()

        viewModel.clearHistory()
        assertTrue(viewModel.uiState.value.isClearingHistory)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isClearingHistory)
        assertEquals(SettingsMessage.HistoryCleared, state.message)
        assertEquals(1, dao.monitorCount())
        assertEquals(0, dao.checkCount())
        assertTrue(dao.incidentsFor(id).isEmpty())
        assertEquals("UNKNOWN", dao.getById(id)!!.currentStatus)
    }

    @Test
    fun `seed demo data reports added monitor count`() = runVmTest {
        val demo = FakeDemoDataController().apply { seedResult = listOf(10L, 11L, 12L) }
        val viewModel = SettingsViewModel(FakeSettingsStore(), repo(), demo)
        advanceUntilIdle()

        viewModel.seedDemoData()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, demo.seedCalls)
        assertFalse(state.isDemoBusy)
        assertEquals(SettingsMessage.DemoSeeded(3), state.message)
        viewModel.messageShown()
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `delete demo data reports removed monitor count`() = runVmTest {
        val demo = FakeDemoDataController().apply { deleteResult = 7 }
        val viewModel = SettingsViewModel(FakeSettingsStore(), repo(), demo)
        advanceUntilIdle()

        viewModel.deleteDemoData()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, demo.deleteCalls)
        assertFalse(state.isDemoBusy)
        assertEquals(SettingsMessage.DemoDeleted(7), state.message)
    }

    @Test
    fun `demo actions ignore double taps while busy`() = runVmTest {
        val gate = CompletableDeferred<Unit>()
        val demo = FakeDemoDataController().apply { this.gate = gate }
        val viewModel = SettingsViewModel(FakeSettingsStore(), repo(), demo)
        advanceUntilIdle()

        viewModel.seedDemoData()
        runCurrent()
        assertTrue(viewModel.uiState.value.isDemoBusy)
        viewModel.seedDemoData()
        viewModel.deleteDemoData()
        runCurrent()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, demo.seedCalls)
        assertEquals(0, demo.deleteCalls)
        assertFalse(viewModel.uiState.value.isDemoBusy)
    }

    @Test
    fun `demo failure resets busy flag and shows error`() = runVmTest {
        val demo = FakeDemoDataController().apply { failure = IllegalStateException("gagal") }
        val viewModel = SettingsViewModel(FakeSettingsStore(), repo(), demo)
        advanceUntilIdle()

        viewModel.seedDemoData()
        advanceUntilIdle()

        assertEquals(SettingsMessage.Error, viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isDemoBusy)
    }
}
