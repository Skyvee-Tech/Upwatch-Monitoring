package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes kebijakan retensi FR-13: cutoff umur data dan cleanup maksimal sekali sehari. */
class RetentionPolicyTest {

    private val now = 1_800_000_000_000L
    private val dayMs = 86_400_000L

    @Test
    fun `cutoff is retention days before now`() {
        assertEquals(now - 30 * dayMs, RetentionPolicy.cutoffMillis(now, retentionDays = 30))
        assertEquals(now - 7 * dayMs, RetentionPolicy.cutoffMillis(now, retentionDays = 7))
        assertEquals(now - 90 * dayMs, RetentionPolicy.cutoffMillis(now, retentionDays = 90))
    }

    @Test
    fun `zero or negative retention clamps cutoff to now`() {
        assertEquals(now, RetentionPolicy.cutoffMillis(now, retentionDays = 0))
        assertEquals(now, RetentionPolicy.cutoffMillis(now, retentionDays = -5))
    }

    @Test
    fun `cleanup is due when never ran or at least a day passed`() {
        assertTrue(RetentionPolicy.isCleanupDue(lastCleanupAt = 0L, nowMillis = now))
        assertTrue(RetentionPolicy.isCleanupDue(lastCleanupAt = now - dayMs, nowMillis = now))
        assertTrue(RetentionPolicy.isCleanupDue(lastCleanupAt = now - dayMs - 1L, nowMillis = now))
    }

    @Test
    fun `cleanup is not due before a day has passed or clock moved backwards`() {
        assertFalse(RetentionPolicy.isCleanupDue(lastCleanupAt = now - dayMs + 1L, nowMillis = now))
        assertFalse(RetentionPolicy.isCleanupDue(lastCleanupAt = now - 1_000L, nowMillis = now))
        assertFalse(RetentionPolicy.isCleanupDue(lastCleanupAt = now + 60_000L, nowMillis = now))
    }
}
