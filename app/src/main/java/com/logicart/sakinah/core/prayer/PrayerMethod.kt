package com.logicart.sakinah.core.prayer

import androidx.annotation.StringRes
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.logicart.sakinah.R

enum class PrayerMethod(@StringRes val displayNameRes: Int) {
    EGYPTIAN(R.string.method_egyptian),
    MUSLIM_WORLD_LEAGUE(R.string.method_mwl),
    UMM_AL_QURA(R.string.method_umm_al_qura),
    KARACHI(R.string.method_karachi),
    ISNA(R.string.method_isna),
    DUBAI(R.string.method_dubai),
    KUWAIT(R.string.method_kuwait),
    QATAR(R.string.method_qatar),
    SINGAPORE(R.string.method_singapore),
    TURKEY(R.string.method_turkey),
    TEHRAN(R.string.method_tehran),
    MOON_SIGHTING(R.string.method_moon_sighting);

    fun toAdhanMethod(): CalculationMethod = when (this) {
        EGYPTIAN -> CalculationMethod.EGYPTIAN
        MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE
        UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA
        KARACHI -> CalculationMethod.KARACHI
        ISNA -> CalculationMethod.NORTH_AMERICA
        DUBAI -> CalculationMethod.DUBAI
        KUWAIT -> CalculationMethod.KUWAIT
        QATAR -> CalculationMethod.QATAR
        SINGAPORE -> CalculationMethod.SINGAPORE
        TURKEY -> CalculationMethod.OTHER
        TEHRAN -> CalculationMethod.OTHER
        MOON_SIGHTING -> CalculationMethod.MOON_SIGHTING_COMMITTEE
    }

    /** Returns CalculationParameters with explicit angles for methods absent in adhan 1.2.1. */
    fun toAdhanParameters(): CalculationParameters = when (this) {
        TURKEY -> CalculationMethod.OTHER.parameters.apply {
            fajrAngle = 18.0
            ishaAngle = 17.0
        }
        TEHRAN -> CalculationMethod.OTHER.parameters.apply {
            fajrAngle = 17.7
            ishaAngle = 14.0
        }
        else -> toAdhanMethod().parameters
    }
}
