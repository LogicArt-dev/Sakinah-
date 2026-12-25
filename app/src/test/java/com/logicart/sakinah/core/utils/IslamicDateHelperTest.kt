package com.logicart.sakinah.core.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.temporal.ChronoField

class IslamicDateHelperTest {

    @Test
    fun `isFriday detects Fridays accurately across week`() {
        val friday = LocalDate.of(2026, 5, 1) // 2026-05-01 is a Friday
        val thursday = LocalDate.of(2026, 4, 30)
        val saturday = LocalDate.of(2026, 5, 2)

        assertTrue(IslamicDateHelper.isFriday(friday))
        assertFalse(IslamicDateHelper.isFriday(thursday))
        assertFalse(IslamicDateHelper.isFriday(saturday))
    }

    @Test
    fun `hijriDateFor shifts forward and backward with offset clamping`() {
        val date = LocalDate.of(2026, 5, 1)
        val base = IslamicDateHelper.hijriDateFor(date, dayOffset = 0)
        val plusTwo = IslamicDateHelper.hijriDateFor(date, dayOffset = 2)
        val plusFiveClamped = IslamicDateHelper.hijriDateFor(date, dayOffset = 5)
        val minusTwo = IslamicDateHelper.hijriDateFor(date, dayOffset = -2)

        assertEquals(
            base.get(ChronoField.DAY_OF_MONTH) + 2,
            plusTwo.get(ChronoField.DAY_OF_MONTH)
        )
        assertEquals(plusTwo, plusFiveClamped)
        assertEquals(
            base.get(ChronoField.DAY_OF_MONTH) - 2,
            minusTwo.get(ChronoField.DAY_OF_MONTH)
        )
    }

    @Test
    fun `isRamadan and getRamadanDays match Umm al Qura month 9`() {
        val ramadanDays = IslamicDateHelper.getRamadanDays(1447)
        assertTrue("Ramadan length should be 29 or 30 days", ramadanDays.size in 29..30)
        assertEquals((1..ramadanDays.size).toList(), ramadanDays.map { it.dayNumber })

        val firstDayGregorian = ramadanDays.first().gregorianDate
        val dayBefore = firstDayGregorian.minusDays(1)

        assertTrue(IslamicDateHelper.isRamadan(firstDayGregorian, dayOffset = 0))
        assertFalse(IslamicDateHelper.isRamadan(dayBefore, dayOffset = 0))
        // +1 sighting offset puts dayBefore into Ramadan
        assertTrue(IslamicDateHelper.isRamadan(dayBefore, dayOffset = 1))
    }

    @Test
    fun `formatHijri produces distinct Arabic and English output`() {
        val date = LocalDate.of(2026, 5, 1)
        val en = IslamicDateHelper.formatHijri(date, dayOffset = 0, isArabic = false)
        val ar = IslamicDateHelper.formatHijri(date, dayOffset = 0, isArabic = true)

        assertTrue(en.contains("Friday"))
        assertTrue(en.contains("AH"))
        assertTrue(ar.contains("الجمعة"))
        assertTrue(ar.contains("هـ"))
    }
}
