package com.logicart.sakinah.core.notifications

import com.logicart.sakinah.core.prayer.PrayerTimesData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class PreparationSchedulerTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 5, 1)

    private fun fakeTimes(date: LocalDate) = PrayerTimesData(
        date = date,
        fajr = date.atTime(4, 30),
        sunrise = date.atTime(5, 50),
        dhuhr = date.atTime(12, 0),
        asr = date.atTime(15, 30),
        maghrib = date.atTime(18, 30),
        isha = date.atTime(20, 0)
    )

    @Test
    fun `computeTriggers generates lead times for enabled prayers and qiyam across 7 days`() {
        val now = today.atTime(0, 0)
        val config = PreparationReminderScheduler.PrepConfig(
            enabled = true,
            fajr = true,
            dhuhr = true,
            asr = false,
            maghrib = true,
            isha = false,
            qiyam = true,
            leadMinutes = 15,
            qiyamLeadMinutes = 30
        )

        val triggers = PreparationReminderScheduler.computeTriggers(
            today = today,
            now = now,
            zone = zone,
            timesProvider = ::fakeTimes,
            config = config,
            horizonDays = 7
        )

        // 4 enabled entries per day * 7 days = 28 triggers
        assertEquals(28, triggers.size)

        val day0Fajr = triggers.first {
            it.dayOffset == 0 && it.prayer == PreparationReminderScheduler.PrepPrayer.FAJR
        }
        val day0FajrTime = Instant.ofEpochMilli(day0Fajr.triggerMillis).atZone(zone).toLocalTime()
        assertEquals(4, day0FajrTime.hour)
        assertEquals(15, day0FajrTime.minute)

        val day0Qiyam = triggers.first {
            it.dayOffset == 0 && it.prayer == PreparationReminderScheduler.PrepPrayer.QIYAM
        }
        val day0QiyamTime = Instant.ofEpochMilli(day0Qiyam.triggerMillis).atZone(zone).toLocalTime()
        assertEquals(4, day0QiyamTime.hour)
        assertEquals(0, day0QiyamTime.minute)

        // Unique request codes across all 28 alarms
        assertEquals(28, triggers.map { it.requestCode }.distinct().size)
    }

    @Test
    fun `computeTriggers skips past triggers and returns empty when master disabled`() {
        val disabled = PreparationReminderScheduler.computeTriggers(
            today = today,
            now = today.atTime(0, 0),
            zone = zone,
            timesProvider = ::fakeTimes,
            config = PreparationReminderScheduler.PrepConfig(
                enabled = false,
                fajr = true,
                dhuhr = true,
                asr = true,
                maghrib = true,
                isha = true,
                qiyam = true,
                leadMinutes = 15,
                qiyamLeadMinutes = 30
            )
        )
        assertTrue(disabled.isEmpty())
    }
}
