package com.logicart.sakinah.core.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.prayer.AsrMadhab
import com.logicart.sakinah.core.prayer.PrayerMethod
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.quran.QuranFontChoice
import com.logicart.sakinah.core.quran.QuranViewMode
import com.logicart.sakinah.core.quran.WordSpacing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class UserLocation(val latitude: Double, val longitude: Double, val name: String)
data class QuranLastPosition(val surah: Int, val ayah: Int, val updatedAt: Long)

enum class SalawatIntensity(val dailyCount: Int) {
    LOW(3),
    MEDIUM(6),
    HIGH(12)
}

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
    val adhanVolume: Flow<Float> =
        dataStore.data.map { (it[PreferenceKeys.ADHAN_VOLUME] ?: DEFAULT_ADHAN_VOLUME).coerceIn(0f, 1f) }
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

    // Salawat Random Reminders
    val salawatRemindersEnabled: Flow<Boolean> =
        dataStore.data.map { it[PreferenceKeys.SALAWAT_REMINDERS_ENABLED] ?: false }
    val salawatIntensity: Flow<SalawatIntensity> = dataStore.data.map { prefs ->
        prefs[PreferenceKeys.SALAWAT_INTENSITY]?.let {
            runCatching { SalawatIntensity.valueOf(it) }.getOrDefault(SalawatIntensity.MEDIUM)
        } ?: SalawatIntensity.MEDIUM
    }
    val salawatStartHour: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.SALAWAT_START_HOUR] ?: DEFAULT_SALAWAT_START_HOUR).coerceIn(0, 22) }
    val salawatEndHour: Flow<Int> =
        dataStore.data.map { (it[PreferenceKeys.SALAWAT_END_HOUR] ?: DEFAULT_SALAWAT_END_HOUR).coerceIn(1, 23) }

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

    suspend fun setUserLocation(location: UserLocation) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.LAST_LAT] = location.latitude
            prefs[PreferenceKeys.LAST_LNG] = location.longitude
            prefs[PreferenceKeys.LAST_LOCATION_NAME] = location.name
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[PreferenceKeys.ONBOARDING_COMPLETED] = completed }
    }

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

    suspend fun setAdhanVolume(volume: Float) {
        dataStore.edit { it[PreferenceKeys.ADHAN_VOLUME] = volume.coerceIn(0f, 1f) }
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

    suspend fun setDailyDhikrEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.DAILY_DHIKR_ENABLED] = enabled }
    }

    suspend fun setDailyDhikrTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.DAILY_DHIKR_HOUR] = hour.coerceIn(0, 23)
            prefs[PreferenceKeys.DAILY_DHIKR_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    // Salawat Random Reminders setters
    suspend fun setSalawatRemindersEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferenceKeys.SALAWAT_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setSalawatIntensity(intensity: SalawatIntensity) {
        dataStore.edit { it[PreferenceKeys.SALAWAT_INTENSITY] = intensity.name }
    }

    suspend fun setSalawatHours(startHour: Int, endHour: Int) {
        val safeStart = startHour.coerceIn(0, 22)
        val safeEnd = endHour.coerceIn(safeStart + 1, 23)
        dataStore.edit { prefs ->
            prefs[PreferenceKeys.SALAWAT_START_HOUR] = safeStart
            prefs[PreferenceKeys.SALAWAT_END_HOUR] = safeEnd
        }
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
    suspend fun getAdhanVolume(): Float = adhanVolume.first()
    suspend fun getAdhanUseMediaUsage(): Boolean =
        dataStore.data.map { it[PreferenceKeys.ADHAN_USE_MEDIA_USAGE] ?: false }.first()
    suspend fun isFocusModeEnabled(): Boolean = focusModeEnabled.first()
    suspend fun getFocusModeDurationMinutes(): Int = focusModeDurationMinutes.first()
    suspend fun isFocusModeActive(): Boolean =
        dataStore.data.map { it[PreferenceKeys.FOCUS_MODE_ACTIVE] ?: false }.first()
    suspend fun isDailyDhikrEnabled(): Boolean = dailyDhikrEnabled.first()
    suspend fun getDailyDhikrTime(): Pair<Int, Int> =
        dataStore.data.map { prefs ->
            val hour = (prefs[PreferenceKeys.DAILY_DHIKR_HOUR] ?: 8).coerceIn(0, 23)
            val minute = (prefs[PreferenceKeys.DAILY_DHIKR_MINUTE] ?: 0).coerceIn(0, 59)
            hour to minute
        }.first()

    suspend fun isSalawatRemindersEnabled(): Boolean = salawatRemindersEnabled.first()
    suspend fun getSalawatIntensity(): SalawatIntensity = salawatIntensity.first()
    suspend fun getSalawatHours(): Pair<Int, Int> = salawatStartHour.first() to salawatEndHour.first()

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
        val sanitized = settings.copy(
            preReminderMinutes = settings.preReminderMinutes.coerceIn(5, 60)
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
        const val DEFAULT_ADHAN_VOLUME = 0.9f
        const val DEFAULT_SALAWAT_START_HOUR = 8
        const val DEFAULT_SALAWAT_END_HOUR = 22
        const val DEFAULT_PREP_LEAD_MINUTES = 15
        const val DEFAULT_PREP_QIYAM_LEAD_MINUTES = 30
        const val DEFAULT_QURAN_FONT_SIZE = 22f
        const val MIN_QURAN_FONT_SIZE = 16f
        const val MAX_QURAN_FONT_SIZE = 40f
    }
}
