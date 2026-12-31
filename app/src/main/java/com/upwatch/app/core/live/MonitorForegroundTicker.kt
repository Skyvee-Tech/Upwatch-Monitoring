package com.upwatch.app.core.live

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Ticker foreground untuk monitor berinterval < 15 menit (WorkManager tidak bisa secepat itu).
 * Tiap detik mengecek monitor yang sudah jatuh tempo; berhenti saat aplikasi di background.
 */
class MonitorForegroundTicker(
    private val dueMonitorIds: suspend (nowMillis: Long) -> List<Long>,
    private val checkMonitor: suspend (Long) -> Unit,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
    private val tickMillis: Long = 1_000L,
) {
    private val foreground = MutableStateFlow(false)
    private var started = false

    /** Aman dipanggil ulang (mis. Activity dibuat ulang). */
    fun start() {
        if (started) return
        started = true
        scope.launch {
            foreground.collectLatest { isForeground ->
                if (!isForeground) return@collectLatest
                while (true) {
                    try {
                        dueMonitorIds(now()).forEach { id ->
                            try {
                                checkMonitor(id)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                // Satu monitor gagal tidak menghentikan ticker.
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // DB/jaringan error sesaat; lanjut ke tick berikutnya.
                    }
                    delay(tickMillis)
                }
            }
        }
    }

    fun setForeground(value: Boolean) {
        foreground.value = value
    }
}
