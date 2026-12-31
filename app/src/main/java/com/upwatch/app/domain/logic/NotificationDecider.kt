package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.MonitorEvent
import com.upwatch.app.domain.model.NotificationSettings

/** Aksi notifikasi untuk satu event monitor. */
sealed interface NotificationAction {
    data object None : NotificationAction
    data object NotifyDown : NotificationAction
    data class NotifyRecovered(val downDurationMs: Long) : NotificationAction
    data object NotifySlow : NotificationAction
    data object NotifyBackToNormal : NotificationAction

    /** Bersihkan notif lama monitor tanpa menampilkan yang baru. */
    data object Cancel : NotificationAction
}

/**
 * Petakan event transisi + setting jadi aksi notifikasi.
 * Event yang dinotifikasi mati tetap di-Cancel supaya notif lama tidak nyangkut.
 */
object NotificationDecider {
    fun decide(event: MonitorEvent, settings: NotificationSettings): NotificationAction = when (event) {
        MonitorEvent.None -> NotificationAction.None
        MonitorEvent.WentDown ->
            if (settings.notifyOnDown) NotificationAction.NotifyDown else NotificationAction.Cancel
        is MonitorEvent.Recovered ->
            if (settings.notifyOnRecovery) NotificationAction.NotifyRecovered(event.downDurationMs)
            else NotificationAction.Cancel
        MonitorEvent.BecameSlow ->
            if (settings.notifyOnSlow) NotificationAction.NotifySlow else NotificationAction.Cancel
        MonitorEvent.BackToNormal ->
            if (settings.notifyOnSlow) NotificationAction.NotifyBackToNormal else NotificationAction.Cancel
    }
}
