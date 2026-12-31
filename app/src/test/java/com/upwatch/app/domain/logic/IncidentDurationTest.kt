package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tes pemecahan durasi insiden buat timeline (PRD §10.4-C). */
class IncidentDurationTest {

    private val now = 1_800_000_000_000L
    private val minute = 60_000L
    private val hour = 60 * minute

    @Test
    fun `active incident counts up to now`() {
        val parts = incidentDuration(startedAt = now - 90 * minute, endedAt = null, nowMillis = now)
        assertEquals(DurationParts(days = 0, hours = 1, minutes = 30, seconds = 0), parts)
    }

    @Test
    fun `finished incident ignores now`() {
        val parts = incidentDuration(startedAt = now - 26 * hour, endedAt = now - 2 * hour, nowMillis = now)
        assertEquals(DurationParts(days = 1, hours = 0, minutes = 0, seconds = 0), parts)
    }

    @Test
    fun `sub minute incident keeps seconds`() {
        val parts = incidentDuration(startedAt = now - 45_000L, endedAt = null, nowMillis = now)
        assertEquals(DurationParts(days = 0, hours = 0, minutes = 0, seconds = 45), parts)
    }

    @Test
    fun `clock going backwards clamps to zero`() {
        val parts = incidentDuration(startedAt = now + 10_000L, endedAt = null, nowMillis = now)
        assertEquals(DurationParts(days = 0, hours = 0, minutes = 0, seconds = 0), parts)
    }
}
