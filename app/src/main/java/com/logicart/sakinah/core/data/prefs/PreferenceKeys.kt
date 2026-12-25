package com.logicart.sakinah.core.data.prefs

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferenceKeys {
    val THEME_MODE = stringPreferencesKey("theme_mode")                  // "LOGIC" | "ART"
    val LANGUAGE = stringPreferencesKey("language")                      // "SYSTEM" | "AR" | "EN"
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val CALCULATION_METHOD = stringPreferencesKey("calculation_method")  // enum name
    val ASR_MADHAB = stringPreferencesKey("asr_madhab")                  // "SHAFI" | "HANAFI"
    val LAST_LAT = doublePreferencesKey("last_lat")
    val LAST_LNG = doublePreferencesKey("last_lng")
    val LAST_LOCATION_NAME = stringPreferencesKey("last_location_name")
    val ADHAN_AUDIO_ENABLED = booleanPreferencesKey("adhan_audio_enabled") // default false (opt-in)
    val ADHAN_VOLUME = floatPreferencesKey("adhan_volume")               // 0f..1f, default 0.9f
    val PRE_ADHAN_ENABLED = booleanPreferencesKey("pre_adhan_enabled")   // default false
    val PRE_ADHAN_MINUTES = intPreferencesKey("pre_adhan_minutes")       // default 10
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val ADHAN_USE_MEDIA_USAGE = booleanPreferencesKey("adhan_use_media_usage") // debug only
    val FOCUS_MODE_ENABLED = booleanPreferencesKey("focus_mode_enabled")
    val FOCUS_MODE_DURATION_MINUTES = intPreferencesKey("focus_mode_duration_minutes") // default 15
    val FOCUS_MODE_ACTIVE = booleanPreferencesKey("focus_mode_active") // runtime flag
    val DAILY_DHIKR_ENABLED = booleanPreferencesKey("daily_dhikr_enabled")
    val DAILY_DHIKR_HOUR = intPreferencesKey("daily_dhikr_hour")       // 0-23, default 8
    val DAILY_DHIKR_MINUTE = intPreferencesKey("daily_dhikr_minute")   // 0-59, default 0
    val QURAN_LAST_SURAH = intPreferencesKey("quran_last_surah")
    val QURAN_LAST_AYAH = intPreferencesKey("quran_last_ayah")
    val QURAN_LAST_UPDATED = longPreferencesKey("quran_last_updated")
    val QURAN_FONT_SIZE = floatPreferencesKey("quran_font_size")
    val QURAN_WORD_SPACING = stringPreferencesKey("quran_word_spacing")   // "TIGHT" | "NORMAL" | "WIDE"
    val QURAN_FONT_FAMILY = stringPreferencesKey("quran_font_family")     // "AMIRI" | "SYSTEM"
    val QURAN_VIEW_MODE = stringPreferencesKey("quran_view_mode")         // "AYAH" | "PAGE"
    val QURAN_LAST_PAGE = intPreferencesKey("quran_last_page")            // 1..604

    // Salawat Random Reminders
    val SALAWAT_REMINDERS_ENABLED = booleanPreferencesKey("salawat_reminders_enabled")
    val SALAWAT_INTENSITY = stringPreferencesKey("salawat_intensity")     // "LOW" | "MEDIUM" | "HIGH"
    val SALAWAT_START_HOUR = intPreferencesKey("salawat_start_hour")       // default 8
    val SALAWAT_END_HOUR = intPreferencesKey("salawat_end_hour")           // default 22

    // Pre-Prayer Preparation Reminders
    val PREP_REMINDERS_ENABLED = booleanPreferencesKey("prep_reminders_enabled")
    val PREP_FAJR_ENABLED = booleanPreferencesKey("prep_fajr_enabled")
    val PREP_DHUHR_ENABLED = booleanPreferencesKey("prep_dhuhr_enabled")
    val PREP_ASR_ENABLED = booleanPreferencesKey("prep_asr_enabled")
    val PREP_MAGHRIB_ENABLED = booleanPreferencesKey("prep_maghrib_enabled")
    val PREP_ISHA_ENABLED = booleanPreferencesKey("prep_isha_enabled")
    val PREP_QIYAM_ENABLED = booleanPreferencesKey("prep_qiyam_enabled")
    val PREP_LEAD_MINUTES = intPreferencesKey("prep_lead_minutes")         // default 15
    val PREP_QIYAM_LEAD_MINUTES = intPreferencesKey("prep_qiyam_lead_minutes") // default 30

    // Per-Prayer Settings
    val PRAYER_SETTINGS_FAJR = stringPreferencesKey("prayer_settings_fajr")
    val PRAYER_SETTINGS_DHUHR = stringPreferencesKey("prayer_settings_dhuhr")
    val PRAYER_SETTINGS_ASR = stringPreferencesKey("prayer_settings_asr")
    val PRAYER_SETTINGS_MAGHRIB = stringPreferencesKey("prayer_settings_maghrib")
    val PRAYER_SETTINGS_ISHA = stringPreferencesKey("prayer_settings_isha")
    val PRAYER_SETTINGS_MIGRATED = booleanPreferencesKey("prayer_settings_migrated_v1")
}
