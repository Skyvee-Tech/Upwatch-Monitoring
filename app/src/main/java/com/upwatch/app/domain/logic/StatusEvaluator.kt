package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorEvent
import com.upwatch.app.domain.model.MonitorStatus

/** Hasil evaluasi: monitor yang sudah di-update plus event transisi buat notifikasi/insiden. */
data class StatusEvaluation(
    val monitor: Monitor,
    val event: MonitorEvent,
)

/**
 * Mesin status murni (tanpa Android/IO) persis PRD §8.4.
 * Menerima monitor saat ini + hasil check baru, lalu mengembalikan monitor baru + event.
 */
object StatusEvaluator {

    fun evaluate(monitor: Monitor, result: CheckResult): StatusEvaluation {
        val newFailures: Int
        val newStatus: MonitorStatus

        if (result.isSuccess) {
            // Sukses selalu mereset hitungan gagal beruntun; lambat dikit = DEGRADED, bukan DOWN.
            newFailures = 0
            newStatus = if ((result.responseTimeMs ?: 0) > monitor.slowThresholdMs) {
                MonitorStatus.DEGRADED
            } else {
                MonitorStatus.UP
            }
        } else {
            newFailures = monitor.consecutiveFailures + 1
            // Belum sampai ambang: status lama dipertahankan supaya gangguan sesaat nggak bikin DOWN.
            newStatus = if (newFailures >= monitor.failureThreshold) {
                MonitorStatus.DOWN
            } else {
                monitor.currentStatus
            }
        }

        val event = resolveEvent(monitor, newStatus, result.timestamp)

        val updated = monitor.copy(
            currentStatus = newStatus,
            consecutiveFailures = newFailures,
            lastCheckedAt = result.timestamp,
            lastResponseTimeMs = result.responseTimeMs,
            // Cuma stempel ulang kalau statusnya benar-benar berubah.
            lastStatusChangeAt = if (newStatus != monitor.currentStatus) {
                result.timestamp
            } else {
                monitor.lastStatusChangeAt
            },
        )
        return StatusEvaluation(monitor = updated, event = event)
    }

    private fun resolveEvent(
        monitor: Monitor,
        newStatus: MonitorStatus,
        timestamp: Long,
    ): MonitorEvent {
        val oldStatus = monitor.currentStatus
        if (newStatus == oldStatus) return MonitorEvent.None

        return when {
            newStatus == MonitorStatus.DOWN -> MonitorEvent.WentDown
            oldStatus == MonitorStatus.DOWN -> {
                val downStart = monitor.lastStatusChangeAt ?: timestamp
                // Jam perangkat bisa mundur; durasi negatif dijepit jadi 0.
                val duration = (timestamp - downStart).coerceAtLeast(0L)
                MonitorEvent.Recovered(downDurationMs = duration)
            }
            // UNKNOWN -> UP/DEGRADED bukan berita penting buat user.
            oldStatus == MonitorStatus.UNKNOWN -> MonitorEvent.None
            newStatus == MonitorStatus.DEGRADED -> MonitorEvent.BecameSlow
            else -> MonitorEvent.BackToNormal
        }
    }
}
