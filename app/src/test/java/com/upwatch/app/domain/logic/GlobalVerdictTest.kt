package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes aturan verdict Cek Status Global (PRD §13.3 & §16). */
class GlobalVerdictTest {

    private fun probe(ok: Boolean, ms: Double? = 100.0) = GlobalProbe(
        nodeCode = "US",
        country = "USA",
        city = "Los Angeles",
        success = ok,
        latencyMs = ms,
    )

    @Test
    fun `70 percent or more failures means down for everyone`() {
        val sevenOfTen = List(7) { probe(false) } + List(3) { probe(true) }
        assertEquals(GlobalVerdict.DOWN_FOR_EVERYONE, GlobalVerdictEvaluator.evaluate(sevenOfTen, localSuccess = false))
        val allFailed = List(5) { probe(false) }
        assertEquals(GlobalVerdict.DOWN_FOR_EVERYONE, GlobalVerdictEvaluator.evaluate(allFailed, localSuccess = true))
    }

    @Test
    fun `just below threshold is regional`() {
        // 6 dari 10 gagal = 60% < 70% -> regional.
        val sixOfTen = List(6) { probe(false) } + List(4) { probe(true) }
        assertEquals(GlobalVerdict.REGIONAL, GlobalVerdictEvaluator.evaluate(sixOfTen, localSuccess = false))
        val oneFailed = listOf(probe(false), probe(true), probe(true))
        assertEquals(GlobalVerdict.REGIONAL, GlobalVerdictEvaluator.evaluate(oneFailed, localSuccess = true))
    }

    @Test
    fun `all probes succeed but local fails means local network issue`() {
        val allOk = List(5) { probe(true) }
        assertEquals(GlobalVerdict.LOCAL_NETWORK, GlobalVerdictEvaluator.evaluate(allOk, localSuccess = false))
    }

    @Test
    fun `all probes succeed and local succeeds is normal`() {
        val allOk = List(5) { probe(true) }
        assertEquals(GlobalVerdict.NORMAL, GlobalVerdictEvaluator.evaluate(allOk, localSuccess = true))
        // localSuccess null (belum dicek) tetap normal bila semua probe sukses.
        assertEquals(GlobalVerdict.NORMAL, GlobalVerdictEvaluator.evaluate(allOk, localSuccess = null))
    }

    @Test
    fun `empty probes gives no data`() {
        assertEquals(GlobalVerdict.NO_DATA, GlobalVerdictEvaluator.evaluate(emptyList(), localSuccess = false))
    }

    @Test
    fun `summary mentions host and counts`() {
        val probes = List(5) { probe(false) }
        val text = GlobalVerdictEvaluator.summary(
            GlobalVerdict.DOWN_FOR_EVERYONE, "blog.example.org", localSuccess = false, probes = probes,
        )
        assertTrue(text.contains("blog.example.org"))
        assertTrue(text.contains("5 dari 5"))
        assertEquals("Down untuk semua orang", GlobalVerdict.DOWN_FOR_EVERYONE.title)
    }

    @Test
    fun `average latency ignores failed probes without latency`() {
        val probes = listOf(probe(true, 100.0), probe(true, 200.0), probe(false, null))
        assertEquals(150.0, GlobalVerdictEvaluator.averageLatencyMs(probes)!!, 0.001)
        assertNull(GlobalVerdictEvaluator.averageLatencyMs(listOf(probe(false, null))))
    }
}
