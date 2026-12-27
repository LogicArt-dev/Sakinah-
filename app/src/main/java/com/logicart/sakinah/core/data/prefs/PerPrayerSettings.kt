package com.logicart.sakinah.core.data.prefs

import com.logicart.sakinah.core.prayer.PrayerName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PerPrayerSettings(
    @SerialName("adhan_enabled")
    val adhanEnabled: Boolean = false,
    @SerialName("dua_after_adhan_enabled")
    val duaAfterAdhanEnabled: Boolean = false,
    @SerialName("muezzin_id")
    val muezzinId: String = DEFAULT_MUEZZIN_ID,
    @SerialName("adhan_source")
    val source: String = SOURCE_BUNDLED,
    @SerialName("custom_file_path")
    val customFilePath: String? = null,
    @SerialName("custom_display_name")
    val customDisplayName: String? = null,
    @SerialName("pre_reminder_enabled")
    val preReminderEnabled: Boolean = false,
    @SerialName("pre_reminder_minutes")
    val preReminderMinutes: Int = DEFAULT_PRE_REMINDER_MINUTES,
    @SerialName("notification_enabled")
    val notificationEnabled: Boolean = true,
    @SerialName("dua_after_enabled")
    val duaAfterEnabled: Boolean = false,
    @SerialName("dua_after_delay_minutes")
    val duaAfterDelayMinutes: Int = DEFAULT_DUA_AFTER_DELAY_MINUTES,
    @SerialName("iqamah_enabled")
    val iqamahEnabled: Boolean = false,
    @SerialName("iqamah_minutes")
    val iqamahMinutes: Int = DEFAULT_IQAMAH_MINUTES,
    @SerialName("focus_mode_enabled")
    val focusModeEnabled: Boolean = false,
    @SerialName("focus_mode_duration_minutes")
    val focusModeDurationMinutes: Int = DEFAULT_FOCUS_MODE_DURATION_MINUTES
) {
    companion object {
        const val SOURCE_BUNDLED = "BUNDLED"
        const val SOURCE_CUSTOM = "CUSTOM"
        const val DEFAULT_MUEZZIN_ID = "tobar"
        const val DEFAULT_PRE_REMINDER_MINUTES = 15
        const val DEFAULT_DUA_AFTER_DELAY_MINUTES = 5
        const val DEFAULT_IQAMAH_MINUTES = 5
        const val DEFAULT_FOCUS_MODE_DURATION_MINUTES = 15

        val CONFIGURABLE_PRAYERS: List<PrayerName> = listOf(
            PrayerName.FAJR,
            PrayerName.DHUHR,
            PrayerName.ASR,
            PrayerName.MAGHRIB,
            PrayerName.ISHA
        )

        val PRE_REMINDER_MINUTE_OPTIONS: List<Int> = listOf(5, 10, 15, 20, 30, 45, 60)
        val DUA_AFTER_DELAY_OPTIONS: List<Int> = listOf(0, 2, 5, 10, 15)
        val IQAMAH_MINUTE_OPTIONS: List<Int> = listOf(1, 2, 3, 5, 7, 10, 15, 20, 30)
        val FOCUS_MODE_DURATION_OPTIONS: List<Int> = listOf(5, 10, 15, 20, 30, 45, 60)
    }
}
