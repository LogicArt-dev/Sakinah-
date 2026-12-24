package com.logicart.sakinah.core.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.TimeZone

class PrayerEngineTest {

    private val engine = PrayerEngine()

    private fun <T> withCairoTimeZone(block: () -> T): T {
        val original = TimeZone.getDefault()
        return try {
            TimeZone.setDefault(TimeZone.getTimeZone("Africa/Cairo"))
            block()
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun `cairo 2024-01-15 prayer times are reasonable`() = withCairoTimeZone {
        val times = engine.calculate(
            30.0444, 31.2357,
            LocalDate.of(2024, 1, 15),
            PrayerMethod.EGYPTIAN, AsrMadhab.SHAFI
        )
        val fajrHour = times.fajr.toLocalTime().hour
        val dhuhrHour = times.dhuhr.toLocalTime().hour
        val maghribHour = times.maghrib.toLocalTime().hour
        val ishaHour = times.isha.toLocalTime().hour
        assertTrue("Fajr hour $fajrHour should be 4-6", fajrHour in 4..6)
        assertTrue("Dhuhr hour $dhuhrHour should be 11-13", dhuhrHour in 11..13)
        assertTrue("Maghrib hour $maghribHour should be 16-18", maghribHour in 16..18)
        assertTrue("Isha hour $ishaHour should be 18-20", ishaHour in 18..20)
    }

    @Test
    fun `prayer order is correct`() = withCairoTimeZone {
        val times = engine.calculate(
            30.0444, 31.2357,
            LocalDate.of(2024, 6, 15),
            PrayerMethod.EGYPTIAN, AsrMadhab.SHAFI
        )
        assertTrue(times.fajr.isBefore(times.sunrise))
        assertTrue(times.sunrise.isBefore(times.dhuhr))
        assertTrue(times.dhuhr.isBefore(times.asr))
        assertTrue(times.asr.isBefore(times.maghrib))
        assertTrue(times.maghrib.isBefore(times.isha))
    }

    @Test
    fun `all 12 methods produce valid times for Cairo`() = withCairoTimeZone {
        val date = LocalDate.of(2024, 6, 15)
        assertEquals(12, PrayerMethod.entries.size)
        PrayerMethod.entries.forEach { method ->
            val times = engine.calculate(
                30.0444, 31.2357, date, method, AsrMadhab.SHAFI
            )
            assertTrue("$method: fajr < dhuhr", times.fajr.isBefore(times.dhuhr))
            assertTrue("$method: dhuhr < asr", times.dhuhr.isBefore(times.asr))
            assertTrue("$method: asr < maghrib", times.asr.isBefore(times.maghrib))
            assertTrue("$method: dhuhr < isha", times.dhuhr.isBefore(times.isha))
        }
    }

    @Test
    fun `hanafi asr is later than shafi asr`() = withCairoTimeZone {
        val date = LocalDate.of(2024, 6, 15)
        val shafi = engine.calculate(30.0444, 31.2357, date, PrayerMethod.EGYPTIAN, AsrMadhab.SHAFI)
        val hanafi = engine.calculate(30.0444, 31.2357, date, PrayerMethod.EGYPTIAN, AsrMadhab.HANAFI)
        assertTrue("Hanafi asr should be after Shafi", hanafi.asr.isAfter(shafi.asr))
    }

    @Test
    fun `next prayer during morning is Dhuhr`() = withCairoTimeZone {
        val now = LocalDateTime.of(2024, 1, 15, 10, 0)
        val next = engine.nextPrayer(
            30.0444, 31.2357, now,
            PrayerMethod.EGYPTIAN, AsrMadhab.SHAFI
        )
        assertEquals(PrayerName.DHUHR, next.prayer)
        assertFalse(next.isTomorrow)
    }

    @Test
    fun `next prayer after isha returns tomorrow fajr`() = withCairoTimeZone {
        val now = LocalDateTime.of(2024, 1, 15, 23, 30)
        val next = engine.nextPrayer(
            30.0444, 31.2357, now,
            PrayerMethod.EGYPTIAN, AsrMadhab.SHAFI
        )
        assertEquals(PrayerName.FAJR, next.prayer)
        assertTrue(next.isTomorrow)
    }

    @Test
    fun `locations at different latitudes work`() {
        val times1 = engine.calculate(
            51.5074, -0.1278, LocalDate.of(2024, 6, 15),
            PrayerMethod.MUSLIM_WORLD_LEAGUE, AsrMadhab.SHAFI
        )
        val times2 = engine.calculate(
            -6.2088, 106.8456, LocalDate.of(2024, 6, 15),
            PrayerMethod.KARACHI, AsrMadhab.SHAFI
        )
        assertNotNull(times1.fajr)
        assertNotNull(times2.fajr)
    }
}
