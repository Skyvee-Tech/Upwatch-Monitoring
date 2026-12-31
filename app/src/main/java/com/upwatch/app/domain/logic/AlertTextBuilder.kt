package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.AlertType
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorEvent
import java.util.Locale
import kotlin.math.roundToInt

/** Teks siap tampil untuk satu AlertEvent baru. */
data class AlertContent(
    val type: AlertType,
    val title: String,
    val message: String,
)

/** Perakit teks feed Notifikasi (PRD §9.4); murni supaya bisa dites di JVM. */
object AlertTextBuilder {

    fun fromMonitorEvent(result: CheckResult, event: MonitorEvent): AlertContent? = when (event) {
        MonitorEvent.None -> null
        MonitorEvent.WentDown -> AlertContent(
            type = AlertType.DOWN,
            title = "Down",
            message = "${errorLabel(result)} · Tidak merespons",
        )
        is MonitorEvent.Recovered -> AlertContent(
            type = AlertType.RECOVERED,
            title = "Pulih",
            message = "Kembali normal setelah ${shortDuration(event.downDurationMs)}",
        )
        MonitorEvent.BecameSlow -> AlertContent(
            type = AlertType.SLOW,
            title = "Lambat",
            message = "Respons ${formatLatency(result.responseTimeMs)}",
        )
        MonitorEvent.BackToNormal -> AlertContent(
            type = AlertType.BACK_TO_NORMAL,
            title = "Kembali Normal",
            message = "Respons kembali di bawah ambang lambat",
        )
    }

    fun sslAlert(daysLeft: Int?, issuer: String?, warnDays: Int): AlertContent? {
        if (daysLeft == null) return null
        val issuerText = issuer?.takeIf { it.isNotBlank() } ?: "Penerbit tidak diketahui"
        return when {
            daysLeft < 0 -> AlertContent(
                type = AlertType.SSL_EXPIRED,
                title = "Sertifikat SSL kedaluwarsa",
                message = "Sudah lewat · $issuerText",
            )
            daysLeft <= warnDays -> AlertContent(
                type = AlertType.SSL_EXPIRING,
                title = "SSL akan kedaluwarsa",
                message = "Sisa $daysLeft hari · $issuerText",
            )
            else -> null
        }
    }

    fun errorLabel(result: CheckResult): String = when (result.errorType) {
        CheckErrorType.TIMEOUT -> "Timeout"
        CheckErrorType.DNS -> "DNS gagal"
        CheckErrorType.CONNECTION -> "Koneksi gagal"
        CheckErrorType.SSL -> "Sertifikat SSL tidak valid"
        CheckErrorType.HTTP_STATUS -> "HTTP ${result.statusCode ?: "?"}"
        CheckErrorType.KEYWORD -> "Keyword tidak ditemukan"
        CheckErrorType.UNKNOWN, null -> "Tidak diketahui"
    }

    fun formatLatency(ms: Int?): String {
        if (ms == null) return "—"
        return if (ms >= 1_000) String.format(Locale.forLanguageTag("id-ID"), "%.1f s", ms / 1_000.0)
        else "$ms ms"
    }

    /** Durasi ringkas ala feed: "38 mnt", "2 j 5 mnt", "45 dtk". */
    fun shortDuration(durationMs: Long): String {
        val totalMinutes = (durationMs / 60_000L).coerceAtLeast(0L)
        return when {
            totalMinutes >= 60 -> "${totalMinutes / 60} j ${totalMinutes % 60} mnt"
            totalMinutes >= 1 -> "$totalMinutes mnt"
            else -> "${(durationMs / 1_000L).coerceAtLeast(1L)} dtk"
        }
    }
}
