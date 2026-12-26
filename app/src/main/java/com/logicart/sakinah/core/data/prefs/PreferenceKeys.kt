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

    // Salawat Interval Reminders
    val SALAWAT_REMINDERS_ENABLED = booleanPreferencesKey("salawat_reminders_enabled")
    val SALAWAT_INTENSITY = stringPreferencesKey("salawat_intensity")     // legacy key kept for migration
    val SALAWAT_INTERVAL_MINUTES = intPreferencesKey("salawat_interval_minutes") // default 15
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

    // Calendar & Ramadan Mode
    val RAMADAN_MODE_AUTO = booleanPreferencesKey("ramadan_mode_auto")
    val RAMADAN_MANUAL_FORCE = booleanPreferencesKey("ramadan_manual_force")
    val RAMADAN_IFTAR_NOTIF_ENABLED = booleanPreferencesKey("ramadan_iftar_notif")
    val RAMADAN_IFTAR_CANNON_ENABLED = booleanPreferencesKey("ramadan_iftar_cannon")
    val RAMADAN_IMSAK_ENABLED = booleanPreferencesKey("ramadan_imsak_enabled")
    val RAMADAN_IMSAK_MINUTES_BEFORE = intPreferencesKey("ramadan_imsak_minutes")
    val RAMADAN_QIYAM_ENABLED = booleanPreferencesKey("ramadan_qiyam_enabled")
    val RAMADAN_QIYAM_AFTER_ISHA_MINUTES = intPreferencesKey("ramadan_qiyam_after_isha")
    val HIJRI_DAY_OFFSET = intPreferencesKey("hijri_day_offset")
    val SHOW_CALENDAR_ON_HOME = booleanPreferencesKey("show_calendar_home")

    // Seasonal Atmosphere
    val SEASONAL_ATMOSPHERE_ENABLED = booleanPreferencesKey("seasonal_atmosphere_enabled")
    val SEASONAL_ANIMATIONS_ENABLED = booleanPreferencesKey("seasonal_animations_enabled")
    val SEASONAL_RAMADAN_ENABLED = booleanPreferencesKey("seasonal_ramadan")
    val SEASONAL_EID_FITR_ENABLED = booleanPreferencesKey("seasonal_eid_fitr")
    val SEASONAL_EID_ADHA_ENABLED = booleanPreferencesKey("seasonal_eid_adha")
    val SEASONAL_OTHER_ENABLED = booleanPreferencesKey("seasonal_other")

    // Duha Reminder
    val DUHA_REMINDER_ENABLED = booleanPreferencesKey("duha_reminder_enabled")

    // Tasbih Screen
    val TASBIH_COUNT_MAIN = intPreferencesKey("tasbih_count_main")
    val TASBIH_TARGET_MAIN = intPreferencesKey("tasbih_target_main")
    val TASBIH_TEXT_MAIN = stringPreferencesKey("tasbih_text_main")
    val TASBIH_COUNT_SALAWAT = intPreferencesKey("tasbih_count_salawat")
    val TASBIH_TARGET_SALAWAT = intPreferencesKey("tasbih_target_salawat")
    val TASBIH_TOTAL_LIFETIME = longPreferencesKey("tasbih_total_lifetime")

    // Ongoing Prayer Times Notification
    val ONGOING_PRAYERS_NOTIFICATION_ENABLED = booleanPreferencesKey("ongoing_prayers_notif_enabled")

    // Friday Special Settings
    val FRIDAY_KAHF_ENABLED = booleanPreferencesKey("friday_kahf_enabled")
    val FRIDAY_KAHF_HOUR = intPreferencesKey("friday_kahf_hour")
    val FRIDAY_KAHF_MINUTE = intPreferencesKey("friday_kahf_minute")
    val FRIDAY_FIRST_ADHAN_ENABLED = booleanPreferencesKey("friday_first_adhan_enabled")
    val FRIDAY_FIRST_ADHAN_MINUTES = intPreferencesKey("friday_first_adhan_minutes")
    val FRIDAY_FIRST_ADHAN_MUEZZIN_ID = stringPreferencesKey("friday_first_adhan_muezzin_id")
    val FRIDAY_SECOND_ADHAN_ENABLED = booleanPreferencesKey("friday_second_adhan_enabled")
    val FRIDAY_SECOND_ADHAN_MINUTES = intPreferencesKey("friday_second_adhan_minutes")
    val FRIDAY_SECOND_ADHAN_MUEZZIN_ID = stringPreferencesKey("friday_second_adhan_muezzin_id")
    val FRIDAY_KHUTBAH_DND_ENABLED = booleanPreferencesKey("friday_khutbah_dnd_enabled")
    val FRIDAY_KHUTBAH_DND_DURATION_MINUTES = intPreferencesKey("friday_khutbah_dnd_duration_minutes")
    val FRIDAY_KHUTBAH_DND_START_OFFSET_MINUTES = intPreferencesKey("friday_khutbah_dnd_start_offset_minutes")
    val FRIDAY_KHUTBAH_DND_ACTIVE = booleanPreferencesKey("friday_khutbah_dnd_active")
}
