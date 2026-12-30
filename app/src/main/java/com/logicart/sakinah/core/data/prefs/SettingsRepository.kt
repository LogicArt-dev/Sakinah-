package com.logicart.sakinah.core.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.occasions.OccasionPrefs
import com.logicart.sakinah.core.prayer.AsrMadhab
import com.logicart.sakinah.core.prayer.PrayerMethod
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.quran.AutoPageTurnLogic
import com.logicart.sakinah.core.quran.DailyWirdLogic
import com.logicart.sakinah.core.quran.DailyWirdUnit
import com.logicart.sakinah.core.quran.MemorizationProgressLogic
import com.logicart.sakinah.core.quran.PageTurnDirection
import com.logicart.sakinah.core.quran.QuranFontChoice
import com.logicart.sakinah.core.quran.QuranReadingMode
import com.logicart.sakinah.core.quran.QuranReadingPreferences
import com.logicart.sakinah.core.quran.QuranViewMode
import com.logicart.sakinah.core.quran.WordSpacing
import com.logicart.sakinah.core.utils.IslamicDateHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class UserLocation(val latitude: Double, val longitude: Double, val name: String)
data class QuranLastPosition(val surah: Int, val ayah: Int, val updatedAt: Long)
data class TasbihState(
    val countMain: Int = 0,
    val targetMain: Int = 33,
    val textMain: String = "سبحان الله",
    val countSalawat: Int = 0,
    val targetSalawat: Int = 100,
    val totalLifetime: Long = 0L
)

data class FridaySettings(
    val kahfEnabled: Boolean = false,
    val kahfHour: Int = SettingsRepository.DEFAULT_FRIDAY_KAHF_HOUR,
    val kahfMinute: Int = SettingsRepository.DEFAULT_FRIDAY_KAHF_MINUTE,
    val firstAdhanEnabled: Boolean = false,
    val firstAdhanMinutesBeforeDhuhr: Int = SettingsRepository.DEFAULT_FRIDAY_FIRST_ADHAN_MINUTES,
    val firstAdhanMuezzinId: String = PerPrayerSettings.DEFAULT_MUEZZIN_ID,
    val secondAdhanEnabled: Boolean = false,
    val secondAdhanMinutesBeforeDhuhr: Int = SettingsRepository.DEFAULT_FRIDAY_SECOND_ADHAN_MINUTES,
    val secondAdhanMuezzinId: String = PerPrayerSettings.DEFAULT_MUEZZIN_ID,
    val khutbahDndEnabled: Boolean = false,
    val khutbahDndDurationMinutes: Int = SettingsRepository.DEFAULT_FRIDAY_KHUTBAH_DURATION_MINUTES,
    val khutbahDndStartOffsetMinutes: Int = SettingsRepository.DEFAULT_FRIDAY_KHUTBAH_OFFSET_MINUTES
)

enum class EidAdhaTakbeerFrequency {
    AFTER_EACH_PRAYER,
    EVERY_2_HOURS,
    ONCE_DAILY
}

enum class VoluntaryFastType(val code: Int, val audioKey: String) {
    SHAWWAL_SIX(0, "fast_shawwal"),
    TASUA_ASHURA(1, "fast_tasua_ashura"),
    MONDAY_THURSDAY(2, "fast_mon_thu"),
    DAWUD(3, "fast_dawud"),
    DHUL_HIJJAH_NINE(4, "fast_dhul_hijjah_nine"),
    ARAFAH(5, "fast_arafah"),
    WHITE_DAYS(6, "fast_white_days")
}

data class VoluntaryFastingSettings(
    val enabledTypes: Set<VoluntaryFastType> = emptySet(),
    val reminderHour: Int = SettingsRepository.DEFAULT_FAST_REMINDER_HOUR,
    val reminderMinute: Int = SettingsRepository.DEFAULT_FAST_REMINDER_MINUTE
)

data class RuqyahSettings(
    val lastPositionMs: Long = 0L,
    val loopEnabled: Boolean = false,
    val playbackSpeed: Float = 1.0f
)

enum class PeriodicDhikrStyle {
    CARD,
    TEXT_ONLY,
    FULL_NOTIF
}

data class PeriodicDhikrSettings(
    val enabled: Boolean = false,
    val intervalMinutes: Int = SettingsRepository.DEFAULT_PERIODIC_DHIKR_INTERVAL_MINUTES,
    val categories: Set<String> = SettingsRepository.DEFAULT_PERIODIC_DHIKR_CATEGORIES,
    val startHour: Int = SettingsRepository.DEFAULT_PERIODIC_DHIKR_START_HOUR,
    val endHour: Int = SettingsRepository.DEFAULT_PERIODIC_DHIKR_END_HOUR,
    val style: PeriodicDhikrStyle = PeriodicDhikrStyle.CARD,
    val countEnabled: Boolean = true
)

data class PeriodicDhikrActiveItem(
    val id: String = "",
    val arabic: String = "",
    val reference: String = "",
    val categoryLabel: String = "",
    val currentCount: Int = 0,
    val targetCount: Int = 1
)

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        prefs[PreferenceKeys.THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.ART)
        } ?: ThemeMode.ART
    }

    val calculationMethod: Flow<PrayerMethod> = dataStore.data.map { prefs ->
        prefs[PreferenceKeys.CALCULATION_METHOD]?.let {
            runCatching { PrayerMethod.valueOf(it) }.getOrDefault(PrayerMethod.EGYPTIAN)
        } ?: PrayerMethod.EGYPTIAN
    }

    val asrMadhab: Flow<AsrMadhab> = dataStore.data.map { prefs ->
        prefs[PreferenceKeys.ASR_MADHAB]?.let {
            runCatching { AsrMadhab.valueOf(it) }.getOrDefault(AsrMadhab.SHAFI)
        } ?: AsrMadhab.SHAFI
    }

    val userLocation: Flow<UserLocation?> = dataStore.data.map { prefs ->
        val lat = prefs[PreferenceKeys.LAST_LAT]
        val lng = prefs[PreferenceKeys.LAST_LNG]
        val name = prefs[PreferenceKeys.LAST_LOCATION_NAME]
        if (lat != null && lng != null && name != null) {
            UserLocation(lat, lng, name)
        } else null
    }

    val onboardingCompleted: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.ONBOARDING_COMPLETED] ?: false }
    val introCompleted: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.INTRO_COMPLETED] ?: false }
    val biometricEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.BIOMETRIC_ENABLED] ?: false }
    val language: Flow<String> =
        dataStore.data.map { it[PreferenceKeys.LANGUAGE] ?: "SYSTEM" }
    val notificationsEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.NOTIFICATIONS_ENABLED] ?: false }
    val preAdhanEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PRE_ADHAN_ENABLED] ?: false }
    val preAdhanMinutes: Flow<Int> =
        dataStore.data.map { it[PreferenceKeys.PRE_ADHAN_MINUTES] ?: 10 }
    val adhanAudioEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.ADHAN_AUDIO_ENABLED] ?: false }
    val focusModeEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.FOCUS_MODE_ENABLED] ?: false }
    val focusModeDurationMinutes: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.FOCUS_MODE_DURATION_MINUTES] ?: 15).coerceIn(5, 60) }
    val dailyDhikrEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.DAILY_DHIKR_ENABLED] ?: false }
    val dailyDhikrHour: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.DAILY_DHIKR_HOUR] ?: 8).coerceIn(0, 23) }
    val dailyDhikrMinute: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.DAILY_DHIKR_MINUTE] ?: 0).coerceIn(0, 59) }
    val sukunDailyNotifEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.SUKUN_DAILY_NOTIF_ENABLED] ?: false }
    val sukunDailyNotifHour: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.SUKUN_DAILY_NOTIF_HOUR] ?: 9).coerceIn(0, 23) }
    val sukunDailyNotifMinute: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.SUKUN_DAILY_NOTIF_MINUTE] ?: 0).coerceIn(0, 59) }

    // Salawat Interval Reminders
    val salawatRemindersEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.SALAWAT_REMINDERS_ENABLED] ?: false }
    val salawatIntervalMinutes: Flow<Int> = dataStore.data.map { prefs ->
        val explicit = prefs[PreferenceKeys.SALAWAT_INTERVAL_MINUTES]
        if (explicit != null) {
            explicit.coerceIn(3, 60)
        } else {
            when (prefs[PreferenceKeys.SALAWAT_INTENSITY]) {
                "LOW" -> 60
                "HIGH" -> 10
                else -> DEFAULT_SALAWAT_INTERVAL_MINUTES
            }
        }
    }
    val salawatStartMode: Flow<String> =
        dataStore.data.map { prefs ->
            val raw = prefs[PreferenceKeys.SALAWAT_START_MODE]
            if (raw == SALAWAT_MODE_FIXED) SALAWAT_MODE_FIXED else SALAWAT_MODE_BEFORE_FAJR_30
        }
    val salawatStartHour: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.SALAWAT_START_HOUR] ?: DEFAULT_SALAWAT_START_HOUR).coerceIn(0, 22) }
    val salawatEndHour: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.SALAWAT_END_HOUR] ?: DEFAULT_SALAWAT_END_HOUR).coerceIn(1, 23) }

    // Calendar & Ramadan Mode (Phase 35: fully automatic by Hijri date)
    val ramadanModeAuto: Flow<Boolean> =
        dataStore.data.map { true }
    val ramadanManualForce: Flow<Boolean> =
        dataStore.data.map { false }
    val ramadanIftarNotifEnabled: Flow<Boolean> =
        dataStore.data.map { true }
    val ramadanIftarCannonEnabled: Flow<Boolean> =
        dataStore.data.map { true }
    val ramadanImsakEnabled: Flow<Boolean> =
        dataStore.data.map { true }
    val ramadanImsakMinutesBefore: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.RAMADAN_IMSAK_MINUTES_BEFORE] ?: DEFAULT_RAMADAN_IMSAK_MINUTES).coerceIn(5, 30) }
    val ramadanQiyamEnabled: Flow<Boolean> =
        dataStore.data.map { true }
    val ramadanQiyamAfterIshaMinutes: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.RAMADAN_QIYAM_AFTER_ISHA_MINUTES] ?: DEFAULT_RAMADAN_QIYAM_MINUTES).coerceIn(15, 60) }
    val hijriDayOffset: Flow<Int> =
        dataStore.data.map { 0 }
    val showCalendarOnHome: Flow<Boolean> =
        dataStore.data.map { true }

    // Seasonal Atmosphere (Phase 35: always automatic by Hijri date)
    val occasionPrefs: Flow<OccasionPrefs> = dataStore.data.map {
        OccasionPrefs(
            masterEnabled = true,
            animationsEnabled = true,
            ramadanEnabled = true,
            eidFitrEnabled = true,
            eidAdhaEnabled = true,
            otherEnabled = true
        )
    }

    // Duha Reminder
    val duhaReminderEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.DUHA_REMINDER_ENABLED] ?: false }

    // Tasbih State
    val tasbihState: Flow<TasbihState> = dataStore.data.map { prefs ->
        TasbihState(
            countMain = (prefs[PreferenceKeys.TASBIH_COUNT_MAIN] ?: 0).coerceAtLeast(0),
            targetMain = (prefs[PreferenceKeys.TASBIH_TARGET_MAIN] ?: 33).coerceIn(1, 10000),
            textMain = prefs[PreferenceKeys.TASBIH_TEXT_MAIN]?.takeIf { it.isNotBlank() } ?: "سبحان الله",
            countSalawat = (prefs[PreferenceKeys.TASBIH_COUNT_SALAWAT] ?: 0).coerceAtLeast(0),
            targetSalawat = (prefs[PreferenceKeys.TASBIH_TARGET_SALAWAT] ?: 100).coerceIn(1, 10000),
            totalLifetime = (prefs[PreferenceKeys.TASBIH_TOTAL_LIFETIME] ?: 0L).coerceAtLeast(0L)
        )
    }

    // Ongoing Prayer Times Notification
    val ongoingPrayersNotificationEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.ONGOING_PRAYERS_NOTIFICATION_ENABLED] ?: false }

    // Friday Special Settings
    val fridaySettings: Flow<FridaySettings> = dataStore.data.map { prefs ->
        FridaySettings(
            kahfEnabled = prefs[PreferenceKeys.FRIDAY_KAHF_ENABLED] ?: false,
            kahfHour = (prefs[PreferenceKeys.FRIDAY_KAHF_HOUR] ?: DEFAULT_FRIDAY_KAHF_HOUR).coerceIn(0, 23),
            kahfMinute = (prefs[PreferenceKeys.FRIDAY_KAHF_MINUTE] ?: DEFAULT_FRIDAY_KAHF_MINUTE).coerceIn(0, 59),
            firstAdhanEnabled = prefs[PreferenceKeys.FRIDAY_FIRST_ADHAN_ENABLED] ?: false,
            firstAdhanMinutesBeforeDhuhr = (prefs[PreferenceKeys.FRIDAY_FIRST_ADHAN_MINUTES] ?: DEFAULT_FRIDAY_FIRST_ADHAN_MINUTES).coerceIn(5, 90),
            firstAdhanMuezzinId = prefs[PreferenceKeys.FRIDAY_FIRST_ADHAN_MUEZZIN_ID] ?: PerPrayerSettings.DEFAULT_MUEZZIN_ID,
            secondAdhanEnabled = prefs[PreferenceKeys.FRIDAY_SECOND_ADHAN_ENABLED] ?: false,
            secondAdhanMinutesBeforeDhuhr = (prefs[PreferenceKeys.FRIDAY_SECOND_ADHAN_MINUTES] ?: DEFAULT_FRIDAY_SECOND_ADHAN_MINUTES).coerceIn(1, 45),
            secondAdhanMuezzinId = prefs[PreferenceKeys.FRIDAY_SECOND_ADHAN_MUEZZIN_ID] ?: PerPrayerSettings.DEFAULT_MUEZZIN_ID,
            khutbahDndEnabled = prefs[PreferenceKeys.FRIDAY_KHUTBAH_DND_ENABLED] ?: false,
            khutbahDndDurationMinutes = (prefs[PreferenceKeys.FRIDAY_KHUTBAH_DND_DURATION_MINUTES] ?: DEFAULT_FRIDAY_KHUTBAH_DURATION_MINUTES).coerceIn(15, 90),
            khutbahDndStartOffsetMinutes = (prefs[PreferenceKeys.FRIDAY_KHUTBAH_DND_START_OFFSET_MINUTES] ?: DEFAULT_FRIDAY_KHUTBAH_OFFSET_MINUTES).coerceIn(0, 30)
        )
    }

    // Phase 24/35: Ramadan Extras & Eid Takbeer (defaults automatically active)
    val ramadanIftarDuaEnabled: Flow<Boolean> =
        dataStore.data.map { true }
    val ramadanQiyamDndEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.RAMADAN_QIYAM_DND_ENABLED] ?: false }
    val ramadanQiyamDndOffsetMinutes: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.RAMADAN_QIYAM_DND_OFFSET_MINUTES] ?: DEFAULT_RAMADAN_QIYAM_MINUTES).coerceIn(15, 60) }
    val ramadanQiyamDndDurationMinutes: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.RAMADAN_QIYAM_DND_DURATION_MINUTES] ?: DEFAULT_RAMADAN_QIYAM_DND_DURATION_MINUTES).coerceIn(30, 120) }
    val ramadanTawashihFajrEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.RAMADAN_TAWASHIH_FAJR_ENABLED] ?: false }
    val ramadanTawashihMaghribEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.RAMADAN_TAWASHIH_MAGHRIB_ENABLED] ?: false }
    val ramadanTawashihAfterAdhan: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.RAMADAN_TAWASHIH_AFTER_ADHAN] ?: true }

    // Phase 24/35: Eid Takbeer (auto-enabled during Eid Hijri windows)
    val eidFitrTakbeerEnabled: Flow<Boolean> =
        dataStore.data.map { true }
    val eidAdhaTakbeerEnabled: Flow<Boolean> =
        dataStore.data.map { true }
    val eidAdhaTakbeerFrequency: Flow<EidAdhaTakbeerFrequency> = dataStore.data.map { prefs ->
        prefs[PreferenceKeys.EID_ADHA_TAKBEER_FREQUENCY]?.let {
            runCatching { EidAdhaTakbeerFrequency.valueOf(it) }.getOrDefault(EidAdhaTakbeerFrequency.AFTER_EACH_PRAYER)
        } ?: EidAdhaTakbeerFrequency.AFTER_EACH_PRAYER
    }

    // Phase 24: Voluntary Fasting
    val voluntaryFastingSettings: Flow<VoluntaryFastingSettings> = dataStore.data.map { prefs ->
        val set = mutableSetOf<VoluntaryFastType>()
        if (prefs[PreferenceKeys.FAST_SHAWWAL_ENABLED] == true) set.add(VoluntaryFastType.SHAWWAL_SIX)
        if (prefs[PreferenceKeys.FAST_TASUA_ASHURA_ENABLED] == true) set.add(VoluntaryFastType.TASUA_ASHURA)
        if (prefs[PreferenceKeys.FAST_MON_THU_ENABLED] == true) set.add(VoluntaryFastType.MONDAY_THURSDAY)
        if (prefs[PreferenceKeys.FAST_DAWUD_ENABLED] == true) set.add(VoluntaryFastType.DAWUD)
        if (prefs[PreferenceKeys.FAST_DHUL_HIJJAH_NINE_ENABLED] == true) set.add(VoluntaryFastType.DHUL_HIJJAH_NINE)
        if (prefs[PreferenceKeys.FAST_ARAFAH_ENABLED] == true) set.add(VoluntaryFastType.ARAFAH)
        if (prefs[PreferenceKeys.FAST_WHITE_DAYS_ENABLED] == true) set.add(VoluntaryFastType.WHITE_DAYS)
        VoluntaryFastingSettings(
            enabledTypes = set,
            reminderHour = (prefs[PreferenceKeys.FAST_REMINDER_HOUR] ?: DEFAULT_FAST_REMINDER_HOUR).coerceIn(0, 23),
            reminderMinute = (prefs[PreferenceKeys.FAST_REMINDER_MINUTE] ?: DEFAULT_FAST_REMINDER_MINUTE).coerceIn(0, 59)
        )
    }

    // Phase 24: Ruqyah Maher
    val ruqyahSettings: Flow<RuqyahSettings> = dataStore.data.map { prefs ->
        RuqyahSettings(
            lastPositionMs = (prefs[PreferenceKeys.RUQYAH_LAST_POSITION_MS] ?: 0L).coerceAtLeast(0L),
            loopEnabled = prefs[PreferenceKeys.RUQYAH_LOOP_ENABLED] ?: false,
            playbackSpeed = (prefs[PreferenceKeys.RUQYAH_PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.75f, 1.5f)
        )
    }

    // Pre-Prayer Preparation Reminders
    val prepRemindersEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PREP_REMINDERS_ENABLED] ?: false }
    val prepFajrEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PREP_FAJR_ENABLED] ?: true }
    val prepDhuhrEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PREP_DHUHR_ENABLED] ?: true }
    val prepAsrEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PREP_ASR_ENABLED] ?: true }
    val prepMaghribEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PREP_MAGHRIB_ENABLED] ?: true }
    val prepIshaEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PREP_ISHA_ENABLED] ?: true }
    val prepQiyamEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PREP_QIYAM_ENABLED] ?: false }
    val prepLeadMinutes: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.PREP_LEAD_MINUTES] ?: DEFAULT_PREP_LEAD_MINUTES).coerceIn(5, 60) }
    val prepQiyamLeadMinutes: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.PREP_QIYAM_LEAD_MINUTES] ?: DEFAULT_PREP_QIYAM_LEAD_MINUTES).coerceIn(10, 90) }

    val quranLastPosition: Flow<QuranLastPosition?> = dataStore.data.map { prefs ->
        val surah = prefs[PreferenceKeys.QURAN_LAST_SURAH] ?: return@map null
        val ayah = prefs[PreferenceKeys.QURAN_LAST_AYAH] ?: 1
        val updatedAt = prefs[PreferenceKeys.QURAN_LAST_UPDATED] ?: 0L
        if (surah in 1..114) {
            QuranLastPosition(
                surah = surah,
                ayah = ayah.coerceAtLeast(1),
                updatedAt = updatedAt
            )
        } else {
            null
        }
    }
    val quranFontSize: Flow<Float> =
        dataStore.data.map { (it[PreferenceKeys.QURAN_FONT_SIZE] ?: DEFAULT_QURAN_FONT_SIZE).coerceIn(MIN_QURAN_FONT_SIZE, MAX_QURAN_FONT_SIZE) }
    val quranWordSpacing: Flow<WordSpacing> = dataStore.data.map { prefs ->
        prefs[PreferenceKeys.QURAN_WORD_SPACING]?.let {
            runCatching { WordSpacing.valueOf(it) }.getOrDefault(WordSpacing.NORMAL)
        } ?: WordSpacing.NORMAL
    }
    val quranFontFamily: Flow<QuranFontChoice> = dataStore.data.map { prefs ->
        prefs[PreferenceKeys.QURAN_FONT_FAMILY]?.let {
            runCatching { QuranFontChoice.valueOf(it) }.getOrDefault(QuranFontChoice.AMIRI)
        } ?: QuranFontChoice.AMIRI
    }
    val quranViewMode: Flow<QuranViewMode> = dataStore.data.map { prefs ->
        prefs[PreferenceKeys.QURAN_VIEW_MODE]?.let {
            runCatching { QuranViewMode.valueOf(it) }.getOrDefault(QuranViewMode.AYAH)
        } ?: QuranViewMode.AYAH
    }
    val quranLastPage: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.QURAN_LAST_PAGE] ?: 1).coerceIn(1, 604) }

    val quranReadingPreferences: Flow<QuranReadingPreferences> = dataStore.data.map { prefs ->
        val mode = prefs[PreferenceKeys.QURAN_READING_MODE]?.let {
            runCatching { QuranReadingMode.valueOf(it) }.getOrDefault(QuranReadingMode.NORMAL)
        } ?: QuranReadingMode.NORMAL
        val direction = prefs[PreferenceKeys.QURAN_PAGE_TURN_DIRECTION]?.let {
            runCatching { PageTurnDirection.valueOf(it) }.getOrDefault(PageTurnDirection.HORIZONTAL)
        } ?: PageTurnDirection.HORIZONTAL
        val unit = prefs[PreferenceKeys.QURAN_WIRD_UNIT]?.let {
            runCatching { DailyWirdUnit.valueOf(it) }.getOrDefault(DailyWirdUnit.PAGES)
        } ?: DailyWirdUnit.PAGES
        val defaultTarget = if (unit == DailyWirdUnit.PAGES) 2 else 20
        val target = DailyWirdLogic.sanitizeTarget(
            unit = unit,
            rawTarget = prefs[PreferenceKeys.QURAN_WIRD_TARGET] ?: defaultTarget
        )
        val storedDate = prefs[PreferenceKeys.QURAN_WIRD_DATE_ISO] ?: ""
        val todayIso = LocalDate.now().toString()
        val storedPages = prefs[PreferenceKeys.QURAN_WIRD_PAGES_READ]
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.toSet()
            ?: emptySet()
        val storedAyahs = prefs[PreferenceKeys.QURAN_WIRD_AYAHS_READ]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()
        val (pagesToday, ayahsToday) = DailyWirdLogic.resolveForDate(
            storedDateIso = storedDate,
            todayIso = todayIso,
            storedPages = storedPages,
            storedAyahs = storedAyahs
        )
        val memoKeys = prefs[PreferenceKeys.QURAN_MEMO_PROGRESS_KEYS]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()

        QuranReadingPreferences(
            readingMode = mode,
            pageTurnDirection = direction,
            allowRotation = prefs[PreferenceKeys.QURAN_ALLOW_ROTATION] ?: false,
            autoPageTurnEnabled = prefs[PreferenceKeys.QURAN_AUTO_PAGE_TURN_ENABLED] ?: false,
            autoPageTurnSeconds = AutoPageTurnLogic.sanitizeSpeedSeconds(
                prefs[PreferenceKeys.QURAN_AUTO_PAGE_TURN_SECONDS] ?: AutoPageTurnLogic.DEFAULT_SPEED_SECONDS
            ),
            keepScreenOn = prefs[PreferenceKeys.QURAN_KEEP_SCREEN_ON] ?: true,
            nightAutoAtNight = prefs[PreferenceKeys.QURAN_NIGHT_AUTO_AT_NIGHT] ?: false,
            memoRepeatTarget = (prefs[PreferenceKeys.QURAN_MEMO_REPEAT_TARGET] ?: 3).coerceIn(3, 10),
            memorizedAyahKeys = memoKeys,
            wirdUnit = unit,
            wirdTarget = target,
            wirdDateIso = todayIso,
            wirdPagesRead = pagesToday,
            wirdAyahsRead = ayahsToday
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[PreferenceKeys.THEME_MODE] = mode.name }
    }

    suspend fun toggleThemeMode() {
        dataStore.edit { prefs ->
            val current = prefs[PreferenceKeys.THEME_MODE] ?: ThemeMode.ART.name
            prefs[PreferenceKeys.THEME_MODE] =
                if (current == ThemeMode.ART.name) ThemeMode.LOGIC.name else ThemeMode.ART.name
        }
    }

    suspend fun setCalculationMethod(method: PrayerMethod) {
        dataStore.edit { it[PreferenceKeys.CALCULATION_METHOD] = method.name }
    }

    suspend fun setAsrMadhab(madhab: AsrMadhab) {
        dataStore.edit { it[PreferenceKeys.ASR_MADHAB] = madhab.name }
    }

    suspend fun setUserLocation(
        location: UserLocation,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.LAST_LAT] = location.latitude
            prefs[PreferenceKeys.LAST_LNG] = location.longitude
            prefs[PreferenceKeys.LAST_LOCATION_NAME] = location.name
            prefs[PreferenceKeys.LAST_LOCATION_TIMESTAMP] = timestampMs
        }
    }

    suspend fun getLastLocationTimestamp(): Long =
        dataStore.data.map { it[PreferenceKeys.LAST_LOCATION_TIMESTAMP] ?: 0L }.first()

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[PreferenceKeys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setIntroCompleted(completed: Boolean) {
        dataStore.edit { it[PreferenceKeys.INTRO_COMPLETED] = completed }
    }

    suspend fun isIntroCompleted(): Boolean =
        dataStore.data.first()[PreferenceKeys.INTRO_COMPLETED] ?: false

    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setLanguage(lang: String) {
        dataStore.edit { it[PreferenceKeys.LANGUAGE] = lang }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setPreAdhanEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PRE_ADHAN_ENABLED] = enabled }
    }

    suspend fun setPreAdhanMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.PRE_ADHAN_MINUTES] = minutes }
    }

    suspend fun setAdhanAudioEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.ADHAN_AUDIO_ENABLED] = enabled }
    }

    suspend fun setFocusModeEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.FOCUS_MODE_ENABLED] = enabled }
    }

    suspend fun setFocusModeDurationMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.FOCUS_MODE_DURATION_MINUTES] = minutes.coerceIn(5, 60) }
    }

    suspend fun setFocusModeActive(active: Boolean) {
        dataStore.edit { it[PreferenceKeys.FOCUS_MODE_ACTIVE] = active }
    }

    suspend fun setFocusModeEndTimeMs(endTimeMs: Long) {
        dataStore.edit { it[PreferenceKeys.FOCUS_MODE_END_TIME_MS] = endTimeMs.coerceAtLeast(0L) }
    }

    suspend fun setFocusModePrevFilter(filter: Int?) {
        dataStore.edit { prefs ->
            if (filter == null) {
                prefs.remove(PreferenceKeys.FOCUS_MODE_PREV_FILTER)
            } else {
                prefs[PreferenceKeys.FOCUS_MODE_PREV_FILTER] = filter
            }
        }
    }

    suspend fun clearFocusModeRuntimeState() {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.FOCUS_MODE_ACTIVE] = false
            prefs[PreferenceKeys.FRIDAY_KHUTBAH_DND_ACTIVE] = false
            prefs[PreferenceKeys.RAMADAN_QIYAM_DND_ACTIVE] = false
            prefs[PreferenceKeys.FOCUS_MODE_END_TIME_MS] = 0L
            prefs[PreferenceKeys.DND_MANAGED_END_EPOCH_MS] = 0L
            prefs.remove(PreferenceKeys.FOCUS_MODE_PREV_FILTER)
        }
    }

    suspend fun setDailyDhikrEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.DAILY_DHIKR_ENABLED] = enabled }
    }

    suspend fun setDailyDhikrTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.DAILY_DHIKR_HOUR] = hour.coerceIn(0, 23)
            prefs[PreferenceKeys.DAILY_DHIKR_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    // Salawat Interval Reminders setters
    suspend fun setSalawatRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SALAWAT_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setSalawatIntervalMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.SALAWAT_INTERVAL_MINUTES] = minutes.coerceIn(3, 60) }
    }

    suspend fun setSalawatHours(startHour: Int, endHour: Int) {
        val safeStart = startHour.coerceIn(0, 22)
        val safeEnd = endHour.coerceIn(safeStart + 1, 23)
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.SALAWAT_START_MODE] = SALAWAT_MODE_FIXED
            prefs[PreferenceKeys.SALAWAT_START_HOUR] = safeStart
            prefs[PreferenceKeys.SALAWAT_END_HOUR] = safeEnd
        }
    }

    suspend fun setSalawatStartMode(mode: String) {
        val safeMode = if (mode == SALAWAT_MODE_FIXED) SALAWAT_MODE_FIXED else SALAWAT_MODE_BEFORE_FAJR_30
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.SALAWAT_START_MODE] = safeMode
        }
    }

    suspend fun setSalawatSchedule(mode: String, startHour: Int, endHour: Int) {
        val safeMode = if (mode == SALAWAT_MODE_FIXED) SALAWAT_MODE_FIXED else SALAWAT_MODE_BEFORE_FAJR_30
        val safeStart = startHour.coerceIn(0, 22)
        val safeEnd = endHour.coerceIn(safeStart + 1, 23)
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.SALAWAT_START_MODE] = safeMode
            prefs[PreferenceKeys.SALAWAT_START_HOUR] = safeStart
            prefs[PreferenceKeys.SALAWAT_END_HOUR] = safeEnd
        }
    }

    // Calendar & Ramadan Mode setters
    suspend fun setRamadanModeAuto(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_MODE_AUTO] = enabled }
    }

    suspend fun setRamadanManualForce(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_MANUAL_FORCE] = enabled }
    }

    suspend fun setRamadanIftarNotifEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_IFTAR_NOTIF_ENABLED] = enabled }
    }

    suspend fun setRamadanIftarCannonEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_IFTAR_CANNON_ENABLED] = enabled }
    }

    suspend fun setRamadanImsakEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_IMSAK_ENABLED] = enabled }
    }

    suspend fun setRamadanImsakMinutesBefore(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_IMSAK_MINUTES_BEFORE] = minutes.coerceIn(5, 30) }
    }

    suspend fun setRamadanQiyamEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_QIYAM_ENABLED] = enabled }
    }

    suspend fun setRamadanQiyamAfterIshaMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_QIYAM_AFTER_ISHA_MINUTES] = minutes.coerceIn(15, 60) }
    }

    suspend fun setHijriDayOffset(offset: Int) {
        dataStore.edit { it[PreferenceKeys.HIJRI_DAY_OFFSET] = offset.coerceIn(-2, 2) }
    }

    suspend fun setShowCalendarOnHome(show: Boolean) {
        dataStore.edit { it[PreferenceKeys.SHOW_CALENDAR_ON_HOME] = show }
    }

    // Seasonal Atmosphere setters
    suspend fun setSeasonalAtmosphereEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SEASONAL_ATMOSPHERE_ENABLED] = enabled }
    }

    suspend fun setSeasonalAnimationsEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SEASONAL_ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setSeasonalRamadanEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SEASONAL_RAMADAN_ENABLED] = enabled }
    }

    suspend fun setSeasonalEidFitrEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SEASONAL_EID_FITR_ENABLED] = enabled }
    }

    suspend fun setSeasonalEidAdhaEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SEASONAL_EID_ADHA_ENABLED] = enabled }
    }

    suspend fun setSeasonalOtherEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SEASONAL_OTHER_ENABLED] = enabled }
    }

    // Duha Reminder & Tasbih setters
    suspend fun setDuhaReminderEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.DUHA_REMINDER_ENABLED] = enabled }
    }

    suspend fun isDuhaReminderEnabled(): Boolean = duhaReminderEnabled.first()

    suspend fun setOngoingPrayersNotificationEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.ONGOING_PRAYERS_NOTIFICATION_ENABLED] = enabled }
    }

    suspend fun isOngoingPrayersNotificationEnabled(): Boolean = ongoingPrayersNotificationEnabled.first()

    // Friday Special Settings setters & getters
    suspend fun getFridaySettings(): FridaySettings = fridaySettings.first()

    suspend fun setFridayKahfEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_KAHF_ENABLED] = enabled }
    }

    suspend fun setFridayKahfTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.FRIDAY_KAHF_HOUR] = hour.coerceIn(0, 23)
            prefs[PreferenceKeys.FRIDAY_KAHF_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setFridayFirstAdhanEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_FIRST_ADHAN_ENABLED] = enabled }
    }

    suspend fun setFridayFirstAdhanMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_FIRST_ADHAN_MINUTES] = minutes.coerceIn(5, 90) }
    }

    suspend fun setFridayFirstAdhanMuezzinId(muezzinId: String) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_FIRST_ADHAN_MUEZZIN_ID] = muezzinId }
    }

    suspend fun setFridaySecondAdhanEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_SECOND_ADHAN_ENABLED] = enabled }
    }

    suspend fun setFridaySecondAdhanMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_SECOND_ADHAN_MINUTES] = minutes.coerceIn(1, 45) }
    }

    suspend fun setFridaySecondAdhanMuezzinId(muezzinId: String) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_SECOND_ADHAN_MUEZZIN_ID] = muezzinId }
    }

    suspend fun setFridayKhutbahDndEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_KHUTBAH_DND_ENABLED] = enabled }
    }

    suspend fun setFridayKhutbahDndDurationMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_KHUTBAH_DND_DURATION_MINUTES] = minutes.coerceIn(15, 90) }
    }

    suspend fun setFridayKhutbahDndStartOffsetMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_KHUTBAH_DND_START_OFFSET_MINUTES] = minutes.coerceIn(0, 30) }
    }

    suspend fun isFridayKhutbahDndActive(): Boolean =
        dataStore.data.map { it[PreferenceKeys.FRIDAY_KHUTBAH_DND_ACTIVE] ?: false }.first()

    suspend fun setFridayKhutbahDndActive(active: Boolean) {
        dataStore.edit { it[PreferenceKeys.FRIDAY_KHUTBAH_DND_ACTIVE] = active }
    }

    suspend fun incrementTasbihMain() {
        dataStore.edit { prefs ->
            val current = (prefs[PreferenceKeys.TASBIH_COUNT_MAIN] ?: 0).coerceAtLeast(0)
            val lifetime = (prefs[PreferenceKeys.TASBIH_TOTAL_LIFETIME] ?: 0L).coerceAtLeast(0L)
            prefs[PreferenceKeys.TASBIH_COUNT_MAIN] = current + 1
            prefs[PreferenceKeys.TASBIH_TOTAL_LIFETIME] = lifetime + 1L
        }
    }

    suspend fun resetTasbihMain() {
        dataStore.edit { it[PreferenceKeys.TASBIH_COUNT_MAIN] = 0 }
    }

    suspend fun setTasbihMainTarget(target: Int) {
        dataStore.edit { it[PreferenceKeys.TASBIH_TARGET_MAIN] = target.coerceIn(1, 10000) }
    }

    suspend fun setTasbihMainText(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        dataStore.edit { it[PreferenceKeys.TASBIH_TEXT_MAIN] = clean }
    }

    suspend fun incrementTasbihSalawat() {
        dataStore.edit { prefs ->
            val current = (prefs[PreferenceKeys.TASBIH_COUNT_SALAWAT] ?: 0).coerceAtLeast(0)
            val lifetime = (prefs[PreferenceKeys.TASBIH_TOTAL_LIFETIME] ?: 0L).coerceAtLeast(0L)
            prefs[PreferenceKeys.TASBIH_COUNT_SALAWAT] = current + 1
            prefs[PreferenceKeys.TASBIH_TOTAL_LIFETIME] = lifetime + 1L
        }
    }

    suspend fun resetTasbihSalawat() {
        dataStore.edit { it[PreferenceKeys.TASBIH_COUNT_SALAWAT] = 0 }
    }

    suspend fun setTasbihSalawatTarget(target: Int) {
        dataStore.edit { it[PreferenceKeys.TASBIH_TARGET_SALAWAT] = target.coerceIn(1, 10000) }
    }

    // Pre-Prayer Preparation Reminders setters
    suspend fun setPrepRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PREP_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setPrepFajrEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PREP_FAJR_ENABLED] = enabled }
    }

    suspend fun setPrepDhuhrEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PREP_DHUHR_ENABLED] = enabled }
    }

    suspend fun setPrepAsrEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PREP_ASR_ENABLED] = enabled }
    }

    suspend fun setPrepMaghribEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PREP_MAGHRIB_ENABLED] = enabled }
    }

    suspend fun setPrepIshaEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PREP_ISHA_ENABLED] = enabled }
    }

    suspend fun setPrepQiyamEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PREP_QIYAM_ENABLED] = enabled }
    }

    suspend fun setPrepLeadMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.PREP_LEAD_MINUTES] = minutes.coerceIn(5, 60) }
    }

    suspend fun setPrepQiyamLeadMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.PREP_QIYAM_LEAD_MINUTES] = minutes.coerceIn(10, 90) }
    }

    suspend fun getThemeMode(): ThemeMode = themeMode.first()
    suspend fun getCurrentMethod(): PrayerMethod = calculationMethod.first()
    suspend fun getCurrentMadhab(): AsrMadhab = asrMadhab.first()
    suspend fun getCurrentLocation(): UserLocation? = userLocation.first()
    suspend fun areNotificationsEnabled(): Boolean = notificationsEnabled.first()
    suspend fun isPreAdhanEnabled(): Boolean = preAdhanEnabled.first()
    suspend fun getPreAdhanMinutes(): Int = preAdhanMinutes.first()
    suspend fun isAdhanAudioEnabled(): Boolean = adhanAudioEnabled.first()
    suspend fun getAdhanUseMediaUsage(): Boolean =
        dataStore.data.map { it[PreferenceKeys.ADHAN_USE_MEDIA_USAGE] ?: false }.first()
    suspend fun isFocusModeEnabled(): Boolean = focusModeEnabled.first()
    suspend fun getFocusModeDurationMinutes(): Int = focusModeDurationMinutes.first()
    suspend fun isFocusModeActive(): Boolean =
        dataStore.data.map { it[PreferenceKeys.FOCUS_MODE_ACTIVE] ?: false }.first()
    suspend fun getFocusModeEndTimeMs(): Long =
        dataStore.data.map { it[PreferenceKeys.FOCUS_MODE_END_TIME_MS] ?: 0L }.first()
    suspend fun getFocusModePrevFilter(): Int? =
        dataStore.data.map { it[PreferenceKeys.FOCUS_MODE_PREV_FILTER] }.first()
    suspend fun isDailyDhikrEnabled(): Boolean = dailyDhikrEnabled.first()
    suspend fun getDailyDhikrTime(): Pair<Int, Int> =
        dataStore.data.map { prefs ->
            val hour = (prefs[PreferenceKeys.DAILY_DHIKR_HOUR] ?: 8).coerceIn(0, 23)
            val minute = (prefs[PreferenceKeys.DAILY_DHIKR_MINUTE] ?: 0).coerceIn(0, 59)
            hour to minute
        }.first()

    suspend fun isSukunDailyNotifEnabled(): Boolean = sukunDailyNotifEnabled.first()

    suspend fun getSukunDailyNotifTime(): Pair<Int, Int> =
        dataStore.data.map { prefs ->
            val hour = (prefs[PreferenceKeys.SUKUN_DAILY_NOTIF_HOUR] ?: 9).coerceIn(0, 23)
            val minute = (prefs[PreferenceKeys.SUKUN_DAILY_NOTIF_MINUTE] ?: 0).coerceIn(0, 59)
            hour to minute
        }.first()

    suspend fun setSukunDailyNotifEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SUKUN_DAILY_NOTIF_ENABLED] = enabled }
    }

    suspend fun setSukunDailyNotifTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.SUKUN_DAILY_NOTIF_HOUR] = hour.coerceIn(0, 23)
            prefs[PreferenceKeys.SUKUN_DAILY_NOTIF_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun isSalawatRemindersEnabled(): Boolean = salawatRemindersEnabled.first()
    suspend fun getSalawatIntervalMinutes(): Int = salawatIntervalMinutes.first()
    suspend fun getSalawatStartMode(): String = salawatStartMode.first()
    suspend fun getSalawatHours(): Pair<Int, Int> = salawatStartHour.first() to salawatEndHour.first()

    suspend fun isRamadanModeAuto(): Boolean = ramadanModeAuto.first()
    suspend fun isRamadanManualForce(): Boolean = ramadanManualForce.first()
    suspend fun isRamadanIftarNotifEnabled(): Boolean = ramadanIftarNotifEnabled.first()
    suspend fun isRamadanIftarCannonEnabled(): Boolean = ramadanIftarCannonEnabled.first()
    suspend fun isRamadanImsakEnabled(): Boolean = ramadanImsakEnabled.first()
    suspend fun getRamadanImsakMinutesBefore(): Int = ramadanImsakMinutesBefore.first()
    suspend fun isRamadanQiyamEnabled(): Boolean = ramadanQiyamEnabled.first()
    suspend fun getRamadanQiyamAfterIshaMinutes(): Int = ramadanQiyamAfterIshaMinutes.first()
    suspend fun getHijriDayOffset(): Int = hijriDayOffset.first()
    suspend fun isShowCalendarOnHome(): Boolean = showCalendarOnHome.first()

    // Phase 24 getters & setters
    suspend fun isRamadanIftarDuaEnabled(): Boolean = ramadanIftarDuaEnabled.first()
    suspend fun setRamadanIftarDuaEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_IFTAR_DUA_ENABLED] = enabled }
    }

    suspend fun getRamadanIftarDuaPlayedDate(): String =
        dataStore.data.map { it[PreferenceKeys.RAMADAN_IFTAR_DUA_PLAYED_DATE].orEmpty() }.first()

    suspend fun setRamadanIftarDuaPlayedDate(dateIso: String) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_IFTAR_DUA_PLAYED_DATE] = dateIso }
    }

    suspend fun isRamadanQiyamDndEnabled(): Boolean = ramadanQiyamDndEnabled.first()
    suspend fun setRamadanQiyamDndEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_QIYAM_DND_ENABLED] = enabled }
    }

    suspend fun getRamadanQiyamDndOffsetMinutes(): Int = ramadanQiyamDndOffsetMinutes.first()
    suspend fun setRamadanQiyamDndOffsetMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_QIYAM_DND_OFFSET_MINUTES] = minutes.coerceIn(15, 60) }
    }

    suspend fun getRamadanQiyamDndDurationMinutes(): Int = ramadanQiyamDndDurationMinutes.first()
    suspend fun setRamadanQiyamDndDurationMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_QIYAM_DND_DURATION_MINUTES] = minutes.coerceIn(30, 120) }
    }

    suspend fun isRamadanQiyamDndActive(): Boolean =
        dataStore.data.map { it[PreferenceKeys.RAMADAN_QIYAM_DND_ACTIVE] ?: false }.first()

    suspend fun setRamadanQiyamDndActive(active: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_QIYAM_DND_ACTIVE] = active }
    }

    suspend fun getDndManagedEndEpochMs(): Long =
        dataStore.data.map { it[PreferenceKeys.DND_MANAGED_END_EPOCH_MS] ?: 0L }.first()

    suspend fun setDndManagedEndEpochMs(epochMs: Long) {
        dataStore.edit { it[PreferenceKeys.DND_MANAGED_END_EPOCH_MS] = epochMs.coerceAtLeast(0L) }
    }

    suspend fun isRamadanTawashihFajrEnabled(): Boolean = ramadanTawashihFajrEnabled.first()
    suspend fun setRamadanTawashihFajrEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_TAWASHIH_FAJR_ENABLED] = enabled }
    }

    suspend fun isRamadanTawashihMaghribEnabled(): Boolean = ramadanTawashihMaghribEnabled.first()
    suspend fun setRamadanTawashihMaghribEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_TAWASHIH_MAGHRIB_ENABLED] = enabled }
    }

    suspend fun isRamadanTawashihAfterAdhan(): Boolean = ramadanTawashihAfterAdhan.first()
    suspend fun setRamadanTawashihAfterAdhan(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RAMADAN_TAWASHIH_AFTER_ADHAN] = enabled }
    }

    suspend fun isEidFitrTakbeerEnabled(): Boolean = eidFitrTakbeerEnabled.first()
    suspend fun setEidFitrTakbeerEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.EID_FITR_TAKBEER_ENABLED] = enabled }
    }

    suspend fun isEidAdhaTakbeerEnabled(): Boolean = eidAdhaTakbeerEnabled.first()
    suspend fun setEidAdhaTakbeerEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.EID_ADHA_TAKBEER_ENABLED] = enabled }
    }

    suspend fun getEidAdhaTakbeerFrequency(): EidAdhaTakbeerFrequency = eidAdhaTakbeerFrequency.first()
    suspend fun setEidAdhaTakbeerFrequency(frequency: EidAdhaTakbeerFrequency) {
        dataStore.edit { it[PreferenceKeys.EID_ADHA_TAKBEER_FREQUENCY] = frequency.name }
    }

    suspend fun getVoluntaryFastingSettings(): VoluntaryFastingSettings = voluntaryFastingSettings.first()
    suspend fun setVoluntaryFastEnabled(type: VoluntaryFastType, enabled: Boolean) {
        val key = when (type) {
            VoluntaryFastType.SHAWWAL_SIX -> PreferenceKeys.FAST_SHAWWAL_ENABLED
            VoluntaryFastType.TASUA_ASHURA -> PreferenceKeys.FAST_TASUA_ASHURA_ENABLED
            VoluntaryFastType.MONDAY_THURSDAY -> PreferenceKeys.FAST_MON_THU_ENABLED
            VoluntaryFastType.DAWUD -> PreferenceKeys.FAST_DAWUD_ENABLED
            VoluntaryFastType.DHUL_HIJJAH_NINE -> PreferenceKeys.FAST_DHUL_HIJJAH_NINE_ENABLED
            VoluntaryFastType.ARAFAH -> PreferenceKeys.FAST_ARAFAH_ENABLED
            VoluntaryFastType.WHITE_DAYS -> PreferenceKeys.FAST_WHITE_DAYS_ENABLED
        }
        dataStore.edit { it[key] = enabled }
    }

    suspend fun setVoluntaryFastReminderTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.FAST_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[PreferenceKeys.FAST_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun getRuqyahSettings(): RuqyahSettings = ruqyahSettings.first()
    suspend fun setRuqyahLastPositionMs(posMs: Long) {
        dataStore.edit { it[PreferenceKeys.RUQYAH_LAST_POSITION_MS] = posMs.coerceAtLeast(0L) }
    }
    suspend fun setRuqyahLoopEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.RUQYAH_LOOP_ENABLED] = enabled }
    }
    suspend fun setRuqyahPlaybackSpeed(speed: Float) {
        dataStore.edit { it[PreferenceKeys.RUQYAH_PLAYBACK_SPEED] = speed.coerceIn(0.75f, 1.5f) }
    }

    suspend fun isRamadanModeActiveNow(date: LocalDate = LocalDate.now()): Boolean =
        IslamicDateHelper.isRamadan(date, 0)

    fun isRamadanModeActive(
        @Suppress("UNUSED_PARAMETER") auto: Boolean,
        @Suppress("UNUSED_PARAMETER") manualForce: Boolean,
        hijriOffset: Int,
        date: LocalDate = LocalDate.now()
    ): Boolean = IslamicDateHelper.isRamadan(date, hijriOffset)

    suspend fun ensureAutoOccasionPrefsMigrated() {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.RAMADAN_MODE_AUTO] = true
            prefs[PreferenceKeys.RAMADAN_MANUAL_FORCE] = false
            prefs[PreferenceKeys.HIJRI_DAY_OFFSET] = 0
            prefs[PreferenceKeys.SHOW_CALENDAR_ON_HOME] = true
            prefs[PreferenceKeys.RAMADAN_IFTAR_NOTIF_ENABLED] = true
            prefs[PreferenceKeys.RAMADAN_IFTAR_CANNON_ENABLED] = true
            prefs[PreferenceKeys.RAMADAN_IMSAK_ENABLED] = true
            prefs[PreferenceKeys.RAMADAN_QIYAM_ENABLED] = true
            prefs[PreferenceKeys.RAMADAN_IFTAR_DUA_ENABLED] = true
            prefs[PreferenceKeys.SEASONAL_ATMOSPHERE_ENABLED] = true
            prefs[PreferenceKeys.SEASONAL_ANIMATIONS_ENABLED] = true
            prefs[PreferenceKeys.SEASONAL_RAMADAN_ENABLED] = true
            prefs[PreferenceKeys.SEASONAL_EID_FITR_ENABLED] = true
            prefs[PreferenceKeys.SEASONAL_EID_ADHA_ENABLED] = true
            prefs[PreferenceKeys.SEASONAL_OTHER_ENABLED] = true
            prefs[PreferenceKeys.EID_FITR_TAKBEER_ENABLED] = true
            prefs[PreferenceKeys.EID_ADHA_TAKBEER_ENABLED] = true
        }
    }

    suspend fun isPrepRemindersEnabled(): Boolean = prepRemindersEnabled.first()
    suspend fun isPrepFajrEnabled(): Boolean = prepFajrEnabled.first()
    suspend fun isPrepDhuhrEnabled(): Boolean = prepDhuhrEnabled.first()
    suspend fun isPrepAsrEnabled(): Boolean = prepAsrEnabled.first()
    suspend fun isPrepMaghribEnabled(): Boolean = prepMaghribEnabled.first()
    suspend fun isPrepIshaEnabled(): Boolean = prepIshaEnabled.first()
    suspend fun isPrepQiyamEnabled(): Boolean = prepQiyamEnabled.first()
    suspend fun getPrepLeadMinutes(): Int = prepLeadMinutes.first()
    suspend fun getPrepQiyamLeadMinutes(): Int = prepQiyamLeadMinutes.first()

    suspend fun setQuranLastPosition(surah: Int, ayah: Int) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.QURAN_LAST_SURAH] = surah
            prefs[PreferenceKeys.QURAN_LAST_AYAH] = ayah.coerceAtLeast(1)
            prefs[PreferenceKeys.QURAN_LAST_UPDATED] = System.currentTimeMillis()
        }
    }
    suspend fun setQuranFontSize(sizeSp: Float) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.QURAN_FONT_SIZE] = sizeSp.coerceIn(MIN_QURAN_FONT_SIZE, MAX_QURAN_FONT_SIZE)
        }
    }
    suspend fun getQuranLastPosition(): QuranLastPosition? = quranLastPosition.first()
    suspend fun setQuranWordSpacing(spacing: WordSpacing) {
        dataStore.edit { it[PreferenceKeys.QURAN_WORD_SPACING] = spacing.name }
    }
    suspend fun setQuranFontFamily(family: QuranFontChoice) {
        dataStore.edit { it[PreferenceKeys.QURAN_FONT_FAMILY] = family.name }
    }
    suspend fun setQuranViewMode(mode: QuranViewMode) {
        dataStore.edit { it[PreferenceKeys.QURAN_VIEW_MODE] = mode.name }
    }
    suspend fun setQuranLastPage(page: Int) {
        dataStore.edit { it[PreferenceKeys.QURAN_LAST_PAGE] = page.coerceIn(1, 604) }
    }

    suspend fun getQuranReadingPreferences(): QuranReadingPreferences = quranReadingPreferences.first()

    suspend fun setQuranReadingMode(mode: QuranReadingMode) {
        dataStore.edit { it[PreferenceKeys.QURAN_READING_MODE] = mode.name }
    }

    suspend fun setQuranPageTurnDirection(direction: PageTurnDirection) {
        dataStore.edit { it[PreferenceKeys.QURAN_PAGE_TURN_DIRECTION] = direction.name }
    }

    suspend fun setQuranAllowRotation(allow: Boolean) {
        dataStore.edit { it[PreferenceKeys.QURAN_ALLOW_ROTATION] = allow }
    }

    suspend fun setQuranAutoPageTurnEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.QURAN_AUTO_PAGE_TURN_ENABLED] = enabled }
    }

    suspend fun setQuranAutoPageTurnSeconds(seconds: Int) {
        dataStore.edit {
            it[PreferenceKeys.QURAN_AUTO_PAGE_TURN_SECONDS] = AutoPageTurnLogic.sanitizeSpeedSeconds(seconds)
        }
    }

    suspend fun setQuranKeepScreenOn(keepOn: Boolean) {
        dataStore.edit { it[PreferenceKeys.QURAN_KEEP_SCREEN_ON] = keepOn }
    }

    suspend fun setQuranNightAutoAtNight(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.QURAN_NIGHT_AUTO_AT_NIGHT] = enabled }
    }

    suspend fun setQuranMemoRepeatTarget(count: Int) {
        dataStore.edit { it[PreferenceKeys.QURAN_MEMO_REPEAT_TARGET] = count.coerceIn(3, 10) }
    }

    suspend fun toggleAyahMemorized(surahNumber: Int, ayahNumber: Int) {
        if (surahNumber !in 1..114 || ayahNumber < 1) return
        val key = MemorizationProgressLogic.keyFor(surahNumber, ayahNumber)
        dataStore.edit { prefs ->
            val current = prefs[PreferenceKeys.QURAN_MEMO_PROGRESS_KEYS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toMutableSet()
                ?: mutableSetOf()
            if (key in current) current.remove(key) else current.add(key)
            prefs[PreferenceKeys.QURAN_MEMO_PROGRESS_KEYS] = current.sorted().joinToString(",")
        }
    }

    suspend fun setDailyWirdTarget(unit: DailyWirdUnit, target: Int) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.QURAN_WIRD_UNIT] = unit.name
            prefs[PreferenceKeys.QURAN_WIRD_TARGET] = DailyWirdLogic.sanitizeTarget(unit, target)
        }
    }

    suspend fun recordDailyWirdRead(
        pageNumber: Int? = null,
        surahNumber: Int? = null,
        ayahNumber: Int? = null,
        dateIso: String = LocalDate.now().toString()
    ) {
        dataStore.edit { prefs ->
            val existingDate = prefs[PreferenceKeys.QURAN_WIRD_DATE_ISO] ?: ""
            val pagesSet = if (existingDate == dateIso) {
                prefs[PreferenceKeys.QURAN_WIRD_PAGES_READ]
                    ?.split(",")
                    ?.mapNotNull { it.trim().toIntOrNull() }
                    ?.toMutableSet()
                    ?: mutableSetOf()
            } else {
                mutableSetOf()
            }
            val ayahsSet = if (existingDate == dateIso) {
                prefs[PreferenceKeys.QURAN_WIRD_AYAHS_READ]
                    ?.split(",")
                    ?.map { it.trim() }
                    ?.filter { it.isNotBlank() }
                    ?.toMutableSet()
                    ?: mutableSetOf()
            } else {
                mutableSetOf()
            }

            if (pageNumber != null && pageNumber in 1..604) {
                pagesSet.add(pageNumber)
            }
            if (surahNumber != null && ayahNumber != null && surahNumber in 1..114 && ayahNumber >= 1) {
                ayahsSet.add(MemorizationProgressLogic.keyFor(surahNumber, ayahNumber))
            }

            prefs[PreferenceKeys.QURAN_WIRD_DATE_ISO] = dateIso
            prefs[PreferenceKeys.QURAN_WIRD_PAGES_READ] = pagesSet.sorted().joinToString(",")
            prefs[PreferenceKeys.QURAN_WIRD_AYAHS_READ] = ayahsSet.sorted().joinToString(",")
        }
    }

    // Per-Prayer Settings
    fun perPrayerSettingsFlow(prayer: PrayerName): Flow<PerPrayerSettings> =
        dataStore.data.map { prefs -> resolvePerPrayerSettings(prefs, prayer) }

    fun allPerPrayerSettingsFlow(): Flow<Map<PrayerName, PerPrayerSettings>> =
        dataStore.data.map { prefs ->
            PerPrayerSettings.CONFIGURABLE_PRAYERS.associateWith { prayer ->
                resolvePerPrayerSettings(prefs, prayer)
            }
        }

    suspend fun getPerPrayerSettings(prayer: PrayerName): PerPrayerSettings {
        ensurePerPrayerMigrated()
        return dataStore.data.map { prefs -> resolvePerPrayerSettings(prefs, prayer) }.first()
    }

    suspend fun setPerPrayerSettings(prayer: PrayerName, settings: PerPrayerSettings) {
        val key = preferenceKeyFor(prayer) ?: return
        val normalizedSource = if (settings.source == PerPrayerSettings.SOURCE_CUSTOM) {
            PerPrayerSettings.SOURCE_CUSTOM
        } else {
            PerPrayerSettings.SOURCE_BUNDLED
        }
        val sanitized = settings.copy(
            source = normalizedSource,
            preReminderMinutes = settings.preReminderMinutes.coerceIn(5, 60),
            duaAfterDelayMinutes = settings.duaAfterDelayMinutes.coerceIn(0, 15),
            iqamahMinutes = settings.iqamahMinutes.coerceIn(1, 30)
        )
        dataStore.edit { prefs ->
            prefs[key] = json.encodeToString(sanitized)
            prefs[PreferenceKeys.PRAYER_SETTINGS_MIGRATED] = true
        }
    }

    suspend fun ensurePerPrayerMigrated() {
        val alreadyMigrated = dataStore.data.map {
            it[PreferenceKeys.PRAYER_SETTINGS_MIGRATED] ?: false
        }.first()
        if (alreadyMigrated) return

        dataStore.edit { prefs ->
            if (prefs[PreferenceKeys.PRAYER_SETTINGS_MIGRATED] == true) return@edit
            PerPrayerSettings.CONFIGURABLE_PRAYERS.forEach { prayer ->
                val key = preferenceKeyFor(prayer) ?: return@forEach
                if (prefs[key] == null) {
                    val migrated = computeMigratedDefaults(prefs, prayer)
                    prefs[key] = json.encodeToString(migrated)
                }
            }
            prefs[PreferenceKeys.PRAYER_SETTINGS_MIGRATED] = true
        }
    }

    private fun resolvePerPrayerSettings(prefs: Preferences, prayer: PrayerName): PerPrayerSettings {
        val key = preferenceKeyFor(prayer) ?: return PerPrayerSettings()
        val raw = prefs[key]
        if (raw != null) {
            return runCatching { json.decodeFromString<PerPrayerSettings>(raw) }
                .getOrElse { computeMigratedDefaults(prefs, prayer) }
        }
        return computeMigratedDefaults(prefs, prayer)
    }

    private fun computeMigratedDefaults(prefs: Preferences, prayer: PrayerName): PerPrayerSettings {
        val legacyAdhan = prefs[PreferenceKeys.ADHAN_AUDIO_ENABLED] ?: false
        val legacyPrepMaster = prefs[PreferenceKeys.PREP_REMINDERS_ENABLED] ?: false
        val legacyPreAdhan = prefs[PreferenceKeys.PRE_ADHAN_ENABLED] ?: false
        val legacyPrepPerPrayer = when (prayer) {
            PrayerName.FAJR -> prefs[PreferenceKeys.PREP_FAJR_ENABLED] ?: true
            PrayerName.DHUHR -> prefs[PreferenceKeys.PREP_DHUHR_ENABLED] ?: true
            PrayerName.ASR -> prefs[PreferenceKeys.PREP_ASR_ENABLED] ?: true
            PrayerName.MAGHRIB -> prefs[PreferenceKeys.PREP_MAGHRIB_ENABLED] ?: true
            PrayerName.ISHA -> prefs[PreferenceKeys.PREP_ISHA_ENABLED] ?: true
            PrayerName.SUNRISE -> false
        }
        val preEnabled = when {
            legacyPrepMaster -> legacyPrepPerPrayer
            legacyPreAdhan -> true
            else -> false
        }
        val preMinutes = when {
            legacyPrepMaster -> (prefs[PreferenceKeys.PREP_LEAD_MINUTES] ?: DEFAULT_PREP_LEAD_MINUTES).coerceIn(5, 60)
            legacyPreAdhan -> (prefs[PreferenceKeys.PRE_ADHAN_MINUTES] ?: 10).coerceIn(5, 60)
            else -> PerPrayerSettings.DEFAULT_PRE_REMINDER_MINUTES
        }
        return PerPrayerSettings(
            adhanEnabled = legacyAdhan,
            muezzinId = PerPrayerSettings.DEFAULT_MUEZZIN_ID,
            preReminderEnabled = preEnabled,
            preReminderMinutes = preMinutes,
            notificationEnabled = true
        )
    }

    private fun preferenceKeyFor(prayer: PrayerName) = when (prayer) {
        PrayerName.FAJR -> PreferenceKeys.PRAYER_SETTINGS_FAJR
        PrayerName.DHUHR -> PreferenceKeys.PRAYER_SETTINGS_DHUHR
        PrayerName.ASR -> PreferenceKeys.PRAYER_SETTINGS_ASR
        PrayerName.MAGHRIB -> PreferenceKeys.PRAYER_SETTINGS_MAGHRIB
        PrayerName.ISHA -> PreferenceKeys.PRAYER_SETTINGS_ISHA
        PrayerName.SUNRISE -> null
    }

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        const val DEFAULT_SALAWAT_INTERVAL_MINUTES = 15
        val SALAWAT_INTERVAL_OPTIONS = listOf(3, 5, 10, 15, 30, 60)
        const val SALAWAT_MODE_BEFORE_FAJR_30 = "BEFORE_FAJR_30"
        const val SALAWAT_MODE_FIXED = "FIXED"
        const val DEFAULT_SALAWAT_START_MODE = SALAWAT_MODE_BEFORE_FAJR_30
        const val DEFAULT_SALAWAT_START_HOUR = 8
        const val DEFAULT_SALAWAT_END_HOUR = 22
        const val DEFAULT_PREP_LEAD_MINUTES = 15
        const val DEFAULT_PREP_QIYAM_LEAD_MINUTES = 30
        const val DEFAULT_RAMADAN_IMSAK_MINUTES = 10
        val RAMADAN_IMSAK_OPTIONS = listOf(5, 10, 15, 20, 30)
        const val DEFAULT_RAMADAN_QIYAM_MINUTES = 30
        val RAMADAN_QIYAM_OPTIONS = listOf(15, 30, 45, 60)
        const val DEFAULT_QURAN_FONT_SIZE = 22f
        const val MIN_QURAN_FONT_SIZE = 16f
        const val MAX_QURAN_FONT_SIZE = 40f

        const val DEFAULT_FRIDAY_KAHF_HOUR = 8
        const val DEFAULT_FRIDAY_KAHF_MINUTE = 0
        const val DEFAULT_FRIDAY_FIRST_ADHAN_MINUTES = 30
        val FRIDAY_FIRST_ADHAN_OPTIONS = listOf(15, 20, 30, 45, 60)
        const val DEFAULT_FRIDAY_SECOND_ADHAN_MINUTES = 10
        val FRIDAY_SECOND_ADHAN_OPTIONS = listOf(5, 10, 15, 20)
        const val DEFAULT_FRIDAY_KHUTBAH_DURATION_MINUTES = 35
        val FRIDAY_KHUTBAH_DURATION_OPTIONS = listOf(30, 35, 40, 45)
        const val DEFAULT_FRIDAY_KHUTBAH_OFFSET_MINUTES = 0
        val FRIDAY_KHUTBAH_OFFSET_OPTIONS = listOf(0, 5, 10)

        const val DEFAULT_RAMADAN_QIYAM_DND_DURATION_MINUTES = 60
        val RAMADAN_QIYAM_DND_DURATION_OPTIONS = listOf(30, 60, 90, 120)
        const val DEFAULT_FAST_REMINDER_HOUR = 20
        const val DEFAULT_FAST_REMINDER_MINUTE = 0
        val RUQYAH_SLEEP_TIMER_OPTIONS = listOf(15, 30, 60)
        val RUQYAH_SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f)

        // Phase 62: Periodic Adhkar constants
        const val DEFAULT_PERIODIC_DHIKR_INTERVAL_MINUTES = 60
        val PERIODIC_DHIKR_INTERVAL_OPTIONS = listOf(15, 30, 45, 60, 90, 120)
        const val DEFAULT_PERIODIC_DHIKR_START_HOUR = 7
        const val DEFAULT_PERIODIC_DHIKR_END_HOUR = 22
        val DEFAULT_PERIODIC_DHIKR_CATEGORIES = setOf("morning", "evening", "general_tasbih", "salawat")
        val ALL_PERIODIC_DHIKR_CATEGORIES = listOf(
            "morning",
            "evening",
            "general_tasbih",
            "salawat",
            "after_prayer",
            "sleep",
            "wakeup",
            "travel",
            "illness",
            "custom"
        )

        // Phase 62: Suhoor / Iftar alert defaults
        const val DEFAULT_SUHOOR_ALERT_MINUTES = 30
        const val DEFAULT_IFTAR_ALERT_MINUTES = 10
        const val DEFAULT_QADA_REMINDER_DAY_OF_WEEK = 1
    }

    // Phase 26A: Daily Pre-Prayer Istighfar Counter
    val istighfarDailyCount: Flow<Int> = dataStore.data.map { prefs ->
        val todayIso = LocalDate.now().toString()
        val storedDate = prefs[PreferenceKeys.ISTIGHFAR_DAILY_DATE].orEmpty()
        if (storedDate == todayIso) {
            (prefs[PreferenceKeys.ISTIGHFAR_DAILY_COUNT] ?: 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    suspend fun getIstighfarDailyCount(): Int = istighfarDailyCount.first()

    suspend fun incrementIstighfarDailyCount(): Int {
        val todayIso = LocalDate.now().toString()
        var next = 0
        dataStore.edit { prefs ->
            val storedDate = prefs[PreferenceKeys.ISTIGHFAR_DAILY_DATE].orEmpty()
            val base = if (storedDate == todayIso) {
                (prefs[PreferenceKeys.ISTIGHFAR_DAILY_COUNT] ?: 0).coerceAtLeast(0)
            } else {
                0
            }
            next = base + 1
            prefs[PreferenceKeys.ISTIGHFAR_DAILY_DATE] = todayIso
            prefs[PreferenceKeys.ISTIGHFAR_DAILY_COUNT] = next
        }
        return next
    }

    // Phase 26A: Diagnostics timestamps
    val lastPrepTriggerMs: Flow<Long> =
        dataStore.data.map { it[PreferenceKeys.DIAG_LAST_PREP_TRIGGER_MS] ?: 0L }
    val lastPrepPrayer: Flow<String> =
        dataStore.data.map { it[PreferenceKeys.DIAG_LAST_PREP_PRAYER].orEmpty() }
    val lastSalawatTriggerMs: Flow<Long> =
        dataStore.data.map { it[PreferenceKeys.DIAG_LAST_SALAWAT_TRIGGER_MS] ?: 0L }
    val lastAlarmError: Flow<String> =
        dataStore.data.map { it[PreferenceKeys.DIAG_LAST_ALARM_ERROR].orEmpty() }

    suspend fun getLastPrepTriggerInfo(): Pair<String, Long> =
        dataStore.data.map {
            it[PreferenceKeys.DIAG_LAST_PREP_PRAYER].orEmpty() to
                (it[PreferenceKeys.DIAG_LAST_PREP_TRIGGER_MS] ?: 0L)
        }.first()

    suspend fun recordPrepTrigger(prayer: String, timestampMs: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.DIAG_LAST_PREP_PRAYER] = prayer
            prefs[PreferenceKeys.DIAG_LAST_PREP_TRIGGER_MS] = timestampMs
        }
    }

    suspend fun recordSalawatTrigger(timestampMs: Long = System.currentTimeMillis()) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.DIAG_LAST_SALAWAT_TRIGGER_MS] = timestampMs
        }
    }

    suspend fun recordAlarmError(message: String) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.DIAG_LAST_ALARM_ERROR] = message.take(240)
        }
    }

    // Phase 38: Persisted non-repeating rotation per prayer per category
    suspend fun nextPrePrayerSelection(
        prayerKey: String,
        entry: com.logicart.sakinah.core.notifications.PrePrayerEntry,
        randomSeed: Int = (System.currentTimeMillis() and 0xFFFF).toInt()
    ): com.logicart.sakinah.core.notifications.PrePrayerSelection {
        val loader = com.logicart.sakinah.core.notifications.PrePrayerContentLoader
        val verseCount = entry.effectiveVerses().size
        val hadithCount = entry.effectiveHadiths().size
        val duaCount = entry.effectiveDuas().size
        val dhikrCount = entry.effectiveAdhkar().size
        val nudgeCount = entry.effectiveNudges().size

        var result = com.logicart.sakinah.core.notifications.PrePrayerSelection()
        dataStore.edit { prefs ->
            val raw = prefs[PreferenceKeys.PRE_PRAYER_LAST_INDICES_JSON].orEmpty()
            val map = runCatching {
                json.decodeFromString<Map<String, Int>>(raw).toMutableMap()
            }.getOrElse { mutableMapOf() }

            val vKey = "$prayerKey:verse"
            val hKey = "$prayerKey:hadith"
            val dKey = "$prayerKey:dua"
            val zKey = "$prayerKey:dhikr"
            val nKey = "$prayerKey:nudge"

            val nextV = loader.nextRotatedIndex(map[vKey] ?: -1, verseCount, stepOffset = 1 + (randomSeed and 3))
            val nextH = loader.nextRotatedIndex(map[hKey] ?: -1, hadithCount, stepOffset = 1 + ((randomSeed shr 2) and 3))
            val nextD = loader.nextRotatedIndex(map[dKey] ?: -1, duaCount, stepOffset = 1 + ((randomSeed shr 4) and 2))
            val nextZ = loader.nextRotatedIndex(map[zKey] ?: -1, dhikrCount, stepOffset = 1)
            val nextN = loader.nextRotatedIndex(map[nKey] ?: -1, nudgeCount, stepOffset = 1)

            map[vKey] = nextV
            map[hKey] = nextH
            map[dKey] = nextD
            map[zKey] = nextZ
            map[nKey] = nextN

            prefs[PreferenceKeys.PRE_PRAYER_LAST_INDICES_JSON] = json.encodeToString(
                kotlinx.serialization.builtins.MapSerializer(
                    kotlinx.serialization.serializer<String>(),
                    kotlinx.serialization.serializer<Int>()
                ),
                map
            )
            result = com.logicart.sakinah.core.notifications.PrePrayerSelection(
                verseIndex = nextV,
                hadithIndex = nextH,
                duaIndex = nextD,
                dhikrIndex = nextZ,
                nudgeIndex = nextN
            )
        }
        return result
    }

    // Phase 46: Knowledge System Journey Progress
    fun allJourneyProgressFlow(): Flow<Map<String, Set<Int>>> =
        dataStore.data.map { prefs -> decodeJourneyProgress(prefs[PreferenceKeys.JOURNEY_PROGRESS_PREFIX]) }

    fun journeyCompletedDaysFlow(journeyId: String): Flow<Set<Int>> =
        allJourneyProgressFlow().map { it[journeyId].orEmpty() }

    suspend fun getJourneyCompletedDays(journeyId: String): Set<Int> {
        val raw = dataStore.data.map { it[PreferenceKeys.JOURNEY_PROGRESS_PREFIX] }.first()
        return decodeJourneyProgress(raw)[journeyId].orEmpty()
    }

    suspend fun markJourneyDayComplete(journeyId: String, day: Int) {
        if (journeyId.isBlank() || day < 1) return
        dataStore.edit { prefs ->
            val current = decodeJourneyProgress(prefs[PreferenceKeys.JOURNEY_PROGRESS_PREFIX])
                .mapValues { it.value.toMutableSet() }
                .toMutableMap()
            val daySet = current.getOrPut(journeyId) { mutableSetOf() }
            daySet.add(day)
            prefs[PreferenceKeys.JOURNEY_PROGRESS_PREFIX] = encodeJourneyProgress(current)
        }
    }

    suspend fun resetJourneyProgress(journeyId: String) {
        if (journeyId.isBlank()) return
        dataStore.edit { prefs ->
            val current = decodeJourneyProgress(prefs[PreferenceKeys.JOURNEY_PROGRESS_PREFIX])
                .mapValues { it.value.toMutableSet() }
                .toMutableMap()
            current.remove(journeyId)
            prefs[PreferenceKeys.JOURNEY_PROGRESS_PREFIX] = encodeJourneyProgress(current)
        }
    }

    private fun decodeJourneyProgress(raw: String?): Map<String, Set<Int>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, List<Int>>>(raw)
                .mapValues { (_, days) -> days.filter { it >= 1 }.toSet() }
        }.getOrElse { emptyMap() }
    }

    private fun encodeJourneyProgress(map: Map<String, Set<Int>>): String {
        val serializable = map.mapValues { (_, days) -> days.sorted() }
        return json.encodeToString(
            kotlinx.serialization.builtins.MapSerializer(
                kotlinx.serialization.serializer<String>(),
                kotlinx.serialization.builtins.ListSerializer(kotlinx.serialization.serializer<Int>())
            ),
            serializable
        )
    }

    // Phase 60: Content Packs preferences
    val packAutoDownloadEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PACK_AUTO_DOWNLOAD_ENABLED] ?: true }
    val packWifiOnly: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PACK_WIFI_ONLY] ?: true }
    val packWelcomeShown: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.PACK_WELCOME_SHOWN] ?: false }

    suspend fun isPackAutoDownloadEnabled(): Boolean = packAutoDownloadEnabled.first()
    suspend fun isPackWifiOnly(): Boolean = packWifiOnly.first()
    suspend fun isPackWelcomeShown(): Boolean = packWelcomeShown.first()

    suspend fun setPackAutoDownloadEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PACK_AUTO_DOWNLOAD_ENABLED] = enabled }
    }

    suspend fun setPackWifiOnly(wifiOnly: Boolean) {
        dataStore.edit { it[PreferenceKeys.PACK_WIFI_ONLY] = wifiOnly }
    }

    suspend fun setPackWelcomeShown(shown: Boolean) {
        dataStore.edit { it[PreferenceKeys.PACK_WELCOME_SHOWN] = shown }
    }

    // Phase 62: Periodic Adhkar Notifications
    val periodicDhikrSettings: Flow<PeriodicDhikrSettings> = dataStore.data.map { prefs ->
        val rawCats = prefs[PreferenceKeys.PERIODIC_DHIKR_CATEGORIES]
        val categories = if (rawCats.isNullOrBlank()) {
            DEFAULT_PERIODIC_DHIKR_CATEGORIES
        } else {
            rawCats.split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()
                .ifEmpty { DEFAULT_PERIODIC_DHIKR_CATEGORIES }
        }
        val startHour = (prefs[PreferenceKeys.PERIODIC_DHIKR_START_HOUR] ?: DEFAULT_PERIODIC_DHIKR_START_HOUR).coerceIn(0, 22)
        val endHour = (prefs[PreferenceKeys.PERIODIC_DHIKR_END_HOUR] ?: DEFAULT_PERIODIC_DHIKR_END_HOUR).coerceIn(startHour + 1, 23)
        val style = prefs[PreferenceKeys.PERIODIC_DHIKR_STYLE]?.let {
            runCatching { PeriodicDhikrStyle.valueOf(it) }.getOrDefault(PeriodicDhikrStyle.CARD)
        } ?: PeriodicDhikrStyle.CARD

        PeriodicDhikrSettings(
            enabled = prefs[PreferenceKeys.PERIODIC_DHIKR_ENABLED] ?: false,
            intervalMinutes = (prefs[PreferenceKeys.PERIODIC_DHIKR_INTERVAL_MINUTES] ?: DEFAULT_PERIODIC_DHIKR_INTERVAL_MINUTES).coerceIn(15, 120),
            categories = categories,
            startHour = startHour,
            endHour = endHour,
            style = style,
            countEnabled = prefs[PreferenceKeys.PERIODIC_DHIKR_COUNT_ENABLED] ?: true
        )
    }

    suspend fun getPeriodicDhikrSettings(): PeriodicDhikrSettings = periodicDhikrSettings.first()

    suspend fun setPeriodicDhikrEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PERIODIC_DHIKR_ENABLED] = enabled }
    }

    suspend fun setPeriodicDhikrIntervalMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.PERIODIC_DHIKR_INTERVAL_MINUTES] = minutes.coerceIn(15, 120) }
    }

    suspend fun setPeriodicDhikrCategories(categories: Set<String>) {
        val safe = categories.filter { it.isNotBlank() }.ifEmpty { DEFAULT_PERIODIC_DHIKR_CATEGORIES }
        dataStore.edit { it[PreferenceKeys.PERIODIC_DHIKR_CATEGORIES] = safe.joinToString(",") }
    }

    suspend fun setPeriodicDhikrHours(startHour: Int, endHour: Int) {
        val safeStart = startHour.coerceIn(0, 22)
        val safeEnd = endHour.coerceIn(safeStart + 1, 23)
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.PERIODIC_DHIKR_START_HOUR] = safeStart
            prefs[PreferenceKeys.PERIODIC_DHIKR_END_HOUR] = safeEnd
        }
    }

    suspend fun setPeriodicDhikrStyle(style: PeriodicDhikrStyle) {
        dataStore.edit { it[PreferenceKeys.PERIODIC_DHIKR_STYLE] = style.name }
    }

    suspend fun setPeriodicDhikrCountEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.PERIODIC_DHIKR_COUNT_ENABLED] = enabled }
    }

    suspend fun nextPeriodicDhikrIndex(poolSize: Int): Int {
        if (poolSize <= 0) return 0
        var nextIdx = 0
        dataStore.edit { prefs ->
            val last = prefs[PreferenceKeys.PERIODIC_DHIKR_LAST_INDEX] ?: -1
            nextIdx = (last + 1).mod(poolSize)
            prefs[PreferenceKeys.PERIODIC_DHIKR_LAST_INDEX] = nextIdx
        }
        return nextIdx
    }

    suspend fun savePeriodicDhikrActiveItem(item: PeriodicDhikrActiveItem) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_ID] = item.id
            prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_AR] = item.arabic
            prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_REF] = item.reference
            prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_CATEGORY] = item.categoryLabel
            prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_COUNT] = item.currentCount.coerceAtLeast(0)
            prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_TARGET] = item.targetCount.coerceAtLeast(1)
        }
    }

    suspend fun getPeriodicDhikrActiveItem(): PeriodicDhikrActiveItem =
        dataStore.data.map { prefs ->
            PeriodicDhikrActiveItem(
                id = prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_ID].orEmpty(),
                arabic = prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_AR].orEmpty(),
                reference = prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_REF].orEmpty(),
                categoryLabel = prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_CATEGORY].orEmpty(),
                currentCount = (prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_COUNT] ?: 0).coerceAtLeast(0),
                targetCount = (prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_TARGET] ?: 1).coerceAtLeast(1)
            )
        }.first()

    suspend fun incrementPeriodicDhikrActiveCount(): PeriodicDhikrActiveItem {
        var updated = PeriodicDhikrActiveItem()
        dataStore.edit { prefs ->
            val target = (prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_TARGET] ?: 1).coerceAtLeast(1)
            val current = (prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_COUNT] ?: 0).coerceAtLeast(0)
            val next = (current + 1).coerceAtMost(target)
            prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_COUNT] = next
            updated = PeriodicDhikrActiveItem(
                id = prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_ID].orEmpty(),
                arabic = prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_AR].orEmpty(),
                reference = prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_ITEM_REF].orEmpty(),
                categoryLabel = prefs[PreferenceKeys.PERIODIC_DHIKR_ACTIVE_CATEGORY].orEmpty(),
                currentCount = next,
                targetCount = target
            )
        }
        return updated
    }

    // Phase 62: Qada Fasting Tracker preferences
    val qadaReminderEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.QADA_REMINDER_ENABLED] ?: false }
    val qadaReminderDayOfWeek: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.QADA_REMINDER_DAY_OF_WEEK] ?: DEFAULT_QADA_REMINDER_DAY_OF_WEEK).coerceIn(1, 7) }
    val qadaOwedByYear: Flow<Map<Int, Int>> = dataStore.data.map { prefs ->
        decodeQadaMap(prefs[PreferenceKeys.QADA_OWED_BY_YEAR_JSON])
    }

    suspend fun isQadaReminderEnabled(): Boolean = qadaReminderEnabled.first()
    suspend fun getQadaReminderDayOfWeek(): Int = qadaReminderDayOfWeek.first()
    suspend fun getQadaOwedByYear(): Map<Int, Int> = qadaOwedByYear.first()

    suspend fun setQadaReminderEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.QADA_REMINDER_ENABLED] = enabled }
    }

    suspend fun setQadaReminderDayOfWeek(dayOfWeek: Int) {
        dataStore.edit { it[PreferenceKeys.QADA_REMINDER_DAY_OF_WEEK] = dayOfWeek.coerceIn(1, 7) }
    }

    suspend fun setQadaOwedForYear(hijriYear: Int, days: Int) {
        dataStore.edit { prefs ->
            val current = decodeQadaMap(prefs[PreferenceKeys.QADA_OWED_BY_YEAR_JSON]).toMutableMap()
            current[hijriYear] = days.coerceIn(0, 60)
            prefs[PreferenceKeys.QADA_OWED_BY_YEAR_JSON] = encodeQadaMap(current)
        }
    }

    private fun decodeQadaMap(raw: String?): Map<Int, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<Int, Int>>(raw)
                .mapValues { (_, v) -> v.coerceIn(0, 60) }
        }.getOrElse { emptyMap() }
    }

    private fun encodeQadaMap(map: Map<Int, Int>): String = json.encodeToString(
        kotlinx.serialization.builtins.MapSerializer(
            kotlinx.serialization.serializer<Int>(),
            kotlinx.serialization.serializer<Int>()
        ),
        map
    )

    // Phase 62: Ramadan Suhoor & Iftar Alert settings
    val suhoorAlertEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.SUHOOR_ALERT_ENABLED] ?: true }
    val suhoorAlertMinutes: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.SUHOOR_ALERT_MINUTES] ?: DEFAULT_SUHOOR_ALERT_MINUTES).coerceIn(10, 60) }
    val iftarAlertEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.IFTAR_ALERT_ENABLED] ?: true }
    val iftarAlertMinutes: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.IFTAR_ALERT_MINUTES] ?: DEFAULT_IFTAR_ALERT_MINUTES).coerceIn(5, 30) }

    suspend fun isSuhoorAlertEnabled(): Boolean = suhoorAlertEnabled.first()
    suspend fun getSuhoorAlertMinutes(): Int = suhoorAlertMinutes.first()
    suspend fun isIftarAlertEnabled(): Boolean = iftarAlertEnabled.first()
    suspend fun getIftarAlertMinutes(): Int = iftarAlertMinutes.first()

    suspend fun setSuhoorAlertEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SUHOOR_ALERT_ENABLED] = enabled }
    }

    suspend fun setSuhoorAlertMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.SUHOOR_ALERT_MINUTES] = minutes.coerceIn(10, 60) }
    }

    suspend fun setIftarAlertEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.IFTAR_ALERT_ENABLED] = enabled }
    }

    suspend fun setIftarAlertMinutes(minutes: Int) {
        dataStore.edit { it[PreferenceKeys.IFTAR_ALERT_MINUTES] = minutes.coerceIn(5, 30) }
    }
}
