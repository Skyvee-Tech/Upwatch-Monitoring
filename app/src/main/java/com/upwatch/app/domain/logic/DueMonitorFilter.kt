package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.Monitor

/**
 * Aturan jatuh tempo worker (PRD §9.1): monitor aktif dan sudah lewat interval (toleransi 1 menit).
 * Monitor yang belum pernah dicek dianggap jatuh tempo.
 */
fun isMonitorDue(monitor: Monitor, nowMillis: Long): Boolean {
    if (!monitor.isActive) return false
    val elapsed = nowMillis - (monitor.lastCheckedAt ?: 0L)
    return elapsed >= monitor.intervalMinutes * 60_000L - 60_000L
}

/** Saring monitor yang jatuh tempo dengan urutan tetap. */
fun dueMonitors(monitors: List<Monitor>, nowMillis: Long): List<Monitor> =
    monitors.filter { isMonitorDue(it, nowMillis) }
