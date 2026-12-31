package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.AlertEvent
import com.upwatch.app.domain.model.AlertType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Kelompok tampilan feed Notifikasi: "Hari ini" dan "Sebelumnya" (PRD §9.4). */
data class AlertGroup(
    val title: String,
    val alerts: List<AlertEvent>,
)

/** Pengelompokan + label tanggal feed Notifikasi; murni supaya bisa dites di JVM. */
object AlertGrouping {
    const val TODAY_TITLE = "Hari ini"
    const val EARLIER_TITLE = "Sebelumnya"
    private val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")
    private val DateLabelFormatter = DateTimeFormatter.ofPattern("d MMM", IndonesianLocale)

    /** Urutan input dipertahankan (DAO sudah mengurutkan terbaru dulu). */
    fun group(
        alerts: List<AlertEvent>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<AlertGroup> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val (todayAlerts, earlier) = alerts.partition {
            Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate() == today
        }
        return buildList {
            if (todayAlerts.isNotEmpty()) add(AlertGroup(TODAY_TITLE, todayAlerts))
            if (earlier.isNotEmpty()) add(AlertGroup(EARLIER_TITLE, earlier))
        }
    }

    /** "3 peringatan" atau "2 pemulihan" (jika semua item adalah event pulih). */
    fun sectionSummary(alerts: List<AlertEvent>): String {
        val allRecovered = alerts.isNotEmpty() && alerts.all { it.type == AlertType.RECOVERED }
        return if (allRecovered) "${alerts.size} pemulihan" else "${alerts.size} peringatan"
    }

    /** Label tanggal untuk item "Sebelumnya": "Kemarin" atau "26 Des". */
    fun dateLabel(
        timestampMillis: Long,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String {
        val nowDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val date = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate()
        return if (date == nowDate.minusDays(1)) "Kemarin" else date.format(DateLabelFormatter)
    }
}
