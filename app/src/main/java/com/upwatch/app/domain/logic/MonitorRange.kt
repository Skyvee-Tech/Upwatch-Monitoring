package com.upwatch.app.domain.logic

/**
 * Rentang waktu layar Detail (PRD §10.4-C): 1 jam, 24 jam, 7 hari, 30 hari.
 * Semua rentang memakai 90 bucket (asumsi PROGRESS #8).
 */
enum class MonitorRange(
    val durationMillis: Long,
    val bucketCount: Int = 90,
) {
    HOURS_1(3_600_000L),
    HOURS_24(86_400_000L),
    DAYS_7(7L * 86_400_000L),
    DAYS_30(30L * 86_400_000L),
    ;

    fun sinceMillis(nowMillis: Long): Long = nowMillis - durationMillis
}
