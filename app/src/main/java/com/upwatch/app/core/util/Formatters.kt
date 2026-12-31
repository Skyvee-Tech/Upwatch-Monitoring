package com.upwatch.app.core.util

import com.upwatch.app.domain.model.MonitorType
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Placeholder angka kalau data belum ada (PRD §11: tampilkan "—"). */
const val NO_DATA_TEXT = "—"

private val IndonesianLocale: Locale = Locale.forLanguageTag("id-ID")
private const val JUST_NOW_THRESHOLD_MS = 10_000L

// Formatter waktu buat sumbu/tooltip chart & timeline insiden; zona ikut perangkat (PRD §12).
private val ClockFormatter = DateTimeFormatter.ofPattern("HH.mm", IndonesianLocale)
private val ClockSecondsFormatter = DateTimeFormatter.ofPattern("HH.mm.ss", IndonesianLocale)
private val ShortDateFormatter = DateTimeFormatter.ofPattern("dd/MM", IndonesianLocale)
private val DateTimeShortFormatter = DateTimeFormatter.ofPattern("dd MMM HH.mm", IndonesianLocale)

/** Jam:menit gaya Indonesia, mis. "14.05". */
fun formatClockTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(ClockFormatter)

/** Jam:menit:detik, dipakai tooltip uptime rentang 1 jam yang bucket-nya cuma 40 detik. */
fun formatClockTimeSeconds(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(ClockSecondsFormatter)

/** Tanggal pendek buat sumbu chart, mis. "16/12". */
fun formatShortDate(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(ShortDateFormatter)

/** Tanggal + jam, mis. "16 Des 14.05". */
fun formatDateTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).format(DateTimeShortFormatter)

/** Hasil pembulatan waktu relatif; teks akhirnya dirakit di UI pakai string resource. */
sealed interface RelativeTime {
    data object JustNow : RelativeTime
    data class Seconds(val value: Long) : RelativeTime
    data class Minutes(val value: Long) : RelativeTime
    data class Hours(val value: Long) : RelativeTime
    data class Days(val value: Long) : RelativeTime
}

/** Persen gaya Indonesia dengan 2 desimal (mis. "99,87%"); null jadi "—". */
fun formatPercent(value: Double?): String =
    if (value == null) NO_DATA_TEXT else String.format(IndonesianLocale, "%.2f%%", value)

/** Bilangan bulat dengan pemisah ribuan titik (mis. "1.234"); null jadi "—". */
fun formatCount(value: Int?): String =
    if (value == null) NO_DATA_TEXT else NumberFormat.getIntegerInstance(IndonesianLocale).format(value)

/** Waktu respons dalam milidetik (mis. "245 ms"); null jadi "—". */
fun formatMs(value: Int?): String =
    if (value == null) NO_DATA_TEXT else "${formatCount(value)} ms"

/** Target ringkas buat kartu: HTTP tanpa skema & slash akhir, TCP apa adanya. */
fun displayTarget(target: String, type: MonitorType): String {
    if (type != MonitorType.HTTP) return target
    val withoutScheme = when {
        target.startsWith("https://", ignoreCase = true) -> target.substring("https://".length)
        target.startsWith("http://", ignoreCase = true) -> target.substring("http://".length)
        else -> target
    }
    return withoutScheme.trimEnd('/')
}

/**
 * Bulatkan selisih waktu jadi unit relatif. Timestamp null -> null, selisih < 10 detik
 * (termasuk jam perangkat mundur) -> JustNow.
 */
fun relativeTime(timestampMillis: Long?, nowMillis: Long): RelativeTime? {
    if (timestampMillis == null) return null
    val diffMs = nowMillis - timestampMillis
    if (diffMs < JUST_NOW_THRESHOLD_MS) return RelativeTime.JustNow
    val totalSeconds = diffMs / 1_000L
    return when {
        totalSeconds < 60L -> RelativeTime.Seconds(totalSeconds)
        totalSeconds < 3_600L -> RelativeTime.Minutes(totalSeconds / 60L)
        totalSeconds < 86_400L -> RelativeTime.Hours(totalSeconds / 3_600L)
        else -> RelativeTime.Days(totalSeconds / 86_400L)
    }
}
