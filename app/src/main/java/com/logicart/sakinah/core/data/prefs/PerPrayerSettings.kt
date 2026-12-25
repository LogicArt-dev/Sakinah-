package com.logicart.sakinah.core.data.prefs

import com.logicart.sakinah.core.prayer.PrayerName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PerPrayerSettings(
    @SerialName("adhan_enabled")
    val adhanEnabled: Boolean = false,
    @SerialName("muezzin_id")
    val muezzinId: String = DEFAULT_MUEZZIN_ID,
    @SerialName("pre_reminder_enabled")
    val preReminderEnabled: Boolean = false,
    @SerialName("pre_reminder_minutes")
    val preReminderMinutes: Int = DEFAULT_PRE_REMINDER_MINUTES,
    @SerialName("notification_enabled")
    val notificationEnabled: Boolean = true,
    @SerialName("dua_after_enabled")
    val duaAfterEnabled: Boolean = false,
    @SerialName("dua_after_delay_minutes")
    val duaAfterDelayMinutes: Int = DEFAULT_DUA_AFTER_DELAY_MINUTES
) {
    companion object {
        const val DEFAULT_MUEZZIN_ID = "tobar"
        const val DEFAULT_PRE_REMINDER_MINUTES = 15
        const val DEFAULT_DUA_AFTER_DELAY_MINUTES = 5

        val CONFIGURABLE_PRAYERS: List<PrayerName> = listOf(
            PrayerName.FAJR,
            PrayerName.DHUHR,
            PrayerName.ASR,
            PrayerName.MAGHRIB,
            PrayerName.ISHA
        )

        val PRE_REMINDER_MINUTE_OPTIONS: List<Int> = listOf(5, 10, 15, 20, 30, 45, 60)
        val DUA_AFTER_DELAY_OPTIONS: List<Int> = listOf(0, 2, 5, 10, 15)
    }
}
