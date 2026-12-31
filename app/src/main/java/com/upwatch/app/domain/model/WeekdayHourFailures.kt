package com.upwatch.app.domain.model

/**
 * Jumlah check gagal untuk satu sel heatmap (PRD §6).
 * `dayOfWeek` pakai konvensi java.time: 1 = Senin ... 7 = Minggu; `hour` 0-23 waktu lokal.
 */
data class WeekdayHourFailures(
    val dayOfWeek: Int,
    val hour: Int,
    val failureCount: Int,
)
