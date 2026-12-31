package com.upwatch.app.domain.logic

/** Unit interval kustom di modal Interval Default (desain Stitch 33/37). */
enum class IntervalUnit(val chipLabel: String, val summaryLabel: String, val secondsPerUnit: Int) {
    SECONDS("Dtk", "detik", 1),
    MINUTES("Mnt", "menit", 60),
    HOURS("Jam", "jam", 3600),
}

data class CustomInterval(val value: Int, val unit: IntervalUnit)

/**
 * Aturan interval default v2 sesuai Flying Card "Interval Default": preset 1/5/15/30 menit dan
 * kustom 1..1440 detik/menit/jam. Nilai kanonik disimpan dalam detik (1..86400); field menit lama
 * dipertahankan untuk kompatibilitas.
 *
 * shortcut: WorkManager Android membatasi periodic work minimum 15 menit, jadi default < 15 menit
 * tetap tersimpan sebagai default monitor baru tetapi cek latar belakang efektif tiap 15 menit;
 * upgrade ke ExactAlarm/foreground service bila produk butuh cek sub-15 menit.
 */
object IntervalOptionsLogic {
    val PresetMinutes: List<Int> = listOf(1, 5, 15, 30)
    const val MIN_MINUTES = 1
    const val MAX_MINUTES = 1440
    const val MIN_VALUE = 1
    const val MAX_VALUE = 1440
    const val MIN_SECONDS = 1
    const val MAX_SECONDS = 86_400

    fun isValidDefaultMinutes(minutes: Int): Boolean = minutes in MIN_MINUTES..MAX_MINUTES

    fun isValidSeconds(seconds: Int): Boolean = seconds in MIN_SECONDS..MAX_SECONDS

    /** Nilai kustom dalam detik; 1 detik diterima apa adanya, tanpa pembulatan ke menit. */
    fun customToSeconds(value: Int, unit: IntervalUnit): Int? {
        if (value !in MIN_VALUE..MAX_VALUE) return null
        val seconds = value.toLong() * unit.secondsPerUnit
        return seconds.takeIf { it in MIN_SECONDS.toLong()..MAX_SECONDS.toLong() }?.toInt()
    }

    /** Konversi detik tersimpan ke bentuk kustom terdekat yang pas (jam/menit/detik). */
    fun fromSeconds(seconds: Int): CustomInterval = when {
        seconds >= 3600 && seconds % 3600 == 0 -> CustomInterval(seconds / 3600, IntervalUnit.HOURS)
        seconds >= 60 && seconds % 60 == 0 -> CustomInterval(seconds / 60, IntervalUnit.MINUTES)
        else -> CustomInterval(seconds.coerceAtLeast(1), IntervalUnit.SECONDS)
    }

    /** Label ringkas interval monitor: "45 dtk", "15 mnt", "1 jam". */
    fun shortLabel(seconds: Int): String = when {
        seconds >= 3600 && seconds % 3600 == 0 -> "${seconds / 3600} jam"
        seconds >= 60 && seconds % 60 == 0 -> "${seconds / 60} mnt"
        else -> "$seconds dtk"
    }

    /** Label panjang untuk Pengaturan: "45 detik", "15 menit", "1 jam". */
    fun displayLabelSeconds(seconds: Int): String = when {
        seconds >= 3600 && seconds % 3600 == 0 -> "${seconds / 3600} jam"
        seconds >= 60 && seconds % 60 == 0 -> "${seconds / 60} menit"
        else -> "$seconds detik"
    }

    fun presetTitle(minutes: Int): String = "$minutes menit"

    fun presetDescription(minutes: Int): String = when (minutes) {
        1 -> "Real-time \u00b7 Konsumsi data tinggi"
        5 -> "Responsif \u00b7 Direkomendasikan"
        15 -> "Seimbang \u00b7 Hemat baterai"
        30 -> "Ringan \u00b7 Cek berkala"
        else -> ""
    }

    /** Label ringkas untuk baris Pengaturan ("15 menit", "1 jam"). */
    fun displayLabel(minutes: Int): String =
        if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60} jam" else "$minutes menit"

    fun fromMinutes(minutes: Int): CustomInterval =
        if (minutes >= 60 && minutes % 60 == 0) {
            CustomInterval(minutes / 60, IntervalUnit.HOURS)
        } else {
            CustomInterval(minutes, IntervalUnit.MINUTES)
        }

    /** Estimasi jumlah cek per hari dari interval detik persis; 0 bila di luar rentang. */
    fun perDayCount(value: Int, unit: IntervalUnit): Int {
        val seconds = customToSeconds(value, unit) ?: return 0
        return Math.round(86_400.0 / seconds).toInt()
    }

    /** Nilai dengan pemisah ribuan titik ala id-ID ("1.440") tanpa bergantung locale runtime. */
    fun formatCount(value: Int): String {
        if (value < 0) return "-" + formatCount(-value)
        return value.toString().reversed().chunked(3).joinToString(".").reversed()
    }

    /** Ringkasan "10 menit \u00b7 144x/hari"; null bila nilai tidak valid/melebihi 1440 menit. */
    fun customSummary(value: Int, unit: IntervalUnit): String? {
        if (customToSeconds(value, unit) == null) return null
        val perDay = formatCount(perDayCount(value, unit))
        return "$value ${unit.summaryLabel} \u00b7 ${perDay}x/hari"
    }

    /** Konversi ke menit tersimpan untuk kompatibilitas field lama; detik dibulatkan ke atas. */
    fun customToMinutes(value: Int, unit: IntervalUnit): Int? {
        val seconds = customToSeconds(value, unit) ?: return null
        return ((seconds + 59) / 60).takeIf { it in MIN_MINUTES..MAX_MINUTES }
    }
}
