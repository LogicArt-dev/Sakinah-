package com.logicart.sakinah.core.notifications

import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.utils.IslamicDateHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class RamadanLogicTest {

    private val zone = ZoneId.of("UTC")

    private fun sampleTimes(date: LocalDate) = PrayerTimesData(
        date = date,
        fajr = date.atTime(4, 30),
        sunrise = date.atTime(6, 0),
        dhuhr = date.atTime(12, 5),
        asr = date.atTime(15, 30),
        maghrib = date.atTime(18, 15),
        isha = date.atTime(19, 35)
    )

    @Test
    fun `computeDayEventTimes derives Imsak, Iftar, and Qiyam accurately`() {
        val date = LocalDate.of(2026, 3, 1)
        val events = RamadanScheduler.computeDayEventTimes(
            times = sampleTimes(date),
            imsakMinutesBefore = 15,
            qiyamAfterIshaMinutes = 45
        )

        assertEquals(date.atTime(4, 15), events[RamadanScheduler.RamadanEventType.IMSAK])
        assertEquals(date.atTime(18, 15), events[RamadanScheduler.RamadanEventType.IFTAR])
        assertEquals(date.atTime(20, 20), events[RamadanScheduler.RamadanEventType.QIYAM])
    }

    @Test
    fun `computeTriggers schedules nothing on non-Ramadan day when manualForce is false`() {
        val nonRamadanDate = IslamicDateHelper.getRamadanDays(1447).first().gregorianDate.minusDays(20)
        val config = RamadanScheduler.RamadanScheduleConfig(
            auto = true,
            manualForce = false,
            hijriOffset = 0,
            imsakEnabled = true,
            imsakMinutesBefore = 10,
            iftarEnabled = true,
            qiyamEnabled = true,
            qiyamAfterIshaMinutes = 30
        )

        val triggers = RamadanScheduler.computeTriggers(
            today = nonRamadanDate,
            now = nonRamadanDate.atTime(3, 0),
            zone = zone,
            timesProvider = ::sampleTimes,
            config = config,
            horizonDays = 3
        )

        assertTrue(triggers.isEmpty())
    }

    @Test
    fun `computeTriggers schedules future Ramadan events when manualForce or in Ramadan`() {
        val ramadanDay = IslamicDateHelper.getRamadanDays(1447).first().gregorianDate
        val config = RamadanScheduler.RamadanScheduleConfig(
            auto = true,
            manualForce = false,
            hijriOffset = 0,
            imsakEnabled = true,
            imsakMinutesBefore = 10,
            iftarEnabled = true,
            qiyamEnabled = true,
            qiyamAfterIshaMinutes = 30
        )

        val triggers = RamadanScheduler.computeTriggers(
            today = ramadanDay,
            now = ramadanDay.atTime(12, 0), // Imsak today already passed; Iftar + Qiyam remain today, all 3 tomorrow
            zone = zone,
            timesProvider = ::sampleTimes,
            config = config,
            horizonDays = 2
        )

        assertEquals(5, triggers.size)
        assertFalse(triggers.any { it.dayOffset == 0 && it.event == RamadanScheduler.RamadanEventType.IMSAK })
        assertTrue(triggers.any { it.dayOffset == 0 && it.event == RamadanScheduler.RamadanEventType.IFTAR })
        assertTrue(triggers.any { it.dayOffset == 0 && it.event == RamadanScheduler.RamadanEventType.QIYAM })
        assertEquals(3, triggers.count { it.dayOffset == 1 })
    }
}
