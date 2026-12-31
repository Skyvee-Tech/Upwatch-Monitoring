package com.upwatch.app.domain.model

/**
 * Event transisi status dari StatusEvaluator (PRD §8.4).
 * Dipakai buat buka/tutup insiden dan notifikasi; `None` artinya nggak ada perubahan penting.
 */
sealed interface MonitorEvent {
    data object None : MonitorEvent
    data object WentDown : MonitorEvent
    data class Recovered(val downDurationMs: Long) : MonitorEvent
    data object BecameSlow : MonitorEvent
    data object BackToNormal : MonitorEvent
}
