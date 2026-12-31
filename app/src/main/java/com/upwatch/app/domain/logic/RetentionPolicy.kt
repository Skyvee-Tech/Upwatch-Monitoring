package com.upwatch.app.domain.logic

/** Aturan retensi FR-13: cutoff berbasis hari dan cleanup paling sering sekali sehari. */
object RetentionPolicy {
    const val DAY_MILLIS = 86_400_000L

    /** Batas waktu data lama; retensi 0/negatif dijepit ke `now` supaya tidak menghapus data baru. */
    fun cutoffMillis(nowMillis: Long, retentionDays: Int): Long =
        nowMillis - retentionDays.coerceAtLeast(0) * DAY_MILLIS

    /** Belum pernah bersih-bersih atau sudah lewat sehari; jam mundur dianggap belum waktunya. */
    fun isCleanupDue(lastCleanupAt: Long, nowMillis: Long): Boolean {
        if (lastCleanupAt <= 0L) return true
        return nowMillis - lastCleanupAt >= DAY_MILLIS
    }
}
