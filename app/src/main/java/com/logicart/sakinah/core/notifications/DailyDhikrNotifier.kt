package com.logicart.sakinah.core.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.utils.DailyDhikrLoader
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyDhikrNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun sendNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Timber.d("POST_NOTIFICATIONS denied; skipping Daily Dhikr notification")
                return
            }
        }

        val item = try {
            DailyDhikrLoader.todayItem(context, LocalDate.now().dayOfYear)
        } catch (err: Exception) {
            Timber.e(err, "Failed to load daily_dhikr.json")
            return
        }

        val title = context.getString(R.string.daily_dhikr_notif_title)
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val accentColor = PrayerColors.argbForDailyDhikr()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(
            context = context,
            cacheKey = "daily_dhikr",
            accentArgb = accentColor
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_DAILY_DHIKR)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(item.arabic)
            .setStyle(NotificationCompat.BigTextStyle().bigText(item.arabic))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, notification)
        } catch (err: SecurityException) {
            Timber.w(err, "SecurityException posting Daily Dhikr notification")
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 5500
    }
}
