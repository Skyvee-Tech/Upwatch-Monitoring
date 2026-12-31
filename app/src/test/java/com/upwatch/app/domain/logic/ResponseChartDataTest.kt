package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.BucketStatus
import com.upwatch.app.domain.model.SeriesBucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes pembentukan data grafik respons dari bucket hasil downsampling (PRD §11). */
class ResponseChartDataTest {

    private fun bucket(index: Int, status: BucketStatus, avg: Double?) = SeriesBucket(
        startMillis = index * 1_000L,
        endMillis = (index + 1) * 1_000L,
        status = status,
        averageResponseMs = avg,
        checkCount = if (status == BucketStatus.NODATA) 0 else 1,
    )

    @Test
    fun `maps buckets to success and failure points`() {
        val buckets = listOf(
            bucket(0, BucketStatus.UP, 180.0),
            bucket(1, BucketStatus.NODATA, null),
            bucket(2, BucketStatus.DEGRADED, 2_500.0),
            bucket(3, BucketStatus.DOWN, null),
            bucket(4, BucketStatus.DOWN, 210.0),
        )

        val data = ResponseChartBuilder.build(buckets, slowThresholdMs = 2_000)

        assertEquals(
            listOf(ChartPoint(0, 180.0), ChartPoint(2, 2_500.0), ChartPoint(4, 210.0)),
            data.successPoints,
        )
        assertEquals(listOf(ChartPoint(3, 0.0), ChartPoint(4, 0.0)), data.failurePoints)
        assertEquals(2_900.0, data.maxY, 0.001)
        assertTrue(data.hasAnyPoint)
    }

    @Test
    fun `maxY always leaves headroom above slow threshold`() {
        val data = ResponseChartBuilder.build(
            buckets = listOf(bucket(0, BucketStatus.UP, 120.0)),
            slowThresholdMs = 2_000,
        )
        assertEquals(2_300.0, data.maxY, 0.001)
    }

    @Test
    fun `empty series has no points and still includes threshold`() {
        val data = ResponseChartBuilder.build(emptyList(), slowThresholdMs = 2_000)
        assertTrue(data.successPoints.isEmpty())
        assertTrue(data.failurePoints.isEmpty())
        assertFalse(data.hasAnyPoint)
        assertEquals(2_300.0, data.maxY, 0.001)
    }

    @Test
    fun `tiny threshold still yields a safe baseline`() {
        val data = ResponseChartBuilder.build(emptyList(), slowThresholdMs = 50)
        assertEquals(200.0, data.maxY, 0.001)
    }
}
