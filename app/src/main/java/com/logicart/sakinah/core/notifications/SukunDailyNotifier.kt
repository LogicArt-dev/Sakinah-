package com.logicart.sakinah.core.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.knowledge.SukunLoader
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SukunDailyNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun sendNotification(dayOfYear: Int = LocalDate.now().dayOfYear) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                Timber.d("POST_NOTIFICATIONS denied; skipping Daily Sukun notification")
                return
            }
        }

        val entry = SukunLoader.dailyEntry(context, dayOfYear) ?: return
        val title = context.getString(R.string.sukun_daily_notif_title)
        val bodyText = if (entry.excerptAr.isNotBlank()) {
            "${entry.titleAr} — ${entry.excerptAr}"
        } else {
            entry.titleAr
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NAVIGATE_ROUTE, "sukun_detail/${Uri.encode(entry.id)}")
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val accentColor = PrayerColors.argbForQiyam()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(
            context = context,
            cacheKey = "daily_sukun",
            accentArgb = accentColor
        )
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_DAILY_SUKUN)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(entry.titleAr)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, notification)
        } catch (err: SecurityException) {
            Timber.w(err, "SecurityException posting Daily Sukun notification")
        }
    }

    companion object {
        const val NOTIFICATION_ID = 5600
        const val EXTRA_NAVIGATE_ROUTE = "sakinah_navigate_route"
    }
}
