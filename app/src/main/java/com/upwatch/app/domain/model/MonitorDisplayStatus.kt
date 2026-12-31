package com.upwatch.app.domain.model

/** Status monitor untuk UI: status tersimpan + PAUSED turunan saat `isActive == false` (PRD §8.5). */
enum class MonitorDisplayStatus { UNKNOWN, UP, DEGRADED, DOWN, PAUSED }

fun Monitor.displayStatus(): MonitorDisplayStatus = if (!isActive) {
    MonitorDisplayStatus.PAUSED
} else {
    when (currentStatus) {
        MonitorStatus.UNKNOWN -> MonitorDisplayStatus.UNKNOWN
        MonitorStatus.UP -> MonitorDisplayStatus.UP
        MonitorStatus.DEGRADED -> MonitorDisplayStatus.DEGRADED
        MonitorStatus.DOWN -> MonitorDisplayStatus.DOWN
    }
}
