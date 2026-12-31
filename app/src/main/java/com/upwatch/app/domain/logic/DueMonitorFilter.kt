package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.Monitor

/** Interval minimum WorkManager untuk periodic work; di bawah ini perlu ticker foreground. */
const val WORKER_MIN_INTERVAL_SECONDS = 900

/** Toleransi worker 1 menit, tetapi tidak boleh melebihi interval monitor itu sendiri. */
private fun workerToleranceMillis(intervalMillis: Long): Long = minOf(60_000L, intervalMillis)

/**
 * Aturan jatuh tempo worker (PRD §9.1): monitor aktif dan sudah lewat interval (toleransi 1 menit,
 * dibatasi interval untuk monitor berdetik). Monitor yang belum pernah dicek dianggap jatuh tempo.
 */
fun isMonitorDue(monitor: Monitor, nowMillis: Long): Boolean {
    if (!monitor.isActive) return false
    val intervalMillis = monitor.intervalSeconds.coerceAtLeast(1) * 1_000L
    val elapsed = nowMillis - (monitor.lastCheckedAt ?: 0L)
    return elapsed >= intervalMillis - workerToleranceMillis(intervalMillis)
}

/** Saring monitor yang jatuh tempo dengan urutan tetap. */
fun dueMonitors(monitors: List<Monitor>, nowMillis: Long): List<Monitor> =
    monitors.filter { isMonitorDue(it, nowMillis) }

/**
 * Monitor yang jatuh tempo untuk ticker foreground: hanya interval < 15 menit (sisanya diurus
 * WorkManager) dan tanpa toleransi longgar supaya interval 1 detik benar-benar dicek tiap detik.
 */
fun foregroundDueMonitors(monitors: List<Monitor>, nowMillis: Long): List<Monitor> =
    monitors.filter { monitor ->
        monitor.isActive &&
            monitor.intervalSeconds in 1 until WORKER_MIN_INTERVAL_SECONDS &&
            nowMillis - (monitor.lastCheckedAt ?: 0L) >= monitor.intervalSeconds * 1_000L
    }
