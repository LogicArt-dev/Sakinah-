package com.logicart.sakinah.core.prayer

import android.content.Context
import android.content.res.Configuration
import com.logicart.sakinah.R
import com.logicart.sakinah.core.utils.IslamicDateHelper
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale

data class PrayerLabelSet(
    val fajr: String,
    val dhuhr: String,
    val jumuah: String,
    val asr: String,
    val maghrib: String,
    val isha: String
) {
    companion object {
        fun fromContext(context: Context): PrayerLabelSet = PrayerLabelSet(
            fajr = context.getString(R.string.prayer_fajr),
            dhuhr = context.getString(R.string.prayer_dhuhr),
            jumuah = context.getString(R.string.prayer_jumuah),
            asr = context.getString(R.string.prayer_asr),
            maghrib = context.getString(R.string.prayer_maghrib),
            isha = context.getString(R.string.prayer_isha)
        )
    }
}

data class FormattedPrayerItem(
    val prayer: PrayerName,
    val label: String,
    val time: LocalDateTime,
    val formattedTime: String,
    val isNext: Boolean
)

data class PrayerScheduleSnapshot(
    val isArabic: Boolean,
    val compactDate: String,
    val nextPrayer: PrayerName,
    val nextPrayerLabel: String,
    val nextPrayerTime: LocalDateTime,
    val nextPrayerFormattedTime: String,
    val remainingMillis: Long,
    val countdownText: String,
    val heroSingleLine: String,
    val prayers: List<FormattedPrayerItem>
)

/**
 * Single unified formatter for Ongoing Prayers Notification & Home Screen Widget.
 * Guarantees:
 * - Western digits (0-9) everywhere for consistent times, dates, and countdowns
 * - 12-hour format with Arabic ص/م in Arabic locale and AM/PM in English
 * - Friday Dhuhr localized as Jumu'ah / الجمعة
 * - Zero duplicate summary lines
 */
object PrayerDisplayFormatter {

    private val timeFormatterEn: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

    private val gregorianEnShortFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    private val gregorianArMonthFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM", Locale.forLanguageTag("ar"))

    fun formatTime12Hour(time: LocalDateTime, isArabic: Boolean): String {
        val raw = time.format(timeFormatterEn)
        return if (isArabic) {
            raw.replace("AM", "ص").replace("PM", "م")
        } else {
            raw
        }
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis.coerceAtLeast(0L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours >= 1L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun computeRemainingMillis(
        now: LocalDateTime,
        target: LocalDateTime,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val nowInstant = now.atZone(zone).toInstant()
        val targetInstant = target.atZone(zone).toInstant()
        return Duration.between(nowInstant, targetInstant).toMillis().coerceAtLeast(0L)
    }

    fun computeChronometerBase(elapsedRealtimeMs: Long, remainingMillis: Long): Long =
        elapsedRealtimeMs + remainingMillis.coerceAtLeast(0L)

    fun prayerLabel(
        prayer: PrayerName,
        date: LocalDate,
        labels: PrayerLabelSet
    ): String = when (prayer) {
        PrayerName.FAJR -> labels.fajr
        PrayerName.SUNRISE -> labels.fajr
        PrayerName.DHUHR -> if (date.dayOfWeek == DayOfWeek.FRIDAY) labels.jumuah else labels.dhuhr
        PrayerName.ASR -> labels.asr
        PrayerName.MAGHRIB -> labels.maghrib
        PrayerName.ISHA -> labels.isha
    }

    /**
     * Compact Hijri + Gregorian date using Western digits (0-9) so numbers never mix
     * between Arabic-Indic dates and Western prayer times/countdown.
     */
    fun formatCompactDate(
        gregorianDate: LocalDate,
        hijriOffset: Int,
        isArabic: Boolean
    ): String {
        val hijri = IslamicDateHelper.hijriDateFor(gregorianDate, hijriOffset)
        val hDay = hijri.get(ChronoField.DAY_OF_MONTH)
        val hMonth = hijri.get(ChronoField.MONTH_OF_YEAR)
        val hYear = hijri.get(ChronoField.YEAR)
        return if (isArabic) {
            val hMonthName = IslamicDateHelper.arabicMonths.getOrElse(hMonth - 1) { "" }
            val gMonthName = gregorianDate.format(gregorianArMonthFormatter)
            "$hDay $hMonthName $hYear هـ • ${gregorianDate.dayOfMonth} $gMonthName"
        } else {
            val hMonthName = IslamicDateHelper.englishMonths.getOrElse(hMonth - 1) { "" }
            val gShort = gregorianDate.format(gregorianEnShortFormatter)
            "$hDay $hMonthName $hYear • $gShort"
        }
    }

    fun buildHeroSingleLine(
        nextLabelPrefix: String,
        nextPrayerLabel: String,
        nextPrayerFormattedTime: String
    ): String = "$nextLabelPrefix: $nextPrayerLabel • $nextPrayerFormattedTime"

    fun resolveSchedule(
        now: LocalDateTime,
        zone: ZoneId,
        todayTimes: PrayerTimesData,
        tomorrowTimes: PrayerTimesData,
        hijriOffset: Int,
        labels: PrayerLabelSet,
        isArabic: Boolean,
        nextLabelPrefix: String
    ): PrayerScheduleSnapshot {
        val todayDate = now.toLocalDate()
        val tomorrowDate = todayDate.plusDays(1)

        val todayEntries = listOf(
            PrayerName.FAJR to todayTimes.fajr,
            PrayerName.DHUHR to todayTimes.dhuhr,
            PrayerName.ASR to todayTimes.asr,
            PrayerName.MAGHRIB to todayTimes.maghrib,
            PrayerName.ISHA to todayTimes.isha
        )

        val nextEntryToday = todayEntries.firstOrNull { (_, time) -> time.isAfter(now) }
        val upcomingIsTomorrow = nextEntryToday == null
        val nextPrayer = nextEntryToday?.first ?: PrayerName.FAJR
        val nextTime = nextEntryToday?.second ?: tomorrowTimes.fajr
        val nextLabel = prayerLabel(
            prayer = nextPrayer,
            date = if (upcomingIsTomorrow) tomorrowDate else todayDate,
            labels = labels
        )
        val nextFormattedTime = formatTime12Hour(nextTime, isArabic)
        val remainingMs = computeRemainingMillis(now, nextTime, zone)
        val countdown = formatCountdown(remainingMs)

        val displayedSchedule = todayEntries.map { (prayer, time) ->
            val effectiveTime = if (upcomingIsTomorrow && prayer == PrayerName.FAJR) tomorrowTimes.fajr else time
            val itemDate = if (upcomingIsTomorrow && prayer == PrayerName.FAJR) tomorrowDate else todayDate
            FormattedPrayerItem(
                prayer = prayer,
                label = prayerLabel(prayer, itemDate, labels),
                time = effectiveTime,
                formattedTime = formatTime12Hour(effectiveTime, isArabic),
                isNext = prayer == nextPrayer
            )
        }

        return PrayerScheduleSnapshot(
            isArabic = isArabic,
            compactDate = formatCompactDate(todayDate, hijriOffset, isArabic),
            nextPrayer = nextPrayer,
            nextPrayerLabel = nextLabel,
            nextPrayerTime = nextTime,
            nextPrayerFormattedTime = nextFormattedTime,
            remainingMillis = remainingMs,
            countdownText = countdown,
            heroSingleLine = buildHeroSingleLine(nextLabelPrefix, nextLabel, nextFormattedTime),
            prayers = displayedSchedule
        )
    }

    fun resolveLocalizedContext(context: Context, languagePref: String): Context {
        val tag = when (languagePref.uppercase(Locale.US)) {
            "AR" -> "ar"
            "EN" -> "en"
            else -> return context
        }
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return context.createConfigurationContext(config)
    }

    fun isArabicLocale(context: Context): Boolean =
        context.resources.configuration.locales[0]?.language == "ar"
}
