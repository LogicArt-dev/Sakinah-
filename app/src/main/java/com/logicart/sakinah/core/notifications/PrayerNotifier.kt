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
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrayerNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager: NotificationManagerCompat
        get() = NotificationManagerCompat.from(context)

    fun notifyPrayer(prayer: PrayerName) {
        if (prayer == PrayerName.SUNRISE) return
        if (!hasNotificationPermission()) {
            Timber.d("POST_NOTIFICATIONS not granted; skipping prayer notification for %s", prayer)
            return
        }

        val prayerLabel = context.getString(prayer.displayNameRes())
        val title = context.getString(R.string.notification_prayer_title, prayerLabel)
        val body = context.getString(R.string.notification_prayer_body)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRAYER)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setContentTitle(title)
            .setContentText(body)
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

        val prayerLabel = context.getString(prayer.displayNameRes())
        val title = context.getString(
            R.string.notification_pre_adhan_title,
            prayerLabel,
            minutesBefore
        )
        val body = context.getString(R.string.notification_pre_adhan_body)

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRE_ADHAN)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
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

    companion object {
        private const val NOTIFICATION_ID_PRAYER_BASE = 2000
        private const val NOTIFICATION_ID_PRE_ADHAN_BASE = 2100
    }
}
