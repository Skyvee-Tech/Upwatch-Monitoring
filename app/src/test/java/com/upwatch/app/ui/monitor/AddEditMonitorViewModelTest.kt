package com.upwatch.app.ui.monitor

import androidx.lifecycle.SavedStateHandle
import com.upwatch.app.data.remote.CheckerFactory
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.MonitorFormError
import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.HttpMethod
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.testing.FakeSettingsStore
import com.upwatch.app.testing.FakeUpWatchDao
import com.upwatch.app.testing.LambdaChecker
import com.upwatch.app.testing.createRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes AddEditMonitorViewModel: default, validasi live, tes tanpa simpan, simpan/ubah, SavedStateHandle. */
@OptIn(ExperimentalCoroutinesApi::class)
class AddEditMonitorViewModelTest {

    private fun handle(monitorId: Long = -1L) = SavedStateHandle(mapOf("monitorId" to monitorId))

    private fun success(code: Int = 200, responseTimeMs: Int = 120) = CheckResult(
        timestamp = 1_000L,
        isSuccess = true,
        statusCode = code,
        responseTimeMs = responseTimeMs,
    )

    private fun runVmTest(block: suspend TestScope.() -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            block()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun factory(checker: LambdaChecker) = CheckerFactory(httpChecker = checker, tcpChecker = checker)

    private fun monitor(
        id: Long = 0L,
        name: String = "Lama",
        target: String = "https://lama.id",
        type: MonitorType = MonitorType.HTTP,
        isActive: Boolean = true,
        sortOrder: Int = 0,
        createdAt: Long = 42L,
    ) = Monitor(
        id = id,
        name = name,
        type = type,
        target = target,
        isActive = isActive,
        currentStatus = MonitorStatus.UP,
        consecutiveFailures = 2,
        lastCheckedAt = 123L,
        lastStatusChangeAt = 100L,
        lastResponseTimeMs = 50,
        sortOrder = sortOrder,
        createdAt = createdAt,
    )

    private suspend fun MonitorRepository.seed(monitor: Monitor): Long = addMonitor(monitor)

    @Test
    fun `new form starts with defaults and required field errors`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success() })
        val viewModel = AddEditMonitorViewModel(handle(), repo, factory(LambdaChecker { success() }), FakeSettingsStore())
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isEditing)
        assertFalse(state.isLoading)
        assertEquals("", state.name)
        assertEquals(MonitorType.HTTP, state.type)
        assertEquals(15, state.intervalMinutes)
        assertEquals("10000", state.timeoutText)
        assertEquals(MonitorFormError.NAME_REQUIRED, state.validation.nameError)
        assertEquals(MonitorFormError.TARGET_REQUIRED, state.validation.targetError)
        assertFalse(state.validation.isValid)
    }

    @Test
    fun `form becomes valid after name and target are entered`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success() })
        val viewModel = AddEditMonitorViewModel(handle(), repo, factory(LambdaChecker { success() }), FakeSettingsStore())

        viewModel.onNameChange("  Website  ")
        viewModel.onTargetChange("contoh.id")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Website", state.validation.normalizedName)
        assertEquals("https://contoh.id", state.validation.normalizedTarget)
        assertNull(state.validation.nameError)
        assertNull(state.validation.targetError)
        assertTrue(state.validation.isValid)
    }

    @Test
    fun `test now runs one attempt without saving and blocks double tap`() = runVmTest {
        val dao = FakeUpWatchDao()
        val checker = LambdaChecker { success(code = 204, responseTimeMs = 87) }
        val repo = createRepository(dao, checker)
        val viewModel = AddEditMonitorViewModel(handle(), repo, factory(checker), FakeSettingsStore())

        viewModel.onNameChange("Website")
        viewModel.onTargetChange("contoh.id")
        advanceUntilIdle()

        viewModel.testNow()
        assertTrue(viewModel.uiState.value.isTesting)
        viewModel.testNow()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isTesting)
        assertEquals(204, state.testResult!!.statusCode)
        assertEquals(87, state.testResult!!.responseTimeMs)
        assertNull(state.testError)
        assertEquals(0, dao.monitorCount())
        assertEquals(1, checker.calls)
    }

    @Test
    fun `test now turns a hanging check into timeout within timeout plus one second`() = runVmTest {
        val dao = FakeUpWatchDao()
        val hanging = LambdaChecker { awaitCancellation() }
        val repo = createRepository(dao, LambdaChecker { success() })
        val viewModel = AddEditMonitorViewModel(handle(), repo, factory(hanging), FakeSettingsStore())

        viewModel.onNameChange("Website")
        viewModel.onTargetChange("contoh.id")
        viewModel.onTimeoutChange("1000")
        advanceUntilIdle()

        viewModel.testNow()
        advanceTimeBy(1_999L)
        runCurrent()
        assertTrue(viewModel.uiState.value.isTesting)

        advanceTimeBy(2L)
        runCurrent()

        val state = viewModel.uiState.value
        assertFalse(state.isTesting)
        assertEquals(CheckErrorType.TIMEOUT, state.testResult!!.errorType)
        assertEquals(0, dao.monitorCount())
    }

    @Test
    fun `save new monitor normalizes target and runs first check`() = runVmTest {
        val dao = FakeUpWatchDao()
        val checker = LambdaChecker { success(responseTimeMs = 95) }
        val repo = createRepository(dao, checker)
        val viewModel = AddEditMonitorViewModel(handle(), repo, factory(checker), FakeSettingsStore())

        viewModel.onNameChange("Website")
        viewModel.onTargetChange("contoh.id")
        viewModel.onIntervalChange(60)
        advanceUntilIdle()

        viewModel.save()
        assertTrue(viewModel.uiState.value.isSaving)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.saved)
        assertFalse(state.isSaving)
        assertEquals(1, dao.monitorCount())
        val stored = dao.getAll().single()
        assertEquals("Website", stored.name)
        assertEquals("https://contoh.id", stored.target)
        assertEquals(60, stored.intervalMinutes)
        assertEquals("UP", stored.currentStatus)
        assertEquals(1, dao.checkCount())
        assertEquals(1, checker.calls)
    }

    @Test
    fun `edit loads monitor and save preserves runtime fields`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success() })
        val existing = monitor(isActive = false, sortOrder = 4, createdAt = 42L)
        val id = repo.seed(existing)
        val viewModel = AddEditMonitorViewModel(handle(id), repo, factory(LambdaChecker { success() }), FakeSettingsStore())
        advanceUntilIdle()

        var state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertFalse(state.isLoading)
        assertNull(state.loadError)
        assertEquals("Lama", state.name)
        assertEquals("https://lama.id", state.target)

        viewModel.onNameChange("Baru")
        viewModel.onTargetChange("baru.id")
        viewModel.onIntervalChange(180)
        viewModel.save()
        advanceUntilIdle()

        state = viewModel.uiState.value
        assertTrue(state.saved)
        assertEquals(1, dao.monitorCount())
        val stored = dao.getById(id)!!
        assertEquals("Baru", stored.name)
        assertEquals("https://baru.id", stored.target)
        assertEquals(180, stored.intervalMinutes)
        assertEquals("UP", stored.currentStatus)
        assertEquals(2, stored.consecutiveFailures)
        assertEquals(123L, stored.lastCheckedAt)
        assertEquals(42L, stored.createdAt)
        assertEquals(4, stored.sortOrder)
        assertFalse(stored.isActive)
        assertEquals(0, dao.checkCount(id))
    }

    @Test
    fun `form state is restored from SavedStateHandle`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success() })
        val savedState = handle()

        val first = AddEditMonitorViewModel(savedState, repo, factory(LambdaChecker { success() }), FakeSettingsStore())
        first.onNameChange("Router")
        first.onTypeChange(MonitorType.TCP)
        first.onTargetChange("192.168.1.1:22")
        first.onIntervalChange(60)
        first.onToggleAdvanced()
        first.onTimeoutChange("5000")
        first.onFailureThresholdChange(2)
        advanceUntilIdle()

        val restored = AddEditMonitorViewModel(savedState, repo, factory(LambdaChecker { success() }), FakeSettingsStore())
        advanceUntilIdle()

        val state = restored.uiState.value
        assertEquals("Router", state.name)
        assertEquals(MonitorType.TCP, state.type)
        assertEquals("192.168.1.1:22", state.target)
        assertEquals(60, state.intervalMinutes)
        assertTrue(state.advancedExpanded)
        assertEquals("5000", state.timeoutText)
        assertEquals(2, state.failureThreshold)
        assertTrue(state.validation.isValid)
        assertEquals(HttpMethod.GET, state.httpMethod)
    }

    @Test
    fun `duplicate target is a warning but still saveable`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success() })
        repo.seed(monitor(target = "https://contoh.id/"))
        val viewModel = AddEditMonitorViewModel(handle(), repo, factory(LambdaChecker { success() }), FakeSettingsStore())

        viewModel.onNameChange("Duplikat")
        viewModel.onTargetChange("contoh.id")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.validation.duplicateWarning)
        assertTrue(state.validation.isValid)
        assertFalse(state.validation.limitReached)
    }

    @Test
    fun `missing monitor in edit mode exposes load failure`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success() })
        val viewModel = AddEditMonitorViewModel(handle(999L), repo, factory(LambdaChecker { success() }), FakeSettingsStore())
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertFalse(state.isLoading)
        assertTrue(state.loadFailed)
    }

    @Test
    fun `new form uses default interval from settings`() = runVmTest {
        val dao = FakeUpWatchDao()
        val checker = LambdaChecker { success() }
        val repo = createRepository(dao, checker)
        val viewModel = AddEditMonitorViewModel(
            handle(),
            repo,
            factory(checker),
            FakeSettingsStore(AppSettings(defaultIntervalMinutes = 60)),
        )
        advanceUntilIdle()

        assertEquals(60, viewModel.uiState.value.intervalMinutes)

        viewModel.onNameChange("Website")
        viewModel.onTargetChange("contoh.id")
        viewModel.save()
        advanceUntilIdle()

        assertEquals(60, dao.getAll().single().intervalMinutes)
    }

    @Test
    fun `explicit interval choice is not overwritten by default setting`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success() })
        val viewModel = AddEditMonitorViewModel(
            handle(),
            repo,
            factory(LambdaChecker { success() }),
            FakeSettingsStore(AppSettings(defaultIntervalMinutes = 60)),
        )

        viewModel.onIntervalChange(30)
        advanceUntilIdle()

        assertEquals(30, viewModel.uiState.value.intervalMinutes)
    }

    @Test
    fun `edit form keeps monitor interval regardless of default setting`() = runVmTest {
        val dao = FakeUpWatchDao()
        val repo = createRepository(dao, LambdaChecker { success() })
        val existing = monitor().copy(intervalMinutes = 180)
        val id = repo.seed(existing)
        val viewModel = AddEditMonitorViewModel(
            handle(id),
            repo,
            factory(LambdaChecker { success() }),
            FakeSettingsStore(AppSettings(defaultIntervalMinutes = 60)),
        )
        advanceUntilIdle()

        assertEquals(180, viewModel.uiState.value.intervalMinutes)
    }
}
