package com.logicart.sakinah.core.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class ArabicNumeralsTest {

    @Test
    fun `converts all digits`() {
        assertEquals("٠١٢٣٤٥٦٧٨٩", ArabicNumerals.toArabicIndic("0123456789"))
    }

    @Test
    fun `preserves non-digits`() {
        assertEquals("abc", ArabicNumerals.toArabicIndic("abc"))
    }

    @Test
    fun `mixed string`() {
        assertEquals("سورة ١٢", ArabicNumerals.toArabicIndic("سورة 12"))
    }

    @Test
    fun `int conversion`() {
        assertEquals("٣٧", ArabicNumerals.toArabicIndic(37))
    }

    @Test
    fun `zero`() {
        assertEquals("٠", ArabicNumerals.toArabicIndic(0))
    }
}
