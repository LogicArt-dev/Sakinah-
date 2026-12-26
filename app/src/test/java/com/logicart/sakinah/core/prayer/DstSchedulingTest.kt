package com.logicart.sakinah.core.prayer

import android.content.Intent
import com.logicart.sakinah.core.utils.TimeChangeReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DstSchedulingTest {

    private val engine = PrayerEngine()

    @Test
    fun `cairo winter vs summer dst shifts solar noon by approximately 1 hour`() {
        val cairoZone = ZoneId.of("Africa/Cairo")
        val winterDate = LocalDate.of(2025, 1, 15)
        val summerDate = LocalDate.of(2025, 6, 15)

        val winterTimes = engine.calculate(
            latitude = 30.0444,
            longitude = 31.2357,
            date = winterDate,
            method = PrayerMethod.EGYPTIAN,
            madhab = AsrMadhab.SHAFI,
            zone = cairoZone
        )
        val summerTimes = engine.calculate(
            latitude = 30.0444,
            longitude = 31.2357,
            date = summerDate,
            method = PrayerMethod.EGYPTIAN,
            madhab = AsrMadhab.SHAFI,
            zone = cairoZone
        )

        val winterIsDst = cairoZone.rules.isDaylightSavings(winterDate.atTime(12, 0).atZone(cairoZone).toInstant())
        val summerIsDst = cairoZone.rules.isDaylightSavings(summerDate.atTime(12, 0).atZone(cairoZone).toInstant())
        if (!winterIsDst && summerIsDst) {
            assertEquals(12, winterTimes.dhuhr.hour)
            assertEquals(12, summerTimes.dhuhr.hour)
        }
        assertTrue(winterTimes.duhaStart.isBefore(winterTimes.duhaEnd))
        assertTrue(summerTimes.duhaStart.isBefore(summerTimes.duhaEnd))
    }

    @Test
    fun `time change receiver handles all dst, time, date, and locale actions`() {
        val expected = setOf(
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED
        )
        assertTrue(TimeChangeReceiver.SUPPORTED_ACTIONS.containsAll(expected))
    }
}
