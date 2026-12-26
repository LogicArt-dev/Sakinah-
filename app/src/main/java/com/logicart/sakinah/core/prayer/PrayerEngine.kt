package com.logicart.sakinah.core.prayer

import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerEngine @Inject constructor() {

    fun calculate(
        latitude: Double,
        longitude: Double,
        date: LocalDate,
        method: PrayerMethod,
        madhab: AsrMadhab,
        zone: ZoneId = ZoneId.systemDefault()
    ): PrayerTimesData {
        val coordinates = Coordinates(latitude, longitude)
        val params = method.toAdhanParameters().also {
            it.madhab = madhab.toAdhanMadhab()
        }
        val dateComponents = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val times = PrayerTimes(coordinates, dateComponents, params)

        fun java.util.Date.toLocal(): LocalDateTime =
            toInstant().atZone(zone).toLocalDateTime()

        return PrayerTimesData(
            date = date,
            fajr = times.fajr.toLocal(),
            sunrise = times.sunrise.toLocal(),
            dhuhr = times.dhuhr.toLocal(),
            asr = times.asr.toLocal(),
            maghrib = times.maghrib.toLocal(),
            isha = times.isha.toLocal()
        )
    }

    fun nextPrayer(
        latitude: Double,
        longitude: Double,
        now: LocalDateTime,
        method: PrayerMethod,
        madhab: AsrMadhab,
        zone: ZoneId = ZoneId.systemDefault()
    ): NextPrayerData {
        val today = calculate(latitude, longitude, now.toLocalDate(), method, madhab, zone)
        val candidates = listOf(
            PrayerName.FAJR to today.fajr,
            PrayerName.DHUHR to today.dhuhr,
            PrayerName.ASR to today.asr,
            PrayerName.MAGHRIB to today.maghrib,
            PrayerName.ISHA to today.isha
        )
        for ((name, time) in candidates) {
            if (time.isAfter(now)) {
                return NextPrayerData(
                    prayer = name,
                    time = time,
                    remaining = Duration.between(now, time),
                    isTomorrow = false
                )
            }
        }
        // All of today's prayers are past — return tomorrow's Fajr
        val tomorrow = calculate(latitude, longitude, now.toLocalDate().plusDays(1), method, madhab, zone)
        return NextPrayerData(
            prayer = PrayerName.FAJR,
            time = tomorrow.fajr,
            remaining = Duration.between(now, tomorrow.fajr),
            isTomorrow = true
        )
    }
}
