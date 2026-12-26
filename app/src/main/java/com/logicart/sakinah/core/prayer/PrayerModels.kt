package com.logicart.sakinah.core.prayer

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

enum class PrayerName { FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA }

data class PrayerTimesData(
    val date: LocalDate,
    val fajr: LocalDateTime,
    val sunrise: LocalDateTime,
    val dhuhr: LocalDateTime,
    val asr: LocalDateTime,
    val maghrib: LocalDateTime,
    val isha: LocalDateTime
) {
    val duhaStart: LocalDateTime
        get() = sunrise.plusMinutes(15)

    val duhaEnd: LocalDateTime
        get() = dhuhr.minusMinutes(5)
}

data class NextPrayerData(
    val prayer: PrayerName,
    val time: LocalDateTime,
    val remaining: Duration,
    val isTomorrow: Boolean
)
