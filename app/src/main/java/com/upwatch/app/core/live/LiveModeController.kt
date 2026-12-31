package com.upwatch.app.core.live

import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.model.AppSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Loop Live mode FR-05: cek semua monitor aktif tiap `liveModeIntervalSec` detik
 * cuma saat app foreground + setting aktif; tanpa foreground service.
 */
class LiveModeController(
    private val settings: Flow<AppSettings>,
    private val checkActiveMonitors: suspend () -> Unit,
    private val scope: CoroutineScope,
) {
    private val foreground = MutableStateFlow(false)
    private val _isLive = MutableStateFlow(false)
    val isLive: StateFlow<Boolean> = _isLive.asStateFlow()
    private var started = false

    /** Mulai mengamati foreground + setting; aman dipanggil ulang (mis. activity dibuat ulang). */
    fun start() {
        if (started) return
        started = true
        scope.launch {
            combine(
                foreground,
                settings.map { it.liveModeEnabled to it.liveModeIntervalSec }.distinctUntilChanged(),
            ) { isForeground, (enabled, intervalSec) ->
                if (isForeground && enabled) intervalSec else 0
            }
                .distinctUntilChanged()
                .collectLatest { intervalSec ->
                    if (intervalSec <= 0) {
                        _isLive.value = false
                        return@collectLatest
                    }
                    _isLive.value = true
                    while (true) {
                        try {
                            checkActiveMonitors()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Satu putaran gagal (DB/jaringan) nggak boleh mematikan loop.
                        }
                        delay(intervalSec * 1_000L)
                    }
                }
        }
    }

    /** Dipanggil Activity di onStart/onStop supaya loop berhenti di background. */
    fun setForeground(value: Boolean) {
        foreground.value = value
    }
}

/** Cek semua monitor aktif (maks. 4 paralel) buat Live mode; satu gagal nggak menghentikan lainnya. */
suspend fun checkActiveMonitors(repository: MonitorRepository) {
    val activeIds = repository.observeMonitors().first()
        .filter { it.isActive }
        .map { it.id }
    if (activeIds.isEmpty()) return
    coroutineScope {
        val semaphore = Semaphore(MAX_PARALLEL_CHECKS)
        activeIds.map { id ->
            async {
                semaphore.withPermit {
                    try {
                        repository.checkMonitor(id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Gagal satu monitor (target aneh) tidak menghentikan monitor lain.
                    }
                }
            }
        }.awaitAll()
    }
}

private const val MAX_PARALLEL_CHECKS = 4
