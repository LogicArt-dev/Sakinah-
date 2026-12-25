package com.logicart.sakinah.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class SalawatSchedulerTest {

    private val zone = ZoneId.of("UTC")
    private val testDate = LocalDate.of(2026, 5, 1)

    @Test
    fun `findNextTriggerMillis snaps to window start when before startHour`() {
        val earlyMillis = testDate.atTime(5, 30).atZone(zone).toInstant().toEpochMilli()
        val expectedMillis = testDate.atTime(8, 0).atZone(zone).toInstant().toEpochMilli()

        val actual = SalawatRandomScheduler.findNextTriggerMillis(
            nowMillis = earlyMillis,
            zone = zone,
            intervalMinutes = 15,
            startHour = 8,
            endHour = 22
        )

        assertEquals(expectedMillis, actual)
    }

    @Test
    fun `findNextTriggerMillis adds configured minutes inside active window`() {
        val intervals = listOf(3, 5, 10, 15, 30, 60)
        val midDayMillis = testDate.atTime(12, 10).atZone(zone).toInstant().toEpochMilli()

        intervals.forEach { interval ->
            val actual = SalawatRandomScheduler.findNextTriggerMillis(
                nowMillis = midDayMillis,
                zone = zone,
                intervalMinutes = interval,
                startHour = 8,
                endHour = 22
            )
            val expected = midDayMillis + interval * 60_000L
            assertEquals("Interval $interval min mismatch", expected, actual)
        }
    }

    @Test
    fun `findNextTriggerMillis rolls over to tomorrow startHour when past window or next step exceeds endHour`() {
        val lateNightMillis = testDate.atTime(23, 30).atZone(zone).toInstant().toEpochMilli()
        val nextMillis = SalawatRandomScheduler.findNextTriggerMillis(
            nowMillis = lateNightMillis,
            zone = zone,
            intervalMinutes = 15,
            startHour = 8,
            endHour = 22
        )
        val expectedTomorrow = testDate.plusDays(1).atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expectedTomorrow, nextMillis)
        assertTrue(nextMillis > lateNightMillis)

        // Near window end (21:50 + 15 min = 22:05 > 22:00) -> rolls over to tomorrow 09:00
        val nearEndMillis = testDate.atTime(21, 50).atZone(zone).toInstant().toEpochMilli()
        val nearEndNext = SalawatRandomScheduler.findNextTriggerMillis(
            nowMillis = nearEndMillis,
            zone = zone,
            intervalMinutes = 15,
            startHour = 9,
            endHour = 22
        )
        val expectedCustomTomorrow = testDate.plusDays(1).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expectedCustomTomorrow, nearEndNext)
        assertEquals(testDate.plusDays(1), Instant.ofEpochMilli(nearEndNext).atZone(zone).toLocalDate())
    }
}
