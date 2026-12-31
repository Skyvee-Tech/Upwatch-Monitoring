package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.BucketStatus
import com.upwatch.app.domain.model.SeriesBucket
import kotlin.math.ceil
import kotlin.math.max

/** Satu titik grafik respons: `x` = indeks bucket, `y` = respons (ms) atau 0 buat penanda gagal. */
data class ChartPoint(val x: Int, val y: Double)

/** Data siap gambar buat ResponseLineChart: titik sukses, titik gagal, dan batas atas sumbu Y. */
data class ResponseChartData(
    val successPoints: List<ChartPoint>,
    val failurePoints: List<ChartPoint>,
    val maxY: Double,
) {
    val hasAnyPoint: Boolean get() = successPoints.isNotEmpty() || failurePoints.isNotEmpty()
}

/**
 * Mengubah bucket hasil Downsampler jadi titik grafik lines (PRD §11).
 * Bucket DOWN tetap menyumbang titik gagal di y=0; rata-rata suksesnya (kalau ada) tetap digambar.
 */
object ResponseChartBuilder {
    private const val MIN_BASELINE_MS = 100.0
    private const val HEADROOM = 1.15
    private const val ROUND_STEP_MS = 100.0

    fun build(buckets: List<SeriesBucket>, slowThresholdMs: Int): ResponseChartData {
        val success = ArrayList<ChartPoint>()
        val failures = ArrayList<ChartPoint>()
        buckets.forEachIndexed { index, bucket ->
            bucket.averageResponseMs?.let { average -> success += ChartPoint(index, average) }
            if (bucket.status == BucketStatus.DOWN) failures += ChartPoint(index, 0.0)
        }
        val highest = max(
            max(success.maxOfOrNull { it.y } ?: 0.0, slowThresholdMs.toDouble()),
            MIN_BASELINE_MS,
        )
        val maxY = ceil(highest * HEADROOM / ROUND_STEP_MS) * ROUND_STEP_MS
        return ResponseChartData(successPoints = success, failurePoints = failures, maxY = maxY)
    }
}
