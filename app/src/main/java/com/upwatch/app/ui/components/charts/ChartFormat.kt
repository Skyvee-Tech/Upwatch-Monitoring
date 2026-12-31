package com.upwatch.app.ui.components.charts

import com.upwatch.app.core.util.formatClockTime
import com.upwatch.app.core.util.formatClockTimeSeconds
import com.upwatch.app.core.util.formatDateTime
import com.upwatch.app.core.util.formatShortDate
import com.upwatch.app.domain.logic.MonitorRange

/** Waktu bucket untuk label sumbu X: jam untuk rentang <= 24 jam, tanggal untuk rentang hari. */
internal fun formatAxisTime(millis: Long, range: MonitorRange): String = when (range) {
    MonitorRange.HOURS_1, MonitorRange.HOURS_24 -> formatClockTime(millis)
    MonitorRange.DAYS_7, MonitorRange.DAYS_30 -> formatShortDate(millis)
}

/** Waktu bucket untuk tooltip: jam saja untuk rentang pendek, tanggal + jam untuk rentang hari. */
internal fun formatTooltipTime(millis: Long, range: MonitorRange): String = when (range) {
    MonitorRange.HOURS_1, MonitorRange.HOURS_24 -> formatClockTime(millis)
    MonitorRange.DAYS_7, MonitorRange.DAYS_30 -> formatDateTime(millis)
}

/**
 * Waktu untuk tooltip uptime bar: 1 jam butuh detik (bucket 40 dtk), 24 jam cukup jam:menit,
 * 7/30 hari pakai tanggal + jam karena tiap bucket selebar beberapa jam.
 */
internal fun formatUptimeTooltipTime(millis: Long, range: MonitorRange): String = when (range) {
    MonitorRange.HOURS_1 -> formatClockTimeSeconds(millis)
    MonitorRange.HOURS_24 -> formatClockTime(millis)
    MonitorRange.DAYS_7, MonitorRange.DAYS_30 -> formatDateTime(millis)
}
