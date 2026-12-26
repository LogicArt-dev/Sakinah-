package com.logicart.sakinah.core.notifications

import com.logicart.sakinah.core.data.prefs.EidAdhaTakbeerFrequency
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.utils.IslamicDateHelper
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import kotlin.math.abs

data class ScheduledTakbeerTrigger(
    val isAdha: Boolean,
    val requestCode: Int,
    val triggerMillis: Long
)

object EidTakbeerCalculator {

    const val HORIZON_DAYS = 7
    const val MIN_ADHAN_GAP_MINUTES = 6L
    const val REQUEST_CODE_BASE = 10000

    fun isEidFitrTakbeerPeriod(date: LocalDate, hijriOffset: Int): Boolean {
        val hijri = IslamicDateHelper.hijriDateFor(date, hijriOffset)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val monthLength = hijri.lengthOfMonth()
        return (month == 9 && day >= monthLength) || (month == 10 && day in 1..3)
    }

    fun isEidAdhaTakbeerPeriod(date: LocalDate, hijriOffset: Int): Boolean {
        val hijri = IslamicDateHelper.hijriDateFor(date, hijriOffset)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        return month == 12 && day in 1..13
    }

    fun shiftAwayFromPrayers(
        candidate: LocalDateTime,
        times: PrayerTimesData,
        minGapMinutes: Long = MIN_ADHAN_GAP_MINUTES
    ): LocalDateTime {
        val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
        var shifted = candidate
        repeat(prayers.size) {
            val conflicting = prayers.firstOrNull { prayerTime ->
                abs(ChronoUnit.MINUTES.between(shifted, prayerTime)) < minGapMinutes
            } ?: return shifted
            shifted = conflicting.plusMinutes(minGapMinutes)
        }
        return shifted
    }

    fun computeDayCandidates(
        date: LocalDate,
        hijriOffset: Int,
        times: PrayerTimesData,
        fitrEnabled: Boolean,
        adhaEnabled: Boolean,
        adhaFrequency: EidAdhaTakbeerFrequency
    ): List<Pair<Boolean, LocalDateTime>> {
        val candidates = mutableListOf<Pair<Boolean, LocalDateTime>>()

        if (fitrEnabled && isEidFitrTakbeerPeriod(date, hijriOffset)) {
            val hijri = IslamicDateHelper.hijriDateFor(date, hijriOffset)
            val month = hijri.get(ChronoField.MONTH_OF_YEAR)
            val rawTimes = if (month == 9) {
                listOf(
                    times.maghrib.plusMinutes(10),
                    times.isha.plusMinutes(10)
                )
            } else {
                listOf(
                    times.fajr.plusMinutes(10),
                    times.sunrise.plusMinutes(25),
                    times.dhuhr.plusMinutes(10),
                    times.asr.plusMinutes(10),
                    times.maghrib.plusMinutes(10)
                )
            }
            rawTimes.forEach { t ->
                candidates.add(false to shiftAwayFromPrayers(t, times))
            }
        }

        if (adhaEnabled && isEidAdhaTakbeerPeriod(date, hijriOffset)) {
            val rawTimes = when (adhaFrequency) {
                EidAdhaTakbeerFrequency.AFTER_EACH_PRAYER -> listOf(
                    times.fajr.plusMinutes(10),
                    times.dhuhr.plusMinutes(10),
                    times.asr.plusMinutes(10),
                    times.maghrib.plusMinutes(10),
                    times.isha.plusMinutes(10)
                )
                EidAdhaTakbeerFrequency.EVERY_2_HOURS -> listOf(8, 10, 12, 14, 16, 18, 20)
                    .map { hour -> date.atTime(hour, 0) }
                EidAdhaTakbeerFrequency.ONCE_DAILY -> listOf(date.atTime(8, 0))
            }
            rawTimes.forEach { t ->
                candidates.add(true to shiftAwayFromPrayers(t, times))
            }
        }

        return candidates
    }

    fun computeTriggers(
        today: LocalDate,
        now: LocalDateTime,
        zone: ZoneId,
        hijriOffset: Int,
        fitrEnabled: Boolean,
        adhaEnabled: Boolean,
        adhaFrequency: EidAdhaTakbeerFrequency,
        timesProvider: (LocalDate) -> PrayerTimesData,
        horizonDays: Int = HORIZON_DAYS
    ): List<ScheduledTakbeerTrigger> {
        if (!fitrEnabled && !adhaEnabled) return emptyList()
        val results = mutableListOf<ScheduledTakbeerTrigger>()
        var nextCode = REQUEST_CODE_BASE
        for (dayOffset in 0 until horizonDays) {
            val date = today.plusDays(dayOffset.toLong())
            val fitrMatch = fitrEnabled && isEidFitrTakbeerPeriod(date, hijriOffset)
            val adhaMatch = adhaEnabled && isEidAdhaTakbeerPeriod(date, hijriOffset)
            if (!fitrMatch && !adhaMatch) continue

            val times = timesProvider(date)
            val candidates = computeDayCandidates(
                date = date,
                hijriOffset = hijriOffset,
                times = times,
                fitrEnabled = fitrEnabled,
                adhaEnabled = adhaEnabled,
                adhaFrequency = adhaFrequency
            )
            candidates.forEach { (isAdha, triggerTime) ->
                if (triggerTime.isAfter(now) && nextCode <= REQUEST_CODE_BASE + 190) {
                    results.add(
                        ScheduledTakbeerTrigger(
                            isAdha = isAdha,
                            requestCode = nextCode++,
                            triggerMillis = triggerTime.atZone(zone).toInstant().toEpochMilli()
                        )
                    )
                }
            }
        }
        return results
    }
}
