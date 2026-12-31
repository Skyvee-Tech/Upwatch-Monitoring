package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.CheckResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tes UptimeCalculator sesuai PRD §15: nol data, semua sukses, dan campuran. */
class UptimeCalculatorTest {

    private fun result(success: Boolean, timestamp: Long = 1_000L) = CheckResult(
        timestamp = timestamp,
        isSuccess = success,
    )

    @Test
    fun `no data returns null`() {
        assertNull(UptimeCalculator.uptimePercent(emptyList()))
    }

    @Test
    fun `all success returns one hundred percent`() {
        val results = listOf(result(true, 1), result(true, 2), result(true, 3))

        assertEquals(100.0, UptimeCalculator.uptimePercent(results)!!, 0.0001)
    }

    @Test
    fun `mixture returns success ratio percentage`() {
        val results = listOf(result(true, 1), result(false, 2), result(true, 3), result(false, 4))

        assertEquals(50.0, UptimeCalculator.uptimePercent(results)!!, 0.0001)
    }

    @Test
    fun `single failure returns zero percent`() {
        assertEquals(0.0, UptimeCalculator.uptimePercent(listOf(result(false)))!!, 0.0001)
    }
}
