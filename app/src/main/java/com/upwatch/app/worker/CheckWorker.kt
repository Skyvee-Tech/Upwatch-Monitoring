package com.upwatch.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.repository.CheckRunResult
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.domain.logic.RetentionPolicy
import com.upwatch.app.domain.logic.dueMonitors
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Worker background PRD §9.1: cek monitor jatuh tempo (maks. 4 paralel), kirim notifikasi,
 * dan sekali sehari bersihkan data lama. Selalu `Result.success()` supaya satu kegagalan tidak retry terus.
 */
@HiltWorker
class CheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: MonitorRepository,
    private val settingsStore: SettingsStore,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        try {
            checkDueMonitors()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // DB/jaringan gagal total: jadwal berikutnya yang mencoba lagi.
        }
        try {
            cleanupRetention()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Cleanup bukan alasan menggagalkan pengecekan.
        }
        return Result.success()
    }

    private suspend fun checkDueMonitors() {
        val due = dueMonitors(repository.observeMonitors().first(), System.currentTimeMillis())
        if (due.isEmpty()) return
        coroutineScope {
            val semaphore = Semaphore(MAX_CONCURRENT_CHECKS)
            due.map { monitor ->
                async {
                    semaphore.withPermit {
                        try {
                            // Repository sudah menyimpan feed alert dan mengirim ke semua saluran.
                            repository.checkMonitor(monitor.id)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Satu monitor gagal (mis. target aneh) tidak menghentikan monitor lain.
                        }
                    }
                }
            }.awaitAll()
        }
    }

    private suspend fun cleanupRetention() {
        val settings = settingsStore.settings.first()
        val now = System.currentTimeMillis()
        if (!RetentionPolicy.isCleanupDue(settings.lastCleanupAt, now)) return
        repository.cleanupOldData(RetentionPolicy.cutoffMillis(now, settings.retentionDays))
        settingsStore.markCleanupDone(now)
    }

    companion object {
        const val MAX_CONCURRENT_CHECKS = 4
    }
}
