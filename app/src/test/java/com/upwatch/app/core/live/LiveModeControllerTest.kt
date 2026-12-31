package com.upwatch.app.core.live

import com.upwatch.app.domain.model.AppSettings
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorType
import com.upwatch.app.testing.FakeUpWatchDao
import com.upwatch.app.testing.LambdaChecker
import com.upwatch.app.testing.createRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes LiveModeController FR-05: hanya hidup saat foreground + setting aktif, interval 30/60 dtk, berhenti saat background. */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveModeControllerTest {

    private fun TestScope.controller(
        settings: MutableStateFlow<AppSettings>,
        onCheck: suspend () -> Unit,
    ): LiveModeController = LiveModeController(
        settings = settings,
        checkActiveMonitors = onCheck,
        scope = backgroundScope,
    ).also { it.start() }

    @Test
    fun `stays idle until foreground and live mode enabled`() = runTest {
        var checks = 0
        val settings = MutableStateFlow(AppSettings(liveModeEnabled = false))
        val controller = controller(settings) { checks++ }

        advanceTimeBy(120_000L)
        runCurrent()
        assertFalse(controller.isLive.value)
        assertEquals(0, checks)

        // Live mode aktif tapi app belum foreground: loop belum boleh jalan.
        settings.value = AppSettings(liveModeEnabled = true)
        runCurrent()
        assertFalse(controller.isLive.value)
        assertEquals(0, checks)

        controller.setForeground(true)
        runCurrent()
        assertTrue(controller.isLive.value)
        assertEquals(1, checks)
    }

    @Test
    fun `checks immediately then repeats every 30 seconds`() = runTest {
        var checks = 0
        val settings = MutableStateFlow(AppSettings(liveModeEnabled = true, liveModeIntervalSec = 30))
        val controller = controller(settings) { checks++ }

        controller.setForeground(true)
        runCurrent()
        assertTrue(controller.isLive.value)
        assertEquals(1, checks)

        advanceTimeBy(29_999L)
        runCurrent()
        assertEquals(1, checks)

        advanceTimeBy(1L)
        runCurrent()
        assertEquals(2, checks)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(3, checks)
    }

    @Test
    fun `uses 60 second interval when configured`() = runTest {
        var checks = 0
        val settings = MutableStateFlow(AppSettings(liveModeEnabled = true, liveModeIntervalSec = 60))
        val controller = controller(settings) { checks++ }

        controller.setForeground(true)
        runCurrent()
        assertEquals(1, checks)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(1, checks)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(2, checks)
    }

    @Test
    fun `stops when app goes to background and resumes on foreground`() = runTest {
        var checks = 0
        val settings = MutableStateFlow(AppSettings(liveModeEnabled = true, liveModeIntervalSec = 30))
        val controller = controller(settings) { checks++ }

        controller.setForeground(true)
        runCurrent()
        assertEquals(1, checks)

        advanceTimeBy(10_000L)
        runCurrent()
        controller.setForeground(false)
        runCurrent()
        assertFalse(controller.isLive.value)

        advanceTimeBy(120_000L)
        runCurrent()
        assertEquals(1, checks)

        controller.setForeground(true)
        runCurrent()
        assertTrue(controller.isLive.value)
        assertEquals(2, checks)
    }

    @Test
    fun `toggling live mode off stops loop and toggling on restarts`() = runTest {
        var checks = 0
        val settings = MutableStateFlow(AppSettings(liveModeEnabled = true, liveModeIntervalSec = 30))
        val controller = controller(settings) { checks++ }

        controller.setForeground(true)
        runCurrent()
        assertEquals(1, checks)

        settings.value = settings.value.copy(liveModeEnabled = false)
        runCurrent()
        assertFalse(controller.isLive.value)
        advanceTimeBy(90_000L)
        runCurrent()
        assertEquals(1, checks)

        settings.value = settings.value.copy(liveModeEnabled = true)
        runCurrent()
        assertTrue(controller.isLive.value)
        assertEquals(2, checks)
    }

    @Test
    fun `unrelated setting change does not restart the loop`() = runTest {
        var checks = 0
        val settings = MutableStateFlow(AppSettings(liveModeEnabled = true, liveModeIntervalSec = 30))
        val controller = controller(settings) { checks++ }

        controller.setForeground(true)
        runCurrent()
        assertEquals(1, checks)

        settings.value = settings.value.copy(notifyOnDown = false, themeMode = com.upwatch.app.domain.model.ThemeMode.LIGHT)
        runCurrent()
        assertEquals(1, checks)
        assertTrue(controller.isLive.value)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(2, checks)
    }

    @Test
    fun `changing interval while live applies the new interval`() = runTest {
        var checks = 0
        val settings = MutableStateFlow(AppSettings(liveModeEnabled = true, liveModeIntervalSec = 30))
        val controller = controller(settings) { checks++ }

        controller.setForeground(true)
        runCurrent()
        assertEquals(1, checks)

        settings.value = settings.value.copy(liveModeIntervalSec = 60)
        runCurrent()
        // collectLatest memulai ulang loop dengan interval baru (satu check langsung).
        val checksAfterChange = checks
        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(checksAfterChange, checks)
        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(checksAfterChange + 1, checks)
    }

    @Test
    fun `check failure does not stop the loop`() = runTest {
        var attempts = 0
        val settings = MutableStateFlow(AppSettings(liveModeEnabled = true, liveModeIntervalSec = 30))
        val controller = controller(settings) {
            attempts++
            if (attempts == 1) error("jaringan putus")
        }

        controller.setForeground(true)
        runCurrent()
        assertEquals(1, attempts)
        assertTrue(controller.isLive.value)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(2, attempts)
        assertTrue(controller.isLive.value)
    }

    @Test
    fun `checkActiveMonitors checks only active monitors with at most four in parallel`() = runTest {
        val dao = FakeUpWatchDao()
        var running = 0
        var maxRunning = 0
        val checker = LambdaChecker {
            running++
            if (running > maxRunning) maxRunning = running
            try {
                delay(100L)
                com.upwatch.app.domain.model.CheckResult(
                    timestamp = 1_000L,
                    isSuccess = true,
                    statusCode = 200,
                    responseTimeMs = 10,
                )
            } finally {
                running--
            }
        }
        val repo = createRepository(dao, checker)
        repeat(9) { index ->
            repo.addMonitor(
                Monitor(
                    name = "Aktif $index",
                    type = MonitorType.HTTP,
                    target = "https://aktif$index.id",
                    isActive = true,
                ),
            )
        }
        repo.addMonitor(
            Monitor(
                name = "Dijeda",
                type = MonitorType.HTTP,
                target = "https://dijeda.id",
                isActive = false,
            ),
        )

        checkActiveMonitors(repo)

        assertEquals(9, checker.calls)
        assertEquals(4, maxRunning)
        assertEquals(10, dao.monitorCount())
    }
}
