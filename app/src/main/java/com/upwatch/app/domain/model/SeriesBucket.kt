package com.upwatch.app.domain.model

/** Status satu bucket hasil downsampling grafik (PRD §11). */
enum class BucketStatus { UP, DEGRADED, DOWN, NODATA }

/** Satu bucket waktu hasil Downsampler; `averageResponseMs` null kalau belum ada check sukses. */
data class SeriesBucket(
    val startMillis: Long,
    val endMillis: Long,
    val status: BucketStatus,
    val averageResponseMs: Double?,
    val checkCount: Int,
)
