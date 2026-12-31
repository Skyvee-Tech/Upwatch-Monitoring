package com.upwatch.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tes konversi warna HSV/hex untuk pemilih warna kustom Tema & Warna. */
class ColorPickerLogicTest {

    @Test
    fun `argb to hsv maps primary colors`() {
        assertEquals(HsvColor(0f, 1f, 1f), ColorPickerLogic.argbToHsv(0xFFFF0000L))
        assertEquals(HsvColor(120f, 1f, 1f), ColorPickerLogic.argbToHsv(0xFF00FF00L))
        assertEquals(HsvColor(240f, 1f, 1f), ColorPickerLogic.argbToHsv(0xFF0000FFL))
        assertEquals(HsvColor(0f, 0f, 1f), ColorPickerLogic.argbToHsv(0xFFFFFFFFL))
        assertEquals(HsvColor(0f, 0f, 0f), ColorPickerLogic.argbToHsv(0xFF000000L))
    }

    @Test
    fun `hsv to argb round trips opaque colors and clamps input`() {
        val colors = listOf(0xFFE5333AL, 0xFF22D3EEL, 0xFF3FB97AL, 0xFF8B5CF6L, 0xFFF5F5F5L)
        colors.forEach { argb ->
            val hsv = ColorPickerLogic.argbToHsv(argb)
            assertEquals(argb, ColorPickerLogic.hsvToArgb(hsv.hue, hsv.saturation, hsv.value))
        }
        assertEquals(0xFFFF0000L, ColorPickerLogic.hsvToArgb(360f, 1f, 1f))
        assertEquals(0xFF000000L, ColorPickerLogic.hsvToArgb(-30f, 2f, -1f))
    }

    @Test
    fun `normalize hex accepts long short and bare forms`() {
        assertEquals(0xFFE5333AL, ColorPickerLogic.normalizeHex("#E5333A"))
        assertEquals(0xFFE5333AL, ColorPickerLogic.normalizeHex("e5333a"))
        assertEquals(0xFFAABBCCL, ColorPickerLogic.normalizeHex("#abc"))
        assertEquals(0xFF000000L, ColorPickerLogic.normalizeHex(" #000 "))
        assertNull(ColorPickerLogic.normalizeHex(""))
        assertNull(ColorPickerLogic.normalizeHex("#12345"))
        assertNull(ColorPickerLogic.normalizeHex("#GGGGGG"))
    }

    @Test
    fun `hexOf formats six uppercase digits`() {
        assertEquals("#E5333A", ColorPickerLogic.hexOf(0xFFE5333AL))
        assertEquals("#000000", ColorPickerLogic.hexOf(0xFF000000L))
        assertEquals("#FFFFFF", ColorPickerLogic.hexOf(0xFFFFFFFFL))
    }
}
