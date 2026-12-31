package com.upwatch.app.domain.logic

import com.upwatch.app.core.network.ConnectivityObserver
import com.upwatch.app.data.remote.CheckerFactory
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import kotlinx.coroutines.delay

/** Hasil satu run CheckRunner: check selesai dengan satu CheckResult, atau di-skip karena offline. */
sealed interface CheckOutcome {
    data class Completed(val result: CheckResult) : CheckOutcome
    data object SkippedOffline : CheckOutcome
}

/**
 * Menjalankan satu check penuh untuk satu monitor sesuai PRD §8.1:
 * skip kalau offline, coba maksimal 3x dengan jeda 3 detik, berhenti di sukses pertama.
 */
class CheckRunner(
    private val connectivityObserver: ConnectivityObserver,
    private val checkerFactory: CheckerFactory,
    private val retryDelayMs: Long = DEFAULT_RETRY_DELAY_MS,
    private val delayFn: suspend (Long) -> Unit = { delay(it) },
) {
    suspend fun run(monitor: Monitor): CheckOutcome {
        // Offline: batal tanpa rekaman, biar nggak ada DOWN palsu (FR-03 & §8.1).
        if (!connectivityObserver.isOnline()) return CheckOutcome.SkippedOffline

        val checker = checkerFactory.create(monitor.type)
        var attempts = 0
        var lastResult: CheckResult? = null

        while (attempts < MAX_ATTEMPTS) {
            attempts++
            val result = checker.check(monitor)
            lastResult = result
            if (result.isSuccess) break
            // Jeda cuma di antara percobaan; percobaan terakhir nggak perlu nunggu.
            if (attempts < MAX_ATTEMPTS) delayFn(retryDelayMs)
        }

        return CheckOutcome.Completed(
            result = checkNotNull(lastResult).copy(attempts = attempts),
        )
    }

    companion object {
        const val MAX_ATTEMPTS = 3
        const val DEFAULT_RETRY_DELAY_MS = 3_000L
    }
}
