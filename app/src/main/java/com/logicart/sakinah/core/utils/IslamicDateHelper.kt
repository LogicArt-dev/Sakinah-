package com.logicart.sakinah.core.utils

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.util.Locale

data class RamadanDayDate(
    val dayNumber: Int,
    val hijriDate: HijrahDate,
    val gregorianDate: LocalDate
)

object IslamicDateHelper {

    val arabicMonths: List<String> = listOf(
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة"
    )

    val englishMonths: List<String> = listOf(
        "Muharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Jumada al-Ula",
        "Jumada al-Akhirah",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    private val gregorianEnFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    private val gregorianArMonthFormatter = DateTimeFormatter.ofPattern("MMMM", Locale.forLanguageTag("ar"))
    private val shortGregorianEnFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val shortGregorianArFormatter = DateTimeFormatter.ofPattern("MMM", Locale.forLanguageTag("ar"))

    fun hijriDateFor(
        gregorian: LocalDate = LocalDate.now(),
        dayOffset: Int = 0
    ): HijrahDate {
        val base = HijrahDate.from(gregorian)
        val clampedOffset = dayOffset.coerceIn(-2, 2).toLong()
        return if (clampedOffset == 0L) base else base.plus(clampedOffset, ChronoUnit.DAYS)
    }

    fun isFriday(date: LocalDate = LocalDate.now()): Boolean =
        date.dayOfWeek == DayOfWeek.FRIDAY

    fun isRamadan(
        date: LocalDate = LocalDate.now(),
        dayOffset: Int = 0
    ): Boolean {
        val hijri = hijriDateFor(date, dayOffset)
        return hijri.get(ChronoField.MONTH_OF_YEAR) == 9
    }

    fun hijriYear(date: LocalDate = LocalDate.now(), dayOffset: Int = 0): Int =
        hijriDateFor(date, dayOffset).get(ChronoField.YEAR)

    fun hijriMonth(date: LocalDate = LocalDate.now(), dayOffset: Int = 0): Int =
        hijriDateFor(date, dayOffset).get(ChronoField.MONTH_OF_YEAR)

    fun hijriDayOfMonth(date: LocalDate = LocalDate.now(), dayOffset: Int = 0): Int =
        hijriDateFor(date, dayOffset).get(ChronoField.DAY_OF_MONTH)

    fun currentOrNextRamadanYear(
        today: LocalDate = LocalDate.now(),
        dayOffset: Int = 0
    ): Int {
        val hijri = hijriDateFor(today, dayOffset)
        val year = hijri.get(ChronoField.YEAR)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        return if (month <= 9) year else year + 1
    }

    fun getRamadanDays(hijriYear: Int): List<RamadanDayDate> {
        val firstDay = HijrahChronology.INSTANCE.date(hijriYear, 9, 1)
        val length = firstDay.lengthOfMonth()
        return (1..length).map { day ->
            val hDate = HijrahChronology.INSTANCE.date(hijriYear, 9, day)
            val gDate = LocalDate.from(hDate)
            RamadanDayDate(
                dayNumber = day,
                hijriDate = hDate,
                gregorianDate = gDate
            )
        }
    }

    fun formatHijri(
        gregorian: LocalDate = LocalDate.now(),
        dayOffset: Int = 0,
        isArabic: Boolean
    ): String {
        val hijri = hijriDateFor(gregorian, dayOffset)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val year = hijri.get(ChronoField.YEAR)
        val weekday = weekdayLabel(gregorian.dayOfWeek, isArabic)
        return if (isArabic) {
            val monthName = arabicMonths.getOrElse(month - 1) { "" }
            "$weekday، ${ArabicNumerals.toArabicIndic(day)} $monthName ${ArabicNumerals.toArabicIndic(year)} هـ"
        } else {
            val monthName = englishMonths.getOrElse(month - 1) { "" }
            "$weekday, $day $monthName $year AH"
        }
    }

    fun formatHijriShort(hijri: HijrahDate, isArabic: Boolean): String {
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        return if (isArabic) {
            val monthName = arabicMonths.getOrElse(month - 1) { "" }
            "${ArabicNumerals.toArabicIndic(day)} $monthName"
        } else {
            val monthName = englishMonths.getOrElse(month - 1) { "" }
            "$day $monthName"
        }
    }

    fun formatGregorian(
        gregorian: LocalDate = LocalDate.now(),
        isArabic: Boolean
    ): String {
        return if (isArabic) {
            val day = ArabicNumerals.toArabicIndic(gregorian.dayOfMonth)
            val month = gregorian.format(gregorianArMonthFormatter)
            val year = ArabicNumerals.toArabicIndic(gregorian.year)
            "$day $month $year م"
        } else {
            gregorian.format(gregorianEnFormatter)
        }
    }

    fun formatGregorianShort(gregorian: LocalDate, isArabic: Boolean): String {
        return if (isArabic) {
            val day = ArabicNumerals.toArabicIndic(gregorian.dayOfMonth)
            val month = gregorian.format(shortGregorianArFormatter)
            "$day $month"
        } else {
            gregorian.format(shortGregorianEnFormatter)
        }
    }

    fun weekdayLabel(dayOfWeek: DayOfWeek, isArabic: Boolean): String {
        return if (isArabic) {
            when (dayOfWeek) {
                DayOfWeek.MONDAY -> "الاثنين"
                DayOfWeek.TUESDAY -> "الثلاثاء"
                DayOfWeek.WEDNESDAY -> "الأربعاء"
                DayOfWeek.THURSDAY -> "الخميس"
                DayOfWeek.FRIDAY -> "الجمعة"
                DayOfWeek.SATURDAY -> "السبت"
                DayOfWeek.SUNDAY -> "الأحد"
            }
        } else {
            when (dayOfWeek) {
                DayOfWeek.MONDAY -> "Monday"
                DayOfWeek.TUESDAY -> "Tuesday"
                DayOfWeek.WEDNESDAY -> "Wednesday"
                DayOfWeek.THURSDAY -> "Thursday"
                DayOfWeek.FRIDAY -> "Friday"
                DayOfWeek.SATURDAY -> "Saturday"
                DayOfWeek.SUNDAY -> "Sunday"
            }
        }
    }
}
