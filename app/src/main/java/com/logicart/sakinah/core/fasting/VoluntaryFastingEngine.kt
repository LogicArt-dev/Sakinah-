package com.logicart.sakinah.core.fasting

import com.logicart.sakinah.core.data.prefs.VoluntaryFastType
import com.logicart.sakinah.core.utils.IslamicDateHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

data class UpcomingFastDay(
    val date: LocalDate,
    val hijriDay: Int,
    val hijriMonth: Int,
    val types: Set<VoluntaryFastType>
)

object VoluntaryFastingEngine {

    private val dawudEpoch: LocalDate = LocalDate.of(2024, 1, 1)

    fun isForbiddenFastingDay(date: LocalDate, hijriOffset: Int): Boolean {
        val hijri = IslamicDateHelper.hijriDateFor(date, hijriOffset)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        if (month == 10 && day == 1) return true // Eid al-Fitr
        if (month == 12 && day in 10..13) return true // Eid al-Adha + Ayam al-Tashreeq
        return false
    }

    fun matchesType(date: LocalDate, hijriOffset: Int, type: VoluntaryFastType): Boolean {
        if (IslamicDateHelper.isRamadan(date, hijriOffset)) return false
        if (isForbiddenFastingDay(date, hijriOffset)) return false

        val hijri = IslamicDateHelper.hijriDateFor(date, hijriOffset)
        val month = hijri.get(ChronoField.MONTH_OF_YEAR)
        val day = hijri.get(ChronoField.DAY_OF_MONTH)

        return when (type) {
            VoluntaryFastType.SHAWWAL_SIX -> month == 10 && day in 2..30
            VoluntaryFastType.TASUA_ASHURA -> month == 1 && (day == 9 || day == 10)
            VoluntaryFastType.MONDAY_THURSDAY ->
                date.dayOfWeek == DayOfWeek.MONDAY || date.dayOfWeek == DayOfWeek.THURSDAY
            VoluntaryFastType.DAWUD -> {
                val days = ChronoUnit.DAYS.between(dawudEpoch, date)
                (days and 1L) == 0L
            }
            VoluntaryFastType.DHUL_HIJJAH_NINE -> month == 12 && day in 1..9
            VoluntaryFastType.ARAFAH -> month == 12 && day == 9
            VoluntaryFastType.WHITE_DAYS -> day in 13..15
        }
    }

    fun matchingFastTypes(
        date: LocalDate,
        hijriOffset: Int,
        enabledTypes: Set<VoluntaryFastType> = VoluntaryFastType.entries.toSet()
    ): Set<VoluntaryFastType> {
        if (enabledTypes.isEmpty()) return emptySet()
        if (IslamicDateHelper.isRamadan(date, hijriOffset)) return emptySet()
        if (isForbiddenFastingDay(date, hijriOffset)) return emptySet()

        return enabledTypes.filterTo(linkedSetOf()) { type ->
            matchesType(date, hijriOffset, type)
        }
    }

    fun upcomingFastsInMonth(
        fromDate: LocalDate,
        hijriOffset: Int,
        filterTypes: Set<VoluntaryFastType> = VoluntaryFastType.entries.toSet()
    ): List<UpcomingFastDay> {
        if (filterTypes.isEmpty()) return emptyList()
        val startHijri = IslamicDateHelper.hijriDateFor(fromDate, hijriOffset)
        val startMonth = startHijri.get(ChronoField.MONTH_OF_YEAR)
        if (startMonth == 9) return emptyList()

        val result = mutableListOf<UpcomingFastDay>()
        for (offset in 0L..30L) {
            val candidate = fromDate.plusDays(offset)
            val hijri = IslamicDateHelper.hijriDateFor(candidate, hijriOffset)
            val month = hijri.get(ChronoField.MONTH_OF_YEAR)
            if (month != startMonth) break
            val matched = matchingFastTypes(candidate, hijriOffset, filterTypes)
            if (matched.isNotEmpty()) {
                result.add(
                    UpcomingFastDay(
                        date = candidate,
                        hijriDay = hijri.get(ChronoField.DAY_OF_MONTH),
                        hijriMonth = month,
                        types = matched
                    )
                )
            }
        }
        return result
    }

    fun pickHighestPriorityType(types: Set<VoluntaryFastType>): VoluntaryFastType? {
        val priority = listOf(
            VoluntaryFastType.ARAFAH,
            VoluntaryFastType.TASUA_ASHURA,
            VoluntaryFastType.DHUL_HIJJAH_NINE,
            VoluntaryFastType.SHAWWAL_SIX,
            VoluntaryFastType.WHITE_DAYS,
            VoluntaryFastType.MONDAY_THURSDAY,
            VoluntaryFastType.DAWUD
        )
        return priority.firstOrNull { it in types }
    }
}
