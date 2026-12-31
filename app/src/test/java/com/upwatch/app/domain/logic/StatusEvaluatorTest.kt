package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.CheckErrorType
import com.upwatch.app.domain.model.CheckResult
import com.upwatch.app.domain.model.Monitor
import com.upwatch.app.domain.model.MonitorEvent
import com.upwatch.app.domain.model.MonitorStatus
import com.upwatch.app.domain.model.MonitorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes semua transisi StatusEvaluator sesuai PRD §8.4 (threshold 1/2/3, slow, pulih, durasi). */
class StatusEvaluatorTest {

    private fun monitor(
        status: MonitorStatus = MonitorStatus.UNKNOWN,
        failureThreshold: Int = 1,
        slowThresholdMs: Int = 2_000,
        consecutiveFailures: Int = 0,
        lastStatusChangeAt: Long? = null,
    ) = Monitor(
        id = 1L,
        name = "Website klien",
        type = MonitorType.HTTP,
        target = "https://example.com",
        currentStatus = status,
        consecutiveFailures = consecutiveFailures,
        failureThreshold = failureThreshold,
        slowThresholdMs = slowThresholdMs,
        lastStatusChangeAt = lastStatusChangeAt,
        lastCheckedAt = 1_000L,
        lastResponseTimeMs = 120,
        createdAt = 500L,
    )

    private fun success(timestamp: Long, responseTimeMs: Int = 120) = CheckResult(
        timestamp = timestamp,
        isSuccess = true,
        statusCode = 200,
        responseTimeMs = responseTimeMs,
    )

    private fun failure(timestamp: Long, errorType: CheckErrorType = CheckErrorType.CONNECTION) = CheckResult(
        timestamp = timestamp,
        isSuccess = false,
        errorType = errorType,
        errorMessage = "Koneksi ditolak",
    )

    @Test
    fun `unknown success becomes up without event`() {
        val evaluation = StatusEvaluator.evaluate(monitor(), success(timestamp = 2_000L))

        assertEquals(MonitorStatus.UP, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.None, evaluation.event)
        assertEquals(0, evaluation.monitor.consecutiveFailures)
        assertEquals(2_000L, evaluation.monitor.lastCheckedAt)
        assertEquals(2_000L, evaluation.monitor.lastStatusChangeAt)
        assertEquals(120, evaluation.monitor.lastResponseTimeMs)
    }

    @Test
    fun `unknown slow success becomes degraded without event`() {
        val evaluation = StatusEvaluator.evaluate(monitor(), success(timestamp = 2_000L, responseTimeMs = 2_001))

        assertEquals(MonitorStatus.DEGRADED, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.None, evaluation.event)
        assertEquals(2_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `up success stays up without event`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.UP, lastStatusChangeAt = 1_000L),
            success(timestamp = 2_000L),
        )

        assertEquals(MonitorStatus.UP, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.None, evaluation.event)
        assertEquals(1_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `up slow success becomes degraded and emits became slow`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.UP, lastStatusChangeAt = 1_000L),
            success(timestamp = 2_000L, responseTimeMs = 2_500),
        )

        assertEquals(MonitorStatus.DEGRADED, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.BecameSlow, evaluation.event)
        assertEquals(2_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `degraded fast success becomes up and emits back to normal`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.DEGRADED, lastStatusChangeAt = 1_000L),
            success(timestamp = 2_000L, responseTimeMs = 500),
        )

        assertEquals(MonitorStatus.UP, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.BackToNormal, evaluation.event)
        assertEquals(2_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `degraded slow success stays degraded without event`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.DEGRADED, lastStatusChangeAt = 1_000L),
            success(timestamp = 2_000L, responseTimeMs = 2_500),
        )

        assertEquals(MonitorStatus.DEGRADED, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.None, evaluation.event)
        assertEquals(1_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `response time equal slow threshold stays up`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.UP, slowThresholdMs = 2_000, lastStatusChangeAt = 1_000L),
            success(timestamp = 2_000L, responseTimeMs = 2_000),
        )

        assertEquals(MonitorStatus.UP, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.None, evaluation.event)
    }

    @Test
    fun `threshold one goes down on first failure`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.UP, failureThreshold = 1, lastStatusChangeAt = 1_000L),
            failure(timestamp = 2_000L, errorType = CheckErrorType.TIMEOUT),
        )

        assertEquals(MonitorStatus.DOWN, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.WentDown, evaluation.event)
        assertEquals(1, evaluation.monitor.consecutiveFailures)
        assertEquals(2_000L, evaluation.monitor.lastStatusChangeAt)
        assertNull(evaluation.monitor.lastResponseTimeMs)
    }

    @Test
    fun `threshold two waits for second failure`() {
        val afterFirst = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.UP, failureThreshold = 2, lastStatusChangeAt = 1_000L),
            failure(timestamp = 2_000L),
        )
        assertEquals(MonitorStatus.UP, afterFirst.monitor.currentStatus)
        assertEquals(MonitorEvent.None, afterFirst.event)
        assertEquals(1, afterFirst.monitor.consecutiveFailures)
        assertEquals(1_000L, afterFirst.monitor.lastStatusChangeAt)

        val afterSecond = StatusEvaluator.evaluate(afterFirst.monitor, failure(timestamp = 3_000L))
        assertEquals(MonitorStatus.DOWN, afterSecond.monitor.currentStatus)
        assertEquals(MonitorEvent.WentDown, afterSecond.event)
        assertEquals(2, afterSecond.monitor.consecutiveFailures)
        assertEquals(3_000L, afterSecond.monitor.lastStatusChangeAt)
    }

    @Test
    fun `threshold three waits for third failure`() {
        var current = monitor(status = MonitorStatus.UP, failureThreshold = 3, lastStatusChangeAt = 1_000L)

        val first = StatusEvaluator.evaluate(current, failure(timestamp = 2_000L))
        assertEquals(MonitorStatus.UP, first.monitor.currentStatus)
        assertEquals(MonitorEvent.None, first.event)
        assertEquals(1, first.monitor.consecutiveFailures)

        val second = StatusEvaluator.evaluate(first.monitor, failure(timestamp = 3_000L))
        assertEquals(MonitorStatus.UP, second.monitor.currentStatus)
        assertEquals(MonitorEvent.None, second.event)
        assertEquals(2, second.monitor.consecutiveFailures)

        val third = StatusEvaluator.evaluate(second.monitor, failure(timestamp = 4_000L))
        assertEquals(MonitorStatus.DOWN, third.monitor.currentStatus)
        assertEquals(MonitorEvent.WentDown, third.event)
        assertEquals(3, third.monitor.consecutiveFailures)
        assertEquals(4_000L, third.monitor.lastStatusChangeAt)
    }

    @Test
    fun `unknown failure below threshold stays unknown`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.UNKNOWN, failureThreshold = 2),
            failure(timestamp = 2_000L),
        )

        assertEquals(MonitorStatus.UNKNOWN, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.None, evaluation.event)
        assertEquals(1, evaluation.monitor.consecutiveFailures)
        assertNull(evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `degraded failure below threshold stays degraded`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.DEGRADED, failureThreshold = 2, lastStatusChangeAt = 1_000L),
            failure(timestamp = 2_000L),
        )

        assertEquals(MonitorStatus.DEGRADED, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.None, evaluation.event)
        assertEquals(1, evaluation.monitor.consecutiveFailures)
        assertEquals(1_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `down failure stays down without repeat event`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(
                status = MonitorStatus.DOWN,
                failureThreshold = 2,
                consecutiveFailures = 2,
                lastStatusChangeAt = 1_000L,
            ),
            failure(timestamp = 2_000L),
        )

        assertEquals(MonitorStatus.DOWN, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.None, evaluation.event)
        assertEquals(3, evaluation.monitor.consecutiveFailures)
        assertEquals(1_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `down recovery to up emits recovered with duration`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(
                status = MonitorStatus.DOWN,
                failureThreshold = 1,
                consecutiveFailures = 3,
                lastStatusChangeAt = 10_000L,
            ),
            success(timestamp = 70_000L),
        )

        assertEquals(MonitorStatus.UP, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.Recovered(downDurationMs = 60_000L), evaluation.event)
        assertEquals(0, evaluation.monitor.consecutiveFailures)
        assertEquals(70_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `down recovery to slow emits recovered not became slow`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.DOWN, lastStatusChangeAt = 10_000L),
            success(timestamp = 70_000L, responseTimeMs = 5_000),
        )

        assertEquals(MonitorStatus.DEGRADED, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.Recovered(downDurationMs = 60_000L), evaluation.event)
        assertEquals(70_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `success resets consecutive failures`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(
                status = MonitorStatus.UP,
                failureThreshold = 3,
                consecutiveFailures = 2,
                lastStatusChangeAt = 1_000L,
            ),
            success(timestamp = 2_000L),
        )

        assertEquals(MonitorStatus.UP, evaluation.monitor.currentStatus)
        assertEquals(MonitorEvent.None, evaluation.event)
        assertEquals(0, evaluation.monitor.consecutiveFailures)
    }

    @Test
    fun `recovered duration is zero when down start time unknown`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.DOWN, lastStatusChangeAt = null),
            success(timestamp = 70_000L),
        )

        assertEquals(MonitorEvent.Recovered(downDurationMs = 0L), evaluation.event)
    }

    @Test
    fun `recovered duration never negative when clock moves backward`() {
        val evaluation = StatusEvaluator.evaluate(
            monitor(status = MonitorStatus.DOWN, lastStatusChangeAt = 70_000L),
            success(timestamp = 60_000L),
        )

        assertEquals(MonitorEvent.Recovered(downDurationMs = 0L), evaluation.event)
        assertEquals(60_000L, evaluation.monitor.lastStatusChangeAt)
    }

    @Test
    fun `evaluate keeps other monitor fields untouched`() {
        val original = monitor(status = MonitorStatus.UP, lastStatusChangeAt = 1_000L)
        val evaluation = StatusEvaluator.evaluate(original, success(timestamp = 2_000L))

        val updated = evaluation.monitor
        assertEquals(original.copy(
            currentStatus = MonitorStatus.UP,
            lastCheckedAt = 2_000L,
            lastResponseTimeMs = 120,
        ), updated)
        assertTrue(updated.isActive)
    }
}
