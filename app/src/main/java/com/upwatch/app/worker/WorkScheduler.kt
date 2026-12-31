package com.upwatch.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Jadwal cek berkala PRD §9.1: tiap 15 menit, hanya saat online, unique `check_all` dengan policy KEEP. */
object WorkScheduler {
    const val CHECK_ALL_WORK_NAME = "check_all"
    private const val INTERVAL_MINUTES = 15L

    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<CheckWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        // KEEP: pemanggilan ulang di onCreate tidak me-reset jadwal yang sudah ada.
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            CHECK_ALL_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
