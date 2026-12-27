package com.logicart.sakinah.core.occasions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.temporal.TemporalAdjusters

class OccasionEngineTest {

    @Test
    fun `detects all hijri occasions accurately`() {
        assertEquals(
            Occasion.RAMADAN,
            OccasionEngine.detectForHijri(hijriMonth = 9, hijriDay = 15, isFriday = false).primaryOccasion
        )
        assertEquals(
            Occasion.EID_FITR,
            OccasionEngine.detectForHijri(hijriMonth = 10, hijriDay = 1, isFriday = false).primaryOccasion
        )
        assertEquals(
            Occasion.EID_FITR,
            OccasionEngine.detectForHijri(hijriMonth = 10, hijriDay = 3, isFriday = false).primaryOccasion
        )
        assertEquals(
            Occasion.ARAFAH,
            OccasionEngine.detectForHijri(hijriMonth = 12, hijriDay = 9, isFriday = false).primaryOccasion
        )
        assertEquals(
            Occasion.EID_ADHA,
            OccasionEngine.detectForHijri(hijriMonth = 12, hijriDay = 10, isFriday = false).primaryOccasion
        )
        assertEquals(
            Occasion.EID_ADHA,
            OccasionEngine.detectForHijri(hijriMonth = 12, hijriDay = 13, isFriday = false).primaryOccasion
        )
        assertEquals(
            Occasion.HIJRI_NEW_YEAR,
            OccasionEngine.detectForHijri(hijriMonth = 1, hijriDay = 1, isFriday = false).primaryOccasion
        )
        assertEquals(
            Occasion.ASHURA,
            OccasionEngine.detectForHijri(hijriMonth = 1, hijriDay = 10, isFriday = false).primaryOccasion
        )
        assertEquals(
            Occasion.FRIDAY,
            OccasionEngine.detectForHijri(hijriMonth = 5, hijriDay = 14, isFriday = true).primaryOccasion
        )
        assertEquals(
            Occasion.NONE,
            OccasionEngine.detectForHijri(hijriMonth = 5, hijriDay = 14, isFriday = false).primaryOccasion
        )
    }

    @Test
    fun `combined friday state preserves primary occasion and isFriday flag`() {
        val ramadanFriday = OccasionEngine.detectForHijri(hijriMonth = 9, hijriDay = 7, isFriday = true)
        assertEquals(Occasion.RAMADAN, ramadanFriday.primaryOccasion)
        assertTrue(ramadanFriday.isFriday)

        val eidFriday = OccasionEngine.detectForHijri(hijriMonth = 10, hijriDay = 1, isFriday = true)
        assertEquals(Occasion.EID_FITR, eidFriday.primaryOccasion)
        assertTrue(eidFriday.isFriday)
    }

    @Test
    fun `legacy preference toggles do not suppress automatic occasions`() {
        val masterOff = OccasionEngine.detectForHijri(
            hijriMonth = 9,
            hijriDay = 10,
            isFriday = true,
            prefs = OccasionPrefs(masterEnabled = false)
        )
        assertEquals(Occasion.RAMADAN, masterOff.primaryOccasion)
        assertTrue(masterOff.isFriday)

        val ramadanOffOnFriday = OccasionEngine.detectForHijri(
            hijriMonth = 9,
            hijriDay = 10,
            isFriday = true,
            prefs = OccasionPrefs(ramadanEnabled = false)
        )
        assertEquals(Occasion.RAMADAN, ramadanOffOnFriday.primaryOccasion)
        assertTrue(ramadanOffOnFriday.isFriday)

        val eidFitrOff = OccasionEngine.detectForHijri(
            hijriMonth = 10,
            hijriDay = 1,
            isFriday = false,
            prefs = OccasionPrefs(eidFitrEnabled = false)
        )
        assertEquals(Occasion.EID_FITR, eidFitrOff.primaryOccasion)

        val eidAdhaOff = OccasionEngine.detectForHijri(
            hijriMonth = 12,
            hijriDay = 10,
            isFriday = false,
            prefs = OccasionPrefs(eidAdhaEnabled = false)
        )
        assertEquals(Occasion.EID_ADHA, eidAdhaOff.primaryOccasion)

        val arafahOff = OccasionEngine.detectForHijri(
            hijriMonth = 12,
            hijriDay = 9,
            isFriday = false,
            prefs = OccasionPrefs(otherEnabled = false)
        )
        assertEquals(Occasion.ARAFAH, arafahOff.primaryOccasion)
    }

    @Test
    fun `manual ramadan force is ignored and hijri date governs occasions`() {
        val eidFitrState = OccasionEngine.detectForHijri(
            hijriMonth = 10,
            hijriDay = 1,
            isFriday = false,
            manualRamadanForce = true
        )
        assertEquals(Occasion.EID_FITR, eidFitrState.primaryOccasion)

        val regularDayWithManualForce = OccasionEngine.detectForHijri(
            hijriMonth = 4,
            hijriDay = 12,
            isFriday = false,
            manualRamadanForce = true
        )
        assertEquals(Occasion.NONE, regularDayWithManualForce.primaryOccasion)
    }

    @Test
    fun `detect resolves gregorian to hijri date with offset`() {
        val firstRamadanGregorian = LocalDate.from(HijrahChronology.INSTANCE.date(1447, 9, 1))
        val dayBeforeRamadan = firstRamadanGregorian.minusDays(1)

        val withoutOffset = OccasionEngine.detect(date = dayBeforeRamadan, hijriOffset = 0)
        assertFalse(withoutOffset.primaryOccasion == Occasion.RAMADAN)

        val withPlusOneOffset = OccasionEngine.detect(date = dayBeforeRamadan, hijriOffset = 1)
        assertEquals(Occasion.RAMADAN, withPlusOneOffset.primaryOccasion)

        val nonSpecialFriday = LocalDate.from(HijrahChronology.INSTANCE.date(1447, 5, 10))
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
        val fridayState = OccasionEngine.detect(date = nonSpecialFriday)
        assertTrue(fridayState.isFriday)
    }
}
