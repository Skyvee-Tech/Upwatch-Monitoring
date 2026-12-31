package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tes hitung sisa hari SSL (PRD §8.6 & §16): termasuk sertifikat lewat & batas hari. */
class SslEvaluatorTest {

    @Test
    fun `daysLeft uses full 24 hour days and is timezone independent`() {
        val now = 1_800_000_000_000L
        val day = SslEvaluator.DAY_MS
        assertEquals(0, SslEvaluator.daysLeft(now, now))
        assertEquals(0, SslEvaluator.daysLeft(now + day - 1, now))
        assertEquals(1, SslEvaluator.daysLeft(now + day, now))
        assertEquals(68, SslEvaluator.daysLeft(now + 68 * day + 12345L, now))
        // Fungsi murni epoch millis: hasil sama untuk timestamp yang sama kapan pun dipanggil.
        assertEquals(68, SslEvaluator.daysLeft(now + 68 * day, now))
    }

    @Test
    fun `expired certificate returns negative daysLeft`() {
        val now = 1_800_000_000_000L
        val day = SslEvaluator.DAY_MS
        assertEquals(-1, SslEvaluator.daysLeft(now - 1, now))
        assertEquals(-1, SslEvaluator.daysLeft(now - day + 1, now))
        assertEquals(-10, SslEvaluator.daysLeft(now - 10 * day, now))
    }

    @Test
    fun `health marks expiring within warn days and expired below zero`() {
        assertEquals(SslHealth.VALID, SslEvaluator.health(15, 14))
        assertEquals(SslHealth.EXPIRING, SslEvaluator.health(14, 14))
        assertEquals(SslHealth.EXPIRING, SslEvaluator.health(0, 14))
        assertEquals(SslHealth.EXPIRED, SslEvaluator.health(-1, 14))
    }

    @Test
    fun `issuer parser prefers CN then O then raw DN`() {
        assertEquals(
            "Let's Encrypt (R3)",
            parseCertificateIssuer("CN=Let's Encrypt (R3),O=Let's Encrypt,C=US"),
        )
        assertEquals(
            "Let's Encrypt Authority X3",
            parseCertificateIssuer("O=Let's Encrypt Authority X3,C=US"),
        )
        assertEquals("Tidak diketahui", parseCertificateIssuer(""))
    }
}
