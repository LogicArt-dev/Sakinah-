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
    val INTRO_COMPLETED = booleanPreferencesKey("intro_completed")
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
    val FOCUS_MODE_END_TIME_MS = longPreferencesKey("focus_mode_end_time_ms") // Phase 39 persisted end time
    val FOCUS_MODE_PREV_FILTER = intPreferencesKey("focus_mode_prev_filter") // Phase 39 saved interruption filter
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
    val SALAWAT_START_MODE = stringPreferencesKey("salawat_start_mode")     // "BEFORE_FAJR_30" (default) | "FIXED"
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

    // Phase 24: Ramadan Extras & DND Merge Tracking
    val RAMADAN_IFTAR_DUA_ENABLED = booleanPreferencesKey("ramadan_iftar_dua_enabled")
    val RAMADAN_QIYAM_DND_ENABLED = booleanPreferencesKey("ramadan_qiyam_dnd_enabled")
    val RAMADAN_QIYAM_DND_OFFSET_MINUTES = intPreferencesKey("ramadan_qiyam_dnd_offset_minutes")
    val RAMADAN_QIYAM_DND_DURATION_MINUTES = intPreferencesKey("ramadan_qiyam_dnd_duration_minutes")
    val RAMADAN_QIYAM_DND_ACTIVE = booleanPreferencesKey("ramadan_qiyam_dnd_active")
    val DND_MANAGED_END_EPOCH_MS = longPreferencesKey("dnd_managed_end_epoch_ms")
    val RAMADAN_TAWASHIH_FAJR_ENABLED = booleanPreferencesKey("ramadan_tawashih_fajr_enabled")
    val RAMADAN_TAWASHIH_MAGHRIB_ENABLED = booleanPreferencesKey("ramadan_tawashih_maghrib_enabled")
    val RAMADAN_TAWASHIH_AFTER_ADHAN = booleanPreferencesKey("ramadan_tawashih_after_adhan")
    val RAMADAN_IFTAR_DUA_PLAYED_DATE = stringPreferencesKey("ramadan_iftar_dua_played_date")

    // Phase 24: Eid Takbeer
    val EID_FITR_TAKBEER_ENABLED = booleanPreferencesKey("eid_fitr_takbeer_enabled")
    val EID_ADHA_TAKBEER_ENABLED = booleanPreferencesKey("eid_adha_takbeer_enabled")
    val EID_ADHA_TAKBEER_FREQUENCY = stringPreferencesKey("eid_adha_takbeer_frequency")

    // Phase 24: Voluntary Fasting
    val FAST_SHAWWAL_ENABLED = booleanPreferencesKey("fast_shawwal_enabled")
    val FAST_TASUA_ASHURA_ENABLED = booleanPreferencesKey("fast_tasua_ashura_enabled")
    val FAST_MON_THU_ENABLED = booleanPreferencesKey("fast_mon_thu_enabled")
    val FAST_DAWUD_ENABLED = booleanPreferencesKey("fast_dawud_enabled")
    val FAST_DHUL_HIJJAH_NINE_ENABLED = booleanPreferencesKey("fast_dhul_hijjah_nine_enabled")
    val FAST_ARAFAH_ENABLED = booleanPreferencesKey("fast_arafah_enabled")
    val FAST_WHITE_DAYS_ENABLED = booleanPreferencesKey("fast_white_days_enabled")
    val FAST_REMINDER_HOUR = intPreferencesKey("fast_reminder_hour")
    val FAST_REMINDER_MINUTE = intPreferencesKey("fast_reminder_minute")

    // Phase 24: Ruqyah Maher Player
    val RUQYAH_LAST_POSITION_MS = longPreferencesKey("ruqyah_last_position_ms")
    val RUQYAH_LOOP_ENABLED = booleanPreferencesKey("ruqyah_loop_enabled")
    val RUQYAH_PLAYBACK_SPEED = floatPreferencesKey("ruqyah_playback_speed")

    // Phase 25: Quran Reading Modes & Reader Controls
    val QURAN_READING_MODE = stringPreferencesKey("quran_reading_mode")
    val QURAN_PAGE_TURN_DIRECTION = stringPreferencesKey("quran_page_turn_direction")
    val QURAN_ALLOW_ROTATION = booleanPreferencesKey("quran_allow_rotation")
    val QURAN_AUTO_PAGE_TURN_ENABLED = booleanPreferencesKey("quran_auto_page_turn_enabled")
    val QURAN_AUTO_PAGE_TURN_SECONDS = intPreferencesKey("quran_auto_page_turn_seconds")
    val QURAN_KEEP_SCREEN_ON = booleanPreferencesKey("quran_keep_screen_on")
    val QURAN_NIGHT_AUTO_AT_NIGHT = booleanPreferencesKey("quran_night_auto_at_night")
    val QURAN_MEMO_REPEAT_TARGET = intPreferencesKey("quran_memo_repeat_target")
    val QURAN_MEMO_PROGRESS_KEYS = stringPreferencesKey("quran_memo_progress_keys")
    val QURAN_WIRD_UNIT = stringPreferencesKey("quran_wird_unit")
    val QURAN_WIRD_TARGET = intPreferencesKey("quran_wird_target")
    val QURAN_WIRD_DATE_ISO = stringPreferencesKey("quran_wird_date_iso")
    val QURAN_WIRD_PAGES_READ = stringPreferencesKey("quran_wird_pages_read")
    val QURAN_WIRD_AYAHS_READ = stringPreferencesKey("quran_wird_ayahs_read")

    // Phase 26A: Auto GPS timestamp, Pre-Prayer Istighfar counter & Diagnostics
    val LAST_LOCATION_TIMESTAMP = longPreferencesKey("last_location_timestamp")
    val ISTIGHFAR_DAILY_DATE = stringPreferencesKey("istighfar_daily_date")
    val ISTIGHFAR_DAILY_COUNT = intPreferencesKey("istighfar_daily_count")
    val DIAG_LAST_PREP_TRIGGER_MS = longPreferencesKey("diag_last_prep_trigger_ms")
    val DIAG_LAST_PREP_PRAYER = stringPreferencesKey("diag_last_prep_prayer")
    val DIAG_LAST_SALAWAT_TRIGGER_MS = longPreferencesKey("diag_last_salawat_trigger_ms")
    val DIAG_LAST_ALARM_ERROR = stringPreferencesKey("diag_last_alarm_error")

    // Phase 38: Pre-Prayer non-repeating content rotation indices
    val PRE_PRAYER_LAST_INDICES_JSON = stringPreferencesKey("pre_prayer_last_indices_json")

    // Phase 46: Knowledge System journey progress (JSON map of journeyId -> completed day numbers)
    val JOURNEY_PROGRESS_PREFIX = stringPreferencesKey("journey_progress")

    // Phase 47: Daily Sukun advice notification (default OFF at 09:00)
    val SUKUN_DAILY_NOTIF_ENABLED = booleanPreferencesKey("sukun_daily_notif_enabled")
    val SUKUN_DAILY_NOTIF_HOUR = intPreferencesKey("sukun_daily_notif_hour")
    val SUKUN_DAILY_NOTIF_MINUTE = intPreferencesKey("sukun_daily_notif_minute")

    // Phase 60: Downloadable Content Packs preferences
    val PACK_AUTO_DOWNLOAD_ENABLED = booleanPreferencesKey("pack_auto_download_enabled")
    val PACK_WIFI_ONLY = booleanPreferencesKey("pack_wifi_only")
    val PACK_WELCOME_SHOWN = booleanPreferencesKey("pack_welcome_shown")

    // Phase 62: Periodic Adhkar Notifications
    val PERIODIC_DHIKR_ENABLED = booleanPreferencesKey("periodic_dhikr_enabled")
    val PERIODIC_DHIKR_INTERVAL_MINUTES = intPreferencesKey("periodic_dhikr_interval_minutes")
    val PERIODIC_DHIKR_CATEGORIES = stringPreferencesKey("periodic_dhikr_categories")
    val PERIODIC_DHIKR_START_HOUR = intPreferencesKey("periodic_dhikr_start_hour")
    val PERIODIC_DHIKR_END_HOUR = intPreferencesKey("periodic_dhikr_end_hour")
    val PERIODIC_DHIKR_STYLE = stringPreferencesKey("periodic_dhikr_style")
    val PERIODIC_DHIKR_COUNT_ENABLED = booleanPreferencesKey("periodic_dhikr_count_enabled")
    val PERIODIC_DHIKR_LAST_INDEX = intPreferencesKey("periodic_dhikr_last_index")
    val PERIODIC_DHIKR_ACTIVE_ITEM_ID = stringPreferencesKey("periodic_dhikr_active_item_id")
    val PERIODIC_DHIKR_ACTIVE_ITEM_AR = stringPreferencesKey("periodic_dhikr_active_item_ar")
    val PERIODIC_DHIKR_ACTIVE_ITEM_REF = stringPreferencesKey("periodic_dhikr_active_item_ref")
    val PERIODIC_DHIKR_ACTIVE_CATEGORY = stringPreferencesKey("periodic_dhikr_active_category")
    val PERIODIC_DHIKR_ACTIVE_ITEM_COUNT = intPreferencesKey("periodic_dhikr_active_item_count")
    val PERIODIC_DHIKR_ACTIVE_ITEM_TARGET = intPreferencesKey("periodic_dhikr_active_item_target")

    // Phase 62: Qada Fasting Tracker
    val QADA_REMINDER_ENABLED = booleanPreferencesKey("qada_reminder_enabled")
    val QADA_REMINDER_DAY_OF_WEEK = intPreferencesKey("qada_reminder_day_of_week")
    val QADA_OWED_BY_YEAR_JSON = stringPreferencesKey("qada_owed_by_year_json")

    // Phase 62: Ramadan Suhoor & Iftar Alerts
    val SUHOOR_ALERT_ENABLED = booleanPreferencesKey("suhoor_alert_enabled")
    val SUHOOR_ALERT_MINUTES = intPreferencesKey("suhoor_alert_minutes")
    val IFTAR_ALERT_ENABLED = booleanPreferencesKey("iftar_alert_enabled")
    val IFTAR_ALERT_MINUTES = intPreferencesKey("iftar_alert_minutes")
}
