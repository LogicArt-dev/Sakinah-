package com.logicart.sakinah.core.occasions

import com.logicart.sakinah.core.utils.IslamicDateHelper
import java.time.LocalDate
import java.time.temporal.ChronoField

enum class Occasion {
    NONE,
    RAMADAN,
    EID_FITR,
    ARAFAH,
    EID_ADHA,
    HIJRI_NEW_YEAR,
    ASHURA,
    FRIDAY
}

data class OccasionPrefs(
    val masterEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val ramadanEnabled: Boolean = true,
    val eidFitrEnabled: Boolean = true,
    val eidAdhaEnabled: Boolean = true,
    val otherEnabled: Boolean = true
)

data class OccasionState(
    val primaryOccasion: Occasion = Occasion.NONE,
    val isFriday: Boolean = false
)

object OccasionEngine {

    fun detect(
        date: LocalDate = LocalDate.now(),
        hijriOffset: Int = 0,
        prefs: OccasionPrefs = OccasionPrefs(),
        manualRamadanForce: Boolean = false
    ): OccasionState {
        val hijri = IslamicDateHelper.hijriDateFor(date, hijriOffset)
        val hijriMonth = hijri.get(ChronoField.MONTH_OF_YEAR)
        val hijriDay = hijri.get(ChronoField.DAY_OF_MONTH)
        val isFriday = IslamicDateHelper.isFriday(date)
        return detectForHijri(
            hijriMonth = hijriMonth,
            hijriDay = hijriDay,
            isFriday = isFriday,
            prefs = prefs,
            manualRamadanForce = manualRamadanForce
        )
    }

    fun detectForHijri(
        hijriMonth: Int,
        hijriDay: Int,
        isFriday: Boolean,
        prefs: OccasionPrefs = OccasionPrefs(),
        manualRamadanForce: Boolean = false
    ): OccasionState {
        if (!prefs.masterEnabled) {
            return OccasionState(primaryOccasion = Occasion.NONE, isFriday = isFriday)
        }

        val candidate = when {
            hijriMonth == 10 && hijriDay in 1..3 -> Occasion.EID_FITR
            hijriMonth == 12 && hijriDay in 10..13 -> Occasion.EID_ADHA
            hijriMonth == 12 && hijriDay == 9 -> Occasion.ARAFAH
            hijriMonth == 1 && hijriDay == 10 -> Occasion.ASHURA
            hijriMonth == 1 && hijriDay == 1 -> Occasion.HIJRI_NEW_YEAR
            hijriMonth == 9 || manualRamadanForce -> Occasion.RAMADAN
            isFriday -> Occasion.FRIDAY
            else -> Occasion.NONE
        }

        val isCandidateEnabled = when (candidate) {
            Occasion.NONE -> false
            Occasion.RAMADAN -> prefs.ramadanEnabled
            Occasion.EID_FITR -> prefs.eidFitrEnabled
            Occasion.EID_ADHA -> prefs.eidAdhaEnabled
            Occasion.ARAFAH, Occasion.HIJRI_NEW_YEAR, Occasion.ASHURA -> prefs.otherEnabled
            Occasion.FRIDAY -> true
        }

        val resolvedPrimary = when {
            isCandidateEnabled -> candidate
            isFriday -> Occasion.FRIDAY
            else -> Occasion.NONE
        }

        return OccasionState(
            primaryOccasion = resolvedPrimary,
            isFriday = isFriday
        )
    }
}
