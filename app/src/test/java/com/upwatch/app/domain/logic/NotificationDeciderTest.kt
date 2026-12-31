package com.upwatch.app.domain.logic

import com.upwatch.app.domain.model.MonitorEvent
import com.upwatch.app.domain.model.NotificationSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes keputusan notifikasi (PRD §8.4 & §9.2): event + setting → aksi, tanpa spam saat tetap DOWN. */
class NotificationDeciderTest {

    private val allOn = NotificationSettings(
        notifyOnDown = true,
        notifyOnRecovery = true,
        notifyOnSlow = true,
    )
    private val downAndRecoveryOnly = NotificationSettings(
        notifyOnDown = true,
        notifyOnRecovery = true,
        notifyOnSlow = false,
    )

    @Test
    fun `default settings match PRD`() {
        val defaults = NotificationSettings()
        assertTrue(defaults.notifyOnDown)
        assertTrue(defaults.notifyOnRecovery)
        assertFalse(defaults.notifyOnSlow)
    }

    @Test
    fun `none event never notifies`() {
        assertEquals(NotificationAction.None, NotificationDecider.decide(MonitorEvent.None, allOn))
        assertEquals(
            NotificationAction.None,
            NotificationDecider.decide(MonitorEvent.None, NotificationSettings(false, false, false)),
        )
    }

    @Test
    fun `went down notifies only when notifyOnDown enabled`() {
        assertEquals(NotificationAction.NotifyDown, NotificationDecider.decide(MonitorEvent.WentDown, allOn))
        assertEquals(
            NotificationAction.Cancel,
            NotificationDecider.decide(MonitorEvent.WentDown, NotificationSettings(notifyOnDown = false)),
        )
    }

    @Test
    fun `recovered keeps duration only when notifyOnRecovery enabled and clears stale down otherwise`() {
        val event = MonitorEvent.Recovered(downDurationMs = 125_000L)
        assertEquals(NotificationAction.NotifyRecovered(125_000L), NotificationDecider.decide(event, allOn))
        assertEquals(NotificationAction.NotifyRecovered(125_000L), NotificationDecider.decide(event, downAndRecoveryOnly))
        assertEquals(
            NotificationAction.Cancel,
            NotificationDecider.decide(event, NotificationSettings(notifyOnRecovery = false)),
        )
    }

    @Test
    fun `became slow only notifies when notifyOnSlow enabled`() {
        assertEquals(NotificationAction.NotifySlow, NotificationDecider.decide(MonitorEvent.BecameSlow, allOn))
        assertEquals(
            NotificationAction.Cancel,
            NotificationDecider.decide(MonitorEvent.BecameSlow, downAndRecoveryOnly),
        )
    }

    @Test
    fun `back to normal only notifies when notifyOnSlow enabled`() {
        assertEquals(NotificationAction.NotifyBackToNormal, NotificationDecider.decide(MonitorEvent.BackToNormal, allOn))
        assertEquals(
            NotificationAction.Cancel,
            NotificationDecider.decide(MonitorEvent.BackToNormal, downAndRecoveryOnly),
        )
    }

    @Test
    fun `default settings suppress slow events but keep down and recovery`() {
        val defaults = NotificationSettings()
        assertEquals(NotificationAction.NotifyDown, NotificationDecider.decide(MonitorEvent.WentDown, defaults))
        assertEquals(
            NotificationAction.NotifyRecovered(0L),
            NotificationDecider.decide(MonitorEvent.Recovered(0L), defaults),
        )
        assertEquals(NotificationAction.Cancel, NotificationDecider.decide(MonitorEvent.BecameSlow, defaults))
        assertEquals(NotificationAction.Cancel, NotificationDecider.decide(MonitorEvent.BackToNormal, defaults))
    }
}
