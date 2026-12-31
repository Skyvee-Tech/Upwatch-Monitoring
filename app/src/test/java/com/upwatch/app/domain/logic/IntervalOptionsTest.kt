package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tes aturan interval default v2 (Flying Card Interval Default 33/37). */
class IntervalOptionsTest {

    @Test
    fun `preset list and descriptions follow design`() {
        assertEquals(listOf(1, 5, 15, 30), IntervalOptionsLogic.PresetMinutes)
        assertEquals("1 menit", IntervalOptionsLogic.presetTitle(1))
        assertEquals("Real-time \u00b7 Konsumsi data tinggi", IntervalOptionsLogic.presetDescription(1))
        assertEquals("Responsif \u00b7 Direkomendasikan", IntervalOptionsLogic.presetDescription(5))
        assertEquals("Seimbang \u00b7 Hemat baterai", IntervalOptionsLogic.presetDescription(15))
        assertEquals("Ringan \u00b7 Cek berkala", IntervalOptionsLogic.presetDescription(30))
        assertEquals("", IntervalOptionsLogic.presetDescription(60))
    }

    @Test
    fun `default minutes range is one to 1440`() {
        assertFalse(IntervalOptionsLogic.isValidDefaultMinutes(0))
        assertTrue(IntervalOptionsLogic.isValidDefaultMinutes(1))
        assertTrue(IntervalOptionsLogic.isValidDefaultMinutes(1440))
        assertFalse(IntervalOptionsLogic.isValidDefaultMinutes(1441))
    }

    @Test
    fun `display label converts whole hours`() {
        assertEquals("15 menit", IntervalOptionsLogic.displayLabel(15))
        assertEquals("90 menit", IntervalOptionsLogic.displayLabel(90))
        assertEquals("1 jam", IntervalOptionsLogic.displayLabel(60))
        assertEquals("24 jam", IntervalOptionsLogic.displayLabel(1440))
    }

    @Test
    fun `fromMinutes returns hours only for whole hours`() {
        assertEquals(CustomInterval(1, IntervalUnit.HOURS), IntervalOptionsLogic.fromMinutes(60))
        assertEquals(CustomInterval(2, IntervalUnit.HOURS), IntervalOptionsLogic.fromMinutes(120))
        assertEquals(CustomInterval(90, IntervalUnit.MINUTES), IntervalOptionsLogic.fromMinutes(90))
        assertEquals(CustomInterval(15, IntervalUnit.MINUTES), IntervalOptionsLogic.fromMinutes(15))
    }

    @Test
    fun `customToMinutes rounds seconds up and validates bounds`() {
        assertNull(IntervalOptionsLogic.customToMinutes(0, IntervalUnit.MINUTES))
        assertNull(IntervalOptionsLogic.customToMinutes(1441, IntervalUnit.MINUTES))
        assertNull(IntervalOptionsLogic.customToMinutes(25, IntervalUnit.HOURS))
        assertEquals(1, IntervalOptionsLogic.customToMinutes(1, IntervalUnit.SECONDS))
        assertEquals(1, IntervalOptionsLogic.customToMinutes(30, IntervalUnit.SECONDS))
        assertEquals(2, IntervalOptionsLogic.customToMinutes(90, IntervalUnit.SECONDS))
        assertEquals(60, IntervalOptionsLogic.customToMinutes(1, IntervalUnit.HOURS))
        assertEquals(1440, IntervalOptionsLogic.customToMinutes(24, IntervalUnit.HOURS))
        assertEquals(1440, IntervalOptionsLogic.customToMinutes(1440, IntervalUnit.MINUTES))
    }

    @Test
    fun `per day estimate uses saved minutes so rounded seconds stay honest`() {
        assertEquals(144, IntervalOptionsLogic.perDayCount(10, IntervalUnit.MINUTES))
        assertEquals(24, IntervalOptionsLogic.perDayCount(1, IntervalUnit.HOURS))
        assertEquals(1, IntervalOptionsLogic.perDayCount(24, IntervalUnit.HOURS))
        // 30 detik disimpan sebagai 1 menit, jadi estimasinya 1440x/hari, bukan 2880x.
        assertEquals(1440, IntervalOptionsLogic.perDayCount(30, IntervalUnit.SECONDS))
        assertEquals(0, IntervalOptionsLogic.perDayCount(0, IntervalUnit.SECONDS))
        assertEquals(0, IntervalOptionsLogic.perDayCount(25, IntervalUnit.HOURS))
    }

    @Test
    fun `custom summary matches design format and rejects overflow`() {
        assertEquals("10 menit \u00b7 144x/hari", IntervalOptionsLogic.customSummary(10, IntervalUnit.MINUTES))
        assertEquals("30 detik \u00b7 1.440x/hari", IntervalOptionsLogic.customSummary(30, IntervalUnit.SECONDS))
        assertEquals("2 jam \u00b7 12x/hari", IntervalOptionsLogic.customSummary(2, IntervalUnit.HOURS))
        assertNull(IntervalOptionsLogic.customSummary(0, IntervalUnit.MINUTES))
        assertNull(IntervalOptionsLogic.customSummary(1441, IntervalUnit.MINUTES))
        assertNull(IntervalOptionsLogic.customSummary(25, IntervalUnit.HOURS))
    }

    @Test
    fun `formatCount uses dot thousands separator`() {
        assertEquals("0", IntervalOptionsLogic.formatCount(0))
        assertEquals("144", IntervalOptionsLogic.formatCount(144))
        assertEquals("1.440", IntervalOptionsLogic.formatCount(1440))
        assertEquals("86.400", IntervalOptionsLogic.formatCount(86400))
    }
}
