package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.BucketStatus
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.SeriesBucket

/**
 * Downsampler murni untuk grafik (PRD §11): pecah rentang [fromMillis, toMillis) jadi N bucket sama panjang.
 * Bucket berisi gagal = DOWN, ada respons sukses > slowThreshold = DEGRADED, semua normal = UP, kosong = NODATA.
 */
object Downsampler {

    fun downsample(
        results: List<CheckResult>,
        fromMillis: Long,
        toMillis: Long,
        bucketCount: Int,
        slowThresholdMs: Int,
    ): List<SeriesBucket> {
        if (bucketCount <= 0 || toMillis <= fromMillis) return emptyList()
        val timeRange = toMillis - fromMillis
        val counts = IntArray(bucketCount)
        val hasFailure = BooleanArray(bucketCount)
        val hasSlow = BooleanArray(bucketCount)
        val successSum = LongArray(bucketCount)
        val successCount = IntArray(bucketCount)

        for (result in results) {
            // Rentang half-open: timestamp tepat di batas akhir nggak ikut bucket mana pun.
            if (result.timestamp < fromMillis || result.timestamp >= toMillis) continue
            val index = (((result.timestamp - fromMillis) * bucketCount) / timeRange)
                .toInt()
                .coerceIn(0, bucketCount - 1)
            counts[index]++
            if (!result.isSuccess) {
                hasFailure[index] = true
            } else {
                val response = result.responseTimeMs
                if (response != null) {
                    successSum[index] += response
                    successCount[index]++
                    // Status lambat cuma dari check sukses; respons gagal nggak dihitung sebagai lambat.
                    if (response > slowThresholdMs) hasSlow[index] = true
                }
            }
        }

        return List(bucketCount) { index ->
            val status = when {
                counts[index] == 0 -> BucketStatus.NODATA
                // Gagal menang atas lambat: satu kegagalan bikin bucket DOWN.
                hasFailure[index] -> BucketStatus.DOWN
                hasSlow[index] -> BucketStatus.DEGRADED
                else -> BucketStatus.UP
            }
            val averageResponseMs = if (successCount[index] > 0) {
                successSum[index].toDouble() / successCount[index]
            } else {
                null
            }
            val startMillis = fromMillis + timeRange * index / bucketCount
            val endMillis = if (index == bucketCount - 1) {
                toMillis
            } else {
                fromMillis + timeRange * (index + 1) / bucketCount
            }
            SeriesBucket(
                startMillis = startMillis,
                endMillis = endMillis,
                status = status,
                averageResponseMs = averageResponseMs,
                checkCount = counts[index],
            )
        }
    }
}
