package com.logicart.sakinah.core.notifications

import com.logicart.sakinah.core.data.prefs.SalawatIntensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

class SalawatSchedulerTest {

    private val zone = ZoneId.of("UTC")
    private val testDate = LocalDate.of(2026, 5, 1)

    @Test
    fun `computeDailySlots returns exact slot count within active hours for all intensities`() {
        SalawatIntensity.entries.forEach { intensity ->
            val slots = SalawatRandomScheduler.computeDailySlots(
                date = testDate,
                zone = zone,
                intensity = intensity,
                startHour = 8,
                endHour = 22,
                random = Random(42)
            )
            assertEquals(intensity.dailyCount, slots.size)

            val minMillis = testDate.atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
            val maxMillis = testDate.atTime(22, 0).atZone(zone).toInstant().toEpochMilli()
            assertTrue("Slots should be sorted", slots.zipWithNext().all { (a, b) -> a <= b })
            assertTrue("All slots inside window", slots.all { it in minMillis..maxMillis })
        }
    }

    @Test
    fun `findNextTriggerMillis rolls over to tomorrow when current time is past window`() {
        val lateNightMillis = testDate.atTime(23, 30).atZone(zone).toInstant().toEpochMilli()
        val nextMillis = SalawatRandomScheduler.findNextTriggerMillis(
            nowMillis = lateNightMillis,
            date = testDate,
            zone = zone,
            intensity = SalawatIntensity.MEDIUM,
            startHour = 8,
            endHour = 22,
            random = Random(10)
        )
        val scheduledDate = Instant.ofEpochMilli(nextMillis).atZone(zone).toLocalDate()
        assertEquals(testDate.plusDays(1), scheduledDate)
        assertTrue(nextMillis > lateNightMillis)
    }
}
