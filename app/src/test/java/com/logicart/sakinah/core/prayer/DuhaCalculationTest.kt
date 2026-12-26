package com.logicart.sakinah.core.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DuhaCalculationTest {

    private val engine = PrayerEngine()

    @Test
    fun `duha window starts 15 minutes after sunrise and ends 5 minutes before dhuhr`() {
        val times = engine.calculate(
            latitude = 30.0444,
            longitude = 31.2357,
            date = LocalDate.of(2025, 4, 1),
            method = PrayerMethod.EGYPTIAN,
            madhab = AsrMadhab.SHAFI,
            zone = ZoneId.of("Africa/Cairo")
        )

        assertEquals(times.sunrise.plusMinutes(15), times.duhaStart)
        assertEquals(times.dhuhr.minusMinutes(5), times.duhaEnd)
        assertTrue(times.duhaStart.isBefore(times.duhaEnd))
    }
}
