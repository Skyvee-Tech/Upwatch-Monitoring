package com.upwatch.app.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.upwatch.app.MainActivity
import com.upwatch.app.R
import com.upwatch.app.core.util.formatClockTime
import com.upwatch.app.core.util.formatMs
import com.upwatch.app.data.prefs.SettingsStore
import com.upwatch.app.domain.logic.AlertContent
import com.upwatch.app.domain.logic.NotificationAction
import com.upwatch.app.domain.logic.NotificationDecider
import com.upwatch.app.domain.logic.incidentDuration
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/**
 * Kirim notifikasi per monitor sesuai event + setting (PRD §9.2).
 * ID tetap per monitor supaya update menggantikan notifikasi lama, bukan menumpuk.
 */
@Singleton
class MonitorNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsStore: SettingsStore,
) {
    private val manager = NotificationManagerCompat.from(context)

    suspend fun notifyCheckOutcome(monitor: Monitor, result: CheckResult, event: MonitorEvent) {
        val settings = settingsStore.settings.first().notificationSettings
        val action = NotificationDecider.decide(event, settings)
        if (action == NotificationAction.None) return
        // Izin dicabut / notifikasi dimatikan: jangan crash, biarkan dashboard yang kasih banner.
        if (!manager.areNotificationsEnabled()) return

        when (action) {
            NotificationAction.None -> Unit
            NotificationAction.NotifyDown -> showDown(monitor, result)
            is NotificationAction.NotifyRecovered -> showRecovered(monitor, action.downDurationMs)
            NotificationAction.NotifySlow -> showSlow(monitor, result)
            // Notif lambat cukup hilang saat kembali normal; PRD nggak minta notif tambahan.
            NotificationAction.NotifyBackToNormal -> cancelForMonitor(monitor.id)
            NotificationAction.Cancel -> cancelForMonitor(monitor.id)
        }
    }

    /** Notifikasi peringatan sertifikat SSL (channel importance DEFAULT, PRD §9.4). */
    fun notifySsl(monitor: Monitor, content: AlertContent) {
        if (!manager.areNotificationsEnabled()) return
        val notification = baseBuilder(monitor, CHANNEL_SSL)
            .setContentTitle("${monitor.name}: ${content.title}")
            .setContentText(content.message)
            .setAutoCancel(true)
            .build()
        post(notificationId(monitor.id) + SSL_ID_OFFSET, notification)
    }

    private fun showDown(monitor: Monitor, result: CheckResult) {
        val notification = baseBuilder(monitor, CHANNEL_DOWN)
            .setContentTitle(context.getString(R.string.notification_down_title, monitor.name))
            .setContentText(
                context.getString(
                    R.string.notification_down_body,
                    reasonText(result),
                    formatClockTime(result.timestamp),
                ),
            )
            .setGroup(GROUP_KEY)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .build()
        post(notificationId(monitor.id), notification)
        updateDownSummary()
    }

    private fun showRecovered(monitor: Monitor, downDurationMs: Long) {
        manager.cancel(notificationId(monitor.id))
        val notification = baseBuilder(monitor, CHANNEL_RECOVERED)
            .setContentTitle(context.getString(R.string.notification_recovered_title, monitor.name))
            .setContentText(
                context.getString(
                    R.string.notification_recovered_body,
                    formatDownDuration(downDurationMs),
                ),
            )
            .build()
        post(notificationId(monitor.id), notification)
        updateDownSummary()
    }

    private fun showSlow(monitor: Monitor, result: CheckResult) {
        val notification = baseBuilder(monitor, CHANNEL_RECOVERED)
            .setContentTitle(context.getString(R.string.notification_slow_title, monitor.name))
            .setContentText(
                context.getString(
                    R.string.notification_slow_body,
                    formatMs(result.responseTimeMs),
                    formatMs(monitor.slowThresholdMs),
                ),
            )
            .build()
        post(notificationId(monitor.id), notification)
    }

    private fun cancelForMonitor(monitorId: Long) {
        manager.cancel(notificationId(monitorId))
        updateDownSummary()
    }

    /** Izin sudah dicek lewat `areNotificationsEnabled`; try/catch jaga kalau dicabut di sela-sela. */
    private fun post(id: Int, notification: Notification) {
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // Izin dicabut tepat sebelum notify: abaikan, dashboard menampilkan banner.
        }
    }

    /** Group + summary hanya saat ada 2+ monitor down sekaligus (PRD §9.2). */
    private fun updateDownSummary() {
        val activeDown = manager.activeNotifications.count { status ->
            status.notification.group == GROUP_KEY &&
                status.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0
        }
        if (activeDown < 2) {
            manager.cancel(SUMMARY_NOTIFICATION_ID)
            return
        }
        val summary = NotificationCompat.Builder(context, CHANNEL_DOWN)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_down_summary_title, activeDown))
            .setContentText(context.getString(R.string.notification_down_summary_body))
            .setGroup(GROUP_KEY)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent())
            .build()
        post(SUMMARY_NOTIFICATION_ID, summary)
    }

    private fun baseBuilder(monitor: Monitor, channelId: String): NotificationCompat.Builder =
        NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(detailPendingIntent(monitor.id))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)

    private fun detailPendingIntent(monitorId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_MONITOR_ID, monitorId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            notificationId(monitorId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            SUMMARY_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun reasonText(result: CheckResult): String {
        val base = context.getString(
            when (result.errorType) {
                CheckErrorType.TIMEOUT -> R.string.reason_timeout
                CheckErrorType.DNS -> R.string.reason_dns
                CheckErrorType.CONNECTION -> R.string.reason_connection
                CheckErrorType.SSL -> R.string.reason_ssl
                CheckErrorType.HTTP_STATUS -> R.string.reason_http_status
                CheckErrorType.KEYWORD -> R.string.reason_keyword
                CheckErrorType.UNKNOWN, null -> R.string.reason_unknown
            },
        )
        // Kode status bikin penyebab HTTP lebih konkret, mis. "Status HTTP 500".
        return if (result.errorType == CheckErrorType.HTTP_STATUS && result.statusCode != null) {
            "$base ${result.statusCode}"
        } else {
            base
        }
    }

    private fun formatDownDuration(durationMs: Long): String {
        val parts = incidentDuration(startedAt = 0L, endedAt = durationMs, nowMillis = durationMs)
        return when {
            parts.days > 0 -> context.getString(
                R.string.notification_duration_days_hours,
                parts.days,
                parts.hours,
            )
            parts.hours > 0 -> context.getString(
                R.string.notification_duration_hours_minutes,
                parts.hours,
                parts.minutes,
            )
            parts.minutes > 0 -> context.getString(R.string.notification_duration_minutes, parts.minutes)
            else -> context.getString(R.string.notification_duration_seconds, parts.seconds)
        }
    }

    companion object {
        // ID berversi: Android mengunci importance/sound channel lama setelah dibuat.
        const val CHANNEL_DOWN = "monitor_down_v2"
        const val CHANNEL_RECOVERED = "monitor_recovered_v2"
        const val CHANNEL_SSL = "monitor_ssl_v2"
        private val LEGACY_CHANNELS = listOf("monitor_down", "monitor_recovered", "monitor_ssl")
        const val EXTRA_MONITOR_ID = "monitorId"
        private const val SSL_ID_OFFSET = 1_000_000
        private const val GROUP_KEY = "monitor_down_group"
        private const val SUMMARY_NOTIFICATION_ID = -1

        /** ID notifikasi stabil per monitor; summary pakai ID negatif supaya tidak tabrakan. */
        fun notificationId(monitorId: Long): Int = (monitorId and 0x7FFFFFFF).toInt()

        fun areNotificationsEnabled(context: Context): Boolean =
            NotificationManagerCompat.from(context).areNotificationsEnabled()

        /** Apakah user memberi izin "Akses Jangan Ganggu" ke UpWatch. */
        fun hasDndPolicyAccess(context: Context): Boolean =
            context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true

        /**
         * Buat/perbarui tiga channel HIGH dengan suara kustom dan bypass DND opsional,
         * lalu hapus channel lama supaya tidak muncul ganda di pengaturan sistem.
         * Idempotent; dipanggil dari Application dan setelah toggle Jangan Ganggu berubah.
         */
        fun syncChannels(context: Context, bypassDnd: Boolean) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val sound = "android.resource://${context.packageName}/${R.raw.upwatch_notify}".toUri()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val allowBypass = bypassDnd && hasDndPolicyAccess(context)
            fun channel(id: String, name: String, description: String) =
                NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
                    this.description = description
                    setSound(sound, attrs)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 250L, 150L, 250L)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(allowBypass)
                }
            manager.createNotificationChannels(
                listOf(
                    channel(
                        CHANNEL_DOWN,
                        context.getString(R.string.notification_channel_down_name),
                        context.getString(R.string.notification_channel_down_description),
                    ),
                    channel(
                        CHANNEL_RECOVERED,
                        context.getString(R.string.notification_channel_recovered_name),
                        context.getString(R.string.notification_channel_recovered_description),
                    ),
                    channel(CHANNEL_SSL, "Peringatan SSL", "Sertifikat SSL hampir atau sudah kedaluwarsa"),
                ),
            )
            LEGACY_CHANNELS.forEach { manager.deleteNotificationChannel(it) }
        }
    }
}
