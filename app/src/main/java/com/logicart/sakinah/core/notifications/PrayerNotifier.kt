package com.logicart.sakinah.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager: NotificationManagerCompat
        get() = NotificationManagerCompat.from(context)

    fun notifyPrayer(
        prayer: PrayerName,
        muezzinId: String = PerPrayerSettings.DEFAULT_MUEZZIN_ID
    ) {
        if (prayer == PrayerName.SUNRISE) return
        if (!hasNotificationPermission()) {
            Timber.d("POST_NOTIFICATIONS not granted; skipping prayer notification for %s", prayer)
            return
        }

        val isFriday = LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY
        val title = if (prayer == PrayerName.DHUHR && isFriday) {
            context.getString(R.string.notif_prayer_jumuah_title)
        } else {
            context.getString(prayer.richTitleRes())
        }
        val muezzinName = context.getString(MuezzinRegistry.byId(muezzinId).nameRes)
        val body = context.getString(R.string.notif_prayer_body_enhanced, muezzinName)
        val accentColor = PrayerColors.argbFor(prayer)
        val largeIcon = PrayerColors.renderPrayerLargeIcon(context, prayer)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRAYER)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setSilent(true)
            .setVibrate(longArrayOf(0L, 200L, 100L, 200L))
            .setContentIntent(createLaunchPendingIntent())
            .build()

        postSafely(NOTIFICATION_ID_PRAYER_BASE + prayer.ordinal, notification)
    }

    fun notifyPreAdhan(prayer: PrayerName, minutesBefore: Int) {
        if (prayer == PrayerName.SUNRISE) return
        if (!hasNotificationPermission()) {
            Timber.d("POST_NOTIFICATIONS not granted; skipping pre-adhan notification for %s", prayer)
            return
        }

        val isFriday = LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY
        val title = if (prayer == PrayerName.DHUHR && isFriday) {
            context.getString(R.string.notif_prep_jumuah_title, minutesBefore)
        } else {
            val prayerLabel = context.getString(prayer.displayNameRes())
            context.getString(R.string.notification_pre_adhan_title, prayerLabel, minutesBefore)
        }
        val body = context.getString(R.string.notif_prep_enhanced)
        val accentColor = PrayerColors.argbFor(prayer)
        val largeIcon = PrayerColors.renderPrayerLargeIcon(context, prayer)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRE_ADHAN)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setSilent(true)
            .setVibrate(longArrayOf(0L, 120L))
            .setContentIntent(createLaunchPendingIntent())
            .build()

        postSafely(NOTIFICATION_ID_PRE_ADHAN_BASE + prayer.ordinal, notification)
    }

    private fun postSafely(id: Int, notification: android.app.Notification) {
        try {
            manager.notify(id, notification)
        } catch (err: SecurityException) {
            Timber.w(err, "Failed to post notification id=%d due to missing permission", id)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun createLaunchPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun PrayerName.displayNameRes(): Int = when (this) {
        PrayerName.FAJR -> R.string.prayer_fajr
        PrayerName.SUNRISE -> R.string.prayer_sunrise
        PrayerName.DHUHR -> R.string.prayer_dhuhr
        PrayerName.ASR -> R.string.prayer_asr
        PrayerName.MAGHRIB -> R.string.prayer_maghrib
        PrayerName.ISHA -> R.string.prayer_isha
    }

    private fun PrayerName.richTitleRes(): Int = when (this) {
        PrayerName.FAJR -> R.string.notif_prayer_fajr_title
        PrayerName.SUNRISE -> R.string.prayer_sunrise
        PrayerName.DHUHR -> R.string.notif_prayer_dhuhr_title
        PrayerName.ASR -> R.string.notif_prayer_asr_title
        PrayerName.MAGHRIB -> R.string.notif_prayer_maghrib_title
        PrayerName.ISHA -> R.string.notif_prayer_isha_title
    }

    companion object {
        private const val NOTIFICATION_ID_PRAYER_BASE = 2000
        private const val NOTIFICATION_ID_PRE_ADHAN_BASE = 2100
    }
}
