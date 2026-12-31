package com.upwatch.app.domain.logic

/** Durasi insiden yang sudah dipecah; UI memilih format teks Indonesia sesuai besarannya. */
data class DurationParts(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
)

/** Hitung durasi insiden; `endedAt == null` berarti masih berlangsung (pakai `nowMillis`). */
fun incidentDuration(startedAt: Long, endedAt: Long?, nowMillis: Long): DurationParts {
    val totalMs = ((endedAt ?: nowMillis) - startedAt).coerceAtLeast(0L)
    val totalSeconds = totalMs / 1_000L
    return DurationParts(
        days = totalSeconds / 86_400L,
        hours = (totalSeconds % 86_400L) / 3_600L,
        minutes = (totalSeconds % 3_600L) / 60L,
        seconds = totalSeconds % 60L,
    )
}
