package com.upwatch.app.domain.logic

import java.util.Locale

/** Ringkasan data yang akan diekspor; dihitung dari Room untuk kartu Cakupan Data. */
data class ExportCoverage(
    val monitorCount: Int,
    val checkCount: Int,
    val incidentCount: Int,
)

/**
 * Perkiraan kasar ukuran berkas ekspor per format (desain Ekspor Data 32/36).
 * Bukan ukuran eksak: JSON memakai ~96 byte/check, CSV ~58 byte/check (sesuai ExportCsv).
 */
object ExportEstimator {
    const val CSV_HEADER_BYTES = 64L
    const val CSV_BYTES_PER_CHECK = 58L
    const val JSON_BYTES_PER_CHECK = 96L
    const val JSON_BYTES_PER_MONITOR = 260L
    const val JSON_BYTES_PER_INCIDENT = 160L
    const val JSON_ENVELOPE_BYTES = 512L

    fun estimateBytes(coverage: ExportCoverage, json: Boolean): Long {
        val checks = coverage.checkCount.coerceAtLeast(0)
        val monitors = coverage.monitorCount.coerceAtLeast(0)
        val incidents = coverage.incidentCount.coerceAtLeast(0)
        return if (json) {
            JSON_ENVELOPE_BYTES +
                checks * JSON_BYTES_PER_CHECK +
                monitors * JSON_BYTES_PER_MONITOR +
                incidents * JSON_BYTES_PER_INCIDENT
        } else {
            CSV_HEADER_BYTES + checks * CSV_BYTES_PER_CHECK
        }
    }

    /** Format badge ukuran: "~428 KB", "~<1 KB", "~1,2 MB"; null = masih menghitung. */
    fun formatSize(bytes: Long?): String {
        if (bytes == null) return "Menghitung..."
        return when {
            bytes < 1024L -> "~<1 KB"
            bytes < 1_000_000L -> "~${Math.round(bytes / 1024.0)} KB"
            else -> "~" + String.format(Locale.forLanguageTag("id-ID"), "%.1f", bytes / 1_000_000.0) + " MB"
        }
    }
}
