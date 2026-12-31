package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.BucketStatus
import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes Downsampler sesuai PRD §11: bucket kosong, campuran, lambat, satu titik, dan batas rentang. */
class DownsamplerTest {

    private fun success(timestamp: Long, responseMs: Int) = CheckResult(
        timestamp = timestamp,
        isSuccess = true,
        responseTimeMs = responseMs,
    )

    private fun failure(timestamp: Long, responseMs: Int? = null) = CheckResult(
        timestamp = timestamp,
        isSuccess = false,
        responseTimeMs = responseMs,
        errorType = CheckErrorType.TIMEOUT,
    )

    @Test
    fun `single point fills its bucket and leaves others no data`() {
        val buckets = Downsampler.downsample(
            results = listOf(success(timestamp = 1_500L, responseMs = 200)),
            fromMillis = 0L,
            toMillis = 4_000L,
            bucketCount = 4,
            slowThresholdMs = 1_000,
        )

        assertEquals(4, buckets.size)
        assertEquals(0L, buckets[0].startMillis)
        assertEquals(1_000L, buckets[0].endMillis)
        assertEquals(1_000L, buckets[1].startMillis)
        assertEquals(2_000L, buckets[1].endMillis)

        assertEquals(BucketStatus.NODATA, buckets[0].status)
        assertNull(buckets[0].averageResponseMs)
        assertEquals(0, buckets[0].checkCount)

        assertEquals(BucketStatus.UP, buckets[1].status)
        assertEquals(200.0, buckets[1].averageResponseMs!!, 0.0001)
        assertEquals(1, buckets[1].checkCount)

        assertEquals(BucketStatus.NODATA, buckets[2].status)
        assertEquals(BucketStatus.NODATA, buckets[3].status)
    }

    @Test
    fun `empty results produce all no data buckets`() {
        val buckets = Downsampler.downsample(
            results = emptyList(),
            fromMillis = 100L,
            toMillis = 1_000L,
            bucketCount = 3,
            slowThresholdMs = 1_000,
        )

        assertEquals(3, buckets.size)
        assertTrue(buckets.all { it.status == BucketStatus.NODATA && it.averageResponseMs == null && it.checkCount == 0 })
        assertEquals(100L, buckets.first().startMillis)
        assertEquals(1_000L, buckets.last().endMillis)
    }

    @Test
    fun `mixed bucket with failure becomes down and averages only successful responses`() {
        val buckets = Downsampler.downsample(
            results = listOf(
                success(timestamp = 100L, responseMs = 100),
                success(timestamp = 200L, responseMs = 500),
                failure(timestamp = 300L, responseMs = 900),
                success(timestamp = 400L, responseMs = 2_500),
            ),
            fromMillis = 0L,
            toMillis = 1_000L,
            bucketCount = 1,
            slowThresholdMs = 1_000,
        )

        val bucket = buckets.single()
        assertEquals(BucketStatus.DOWN, bucket.status)
        assertEquals(4, bucket.checkCount)
        assertEquals((100.0 + 500.0 + 2_500.0) / 3.0, bucket.averageResponseMs!!, 0.0001)
    }

    @Test
    fun `bucket with slow successful response becomes degraded`() {
        val buckets = Downsampler.downsample(
            results = listOf(
                success(timestamp = 100L, responseMs = 200),
                success(timestamp = 200L, responseMs = 1_001),
            ),
            fromMillis = 0L,
            toMillis = 1_000L,
            bucketCount = 1,
            slowThresholdMs = 1_000,
        )

        val bucket = buckets.single()
        assertEquals(BucketStatus.DEGRADED, bucket.status)
        assertEquals(600.5, bucket.averageResponseMs!!, 0.0001)
        assertEquals(2, bucket.checkCount)
    }

    @Test
    fun `response equal slow threshold stays normal up`() {
        val buckets = Downsampler.downsample(
            results = listOf(success(timestamp = 100L, responseMs = 1_000)),
            fromMillis = 0L,
            toMillis = 1_000L,
            bucketCount = 1,
            slowThresholdMs = 1_000,
        )

        assertEquals(BucketStatus.UP, buckets.single().status)
    }

    @Test
    fun `timestamps outside half open range are ignored`() {
        val buckets = Downsampler.downsample(
            results = listOf(
                success(timestamp = 99L, responseMs = 50),
                success(timestamp = 100L, responseMs = 150),
                success(timestamp = 999L, responseMs = 250),
                success(timestamp = 1_000L, responseMs = 350),
            ),
            fromMillis = 100L,
            toMillis = 1_000L,
            bucketCount = 2,
            slowThresholdMs = 1_000,
        )

        assertEquals(2, buckets.size)
        assertEquals(1, buckets[0].checkCount)
        assertEquals(150.0, buckets[0].averageResponseMs!!, 0.0001)
        assertEquals(1, buckets[1].checkCount)
        assertEquals(250.0, buckets[1].averageResponseMs!!, 0.0001)
    }

    @Test
    fun `invalid bucket count or time range returns empty list`() {
        assertTrue(Downsampler.downsample(emptyList(), 0L, 1_000L, 0, 1_000).isEmpty())
        assertTrue(Downsampler.downsample(emptyList(), 0L, 1_000L, -3, 1_000).isEmpty())
        assertTrue(Downsampler.downsample(emptyList(), 1_000L, 1_000L, 5, 1_000).isEmpty())
        assertTrue(Downsampler.downsample(emptyList(), 2_000L, 1_000L, 5, 1_000).isEmpty())
    }
}
