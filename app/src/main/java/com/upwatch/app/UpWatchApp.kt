package com.upwatch.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.data.repository.MonitorRepository
import com.upwatch.app.notifications.MonitorNotifier
import com.upwatch.app.worker.WorkScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Application class UpWatch: titik masuk Hilt, pembuat channel notifikasi,
 * dan penjadwal WorkManager (idempotent, aman dipanggil tiap proses start).
 */
@HiltAndroidApp
class UpWatchApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var monitorRepository: MonitorRepository

    @Inject
    lateinit var settingsStore: SettingsStore

    // WorkManager pakai factory Hilt supaya CheckWorker bisa @Inject dependency.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Channel dasar dibuat sinkron; preferensi bypass DND diterapkan setelah DataStore terbaca.
        MonitorNotifier.syncChannels(this, bypassDnd = false)
        WorkScheduler.schedule(this)
        // Seed 3 grup default sekali saat tabel masih kosong (idempotent).
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching { monitorRepository.ensureDefaultGroups() }
            runCatching {
                val settings = settingsStore.settings.first()
                MonitorNotifier.syncChannels(this@UpWatchApp, settings.bypassDnd)
            }
        }
    }
}
