package com.upwatch.app.domain.logic

import com.upwatch.app.core.network.ConnectivityObserver
import com.upwatch.app.data.remote.CheckerFactory
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes CheckRunner: skip offline, retry maks 3x dengan jeda 3 detik, berhenti di sukses pertama. */
class CheckRunnerTest {

    /** Pengganti ConnectivityObserver asli supaya tes nggak butuh Android. */
    private class FakeConnectivityObserver(var online: Boolean) : ConnectivityObserver {
        override suspend fun isOnline(): Boolean = online
    }

    /** Checker palsu yang mengeluarkan hasil sesuai urutan skrip. */
    private class ScriptedChecker(private val results: MutableList<CheckResult>) : Checker {
        var calls: Int = 0
            private set

        override suspend fun check(monitor: Monitor): CheckResult {
            calls++
            return results.removeAt(0)
        }
    }

    private fun monitor(type: MonitorType = MonitorType.HTTP) = Monitor(
        id = 1L,
        name = "Website klien",
        type = type,
        target = if (type == MonitorType.HTTP) "https://example.com" else "127.0.0.1:8080",
        createdAt = 1L,
    )

    private fun success(timestamp: Long = 3_000L) = CheckResult(
        timestamp = timestamp,
        isSuccess = true,
        statusCode = 200,
        responseTimeMs = 90,
        attempts = 1,
    )

    private fun failure(timestamp: Long, errorType: CheckErrorType) = CheckResult(
        timestamp = timestamp,
        isSuccess = false,
        errorType = errorType,
        errorMessage = "Gagal",
        attempts = 1,
    )

    private fun runner(
        online: Boolean,
        http: Checker,
        tcp: Checker = ScriptedChecker(mutableListOf()),
        delays: MutableList<Long> = mutableListOf(),
    ) = CheckRunner(
        connectivityObserver = FakeConnectivityObserver(online),
        checkerFactory = CheckerFactory(httpChecker = http, tcpChecker = tcp),
        retryDelayMs = 3_000L,
        delayFn = { delays += it },
    )

    @Test
    fun `offline skips check without calling checker or delay`() = runTest {
        val http = ScriptedChecker(mutableListOf())
        val delays = mutableListOf<Long>()

        val outcome = runner(online = false, http = http, delays = delays).run(monitor())

        assertEquals(CheckOutcome.SkippedOffline, outcome)
        assertEquals(0, http.calls)
        assertTrue(delays.isEmpty())
    }

    @Test
    fun `success on first attempt does not retry or delay`() = runTest {
        val http = ScriptedChecker(mutableListOf(success(timestamp = 2_000L)))
        val delays = mutableListOf<Long>()

        val outcome = runner(online = true, http = http, delays = delays).run(monitor())

        assertTrue(outcome is CheckOutcome.Completed)
        val result = (outcome as CheckOutcome.Completed).result
        assertTrue(result.isSuccess)
        assertEquals(1, result.attempts)
        assertEquals(2_000L, result.timestamp)
        assertEquals(1, http.calls)
        assertTrue(delays.isEmpty())
    }

    @Test
    fun `retries until success and stops at first success`() = runTest {
        val http = ScriptedChecker(
            mutableListOf(
                failure(timestamp = 1_000L, errorType = CheckErrorType.TIMEOUT),
                failure(timestamp = 2_000L, errorType = CheckErrorType.DNS),
                success(timestamp = 3_000L),
                success(timestamp = 4_000L),
            ),
        )
        val delays = mutableListOf<Long>()

        val outcome = runner(online = true, http = http, delays = delays).run(monitor())

        val result = (outcome as CheckOutcome.Completed).result
        assertTrue(result.isSuccess)
        assertEquals(3, result.attempts)
        assertEquals(3_000L, result.timestamp)
        assertEquals(3, http.calls)
        assertEquals(listOf(3_000L, 3_000L), delays)
    }

    @Test
    fun `stops after three failed attempts and returns last failure`() = runTest {
        val http = ScriptedChecker(
            mutableListOf(
                failure(timestamp = 1_000L, errorType = CheckErrorType.TIMEOUT),
                failure(timestamp = 2_000L, errorType = CheckErrorType.DNS),
                failure(timestamp = 3_000L, errorType = CheckErrorType.SSL),
                success(timestamp = 4_000L),
            ),
        )
        val delays = mutableListOf<Long>()

        val outcome = runner(online = true, http = http, delays = delays).run(monitor())

        val result = (outcome as CheckOutcome.Completed).result
        assertFalse(result.isSuccess)
        assertEquals(3, result.attempts)
        assertEquals(3_000L, result.timestamp)
        assertEquals(CheckErrorType.SSL, result.errorType)
        assertEquals(3, http.calls)
        assertEquals(listOf(3_000L, 3_000L), delays)
    }

    @Test
    fun `selects tcp checker for tcp monitor`() = runTest {
        val http = ScriptedChecker(mutableListOf(success(timestamp = 1_000L)))
        val tcp = ScriptedChecker(mutableListOf(success(timestamp = 2_000L)))

        val outcome = runner(online = true, http = http, tcp = tcp).run(monitor(type = MonitorType.TCP))

        val result = (outcome as CheckOutcome.Completed).result
        assertEquals(2_000L, result.timestamp)
        assertEquals(0, http.calls)
        assertEquals(1, tcp.calls)
    }
}
