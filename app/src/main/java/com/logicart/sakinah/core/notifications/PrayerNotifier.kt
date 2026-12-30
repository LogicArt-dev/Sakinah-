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
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.utils.IslamicDateHelper
import com.logicart.sakinah.feature.reminder.PrePrayerReminderActivity
import com.logicart.sakinah.feature.video.VideoAlarmActivity
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.absoluteValue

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

        val isFriday = IslamicDateHelper.isFriday()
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

    fun notifyPrayerFullscreenVideo(
        prayer: PrayerName,
        muezzinId: String = PerPrayerSettings.DEFAULT_MUEZZIN_ID
    ) {
        if (prayer == PrayerName.SUNRISE) return
        if (!hasNotificationPermission()) {
            Timber.d("POST_NOTIFICATIONS not granted; skipping fullscreen video notification for %s", prayer)
            return
        }

        val isFriday = IslamicDateHelper.isFriday()
        val title = if (prayer == PrayerName.DHUHR && isFriday) {
            context.getString(R.string.notif_prayer_jumuah_title)
        } else {
            context.getString(prayer.richTitleRes())
        }
        val muezzin = MuezzinRegistry.byId(muezzinId)
        val muezzinName = context.getString(muezzin.nameRes)
        val body = context.getString(R.string.notif_prayer_body_enhanced, muezzinName)
        val accentColor = PrayerColors.argbFor(prayer)
        val largeIcon = PrayerColors.renderPrayerLargeIcon(context, prayer)
        val notificationId = NOTIFICATION_ID_PRAYER_BASE + prayer.ordinal

        val videoIntent = VideoAlarmActivity.createIntent(
            context = context,
            prayer = prayer,
            muezzin = muezzin,
            notificationId = notificationId
        )
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            FULLSCREEN_REQUEST_CODE_BASE + prayer.ordinal,
            videoIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPendingIntent = PendingIntent.getService(
            context,
            STOP_FULLSCREEN_REQUEST_CODE_BASE + prayer.ordinal,
            AdhanPlayerService.stopIntent(context, cancelNotificationId = notificationId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_ADHAN_FULLSCREEN)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setSilent(true)
            .setVibrate(longArrayOf(0L, 200L, 100L, 200L))
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, context.getString(R.string.adhan_fullscreen_watch_video), fullScreenPendingIntent)
            .addAction(0, context.getString(R.string.adhan_stop_action), stopPendingIntent)
            .build()

        postSafely(notificationId, notification)
    }

    fun notifyPreAdhan(prayer: PrayerName, minutesBefore: Int) {
        if (prayer == PrayerName.SUNRISE) return
        if (!hasNotificationPermission()) {
            Timber.d("POST_NOTIFICATIONS not granted; skipping pre-adhan notification for %s", prayer)
            return
        }

        val isFriday = IslamicDateHelper.isFriday()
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

    fun notifyRamadanImsak(minutesBefore: Int) {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForRamadan()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "ramadan_imsak", accentColor)
        val title = context.getString(R.string.notif_ramadan_imsak_title)
        val body = context.getString(R.string.notif_ramadan_imsak_body, minutesBefore)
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
            .setVibrate(longArrayOf(0L, 150L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_RAMADAN_IMSAK, notification)
    }

    fun notifyRamadanIftar() {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForRamadan()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "ramadan_iftar", accentColor)
        val title = context.getString(R.string.notif_ramadan_iftar_title)
        val body = context.getString(R.string.notif_ramadan_iftar_body)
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
            .setVibrate(longArrayOf(0L, 250L, 100L, 250L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_RAMADAN_IFTAR, notification)
    }

    fun notifyRamadanQiyam() {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForQiyam()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "ramadan_qiyam", accentColor)
        val title = context.getString(R.string.notif_ramadan_qiyam_title)
        val body = context.getString(R.string.notif_ramadan_qiyam_body)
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
            .setVibrate(longArrayOf(0L, 150L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_RAMADAN_QIYAM, notification)
    }

    fun notifySalawat() {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForSalawat()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "reminder_salawat", accentColor)
        val title = context.getString(R.string.reminder_salawat_title)
        val body = context.getString(R.string.reminder_salawat_text)
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_AUDIO_REMINDERS)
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
            .setVibrate(longArrayOf(0L, 100L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_SALAWAT, notification)
    }

    fun notifyPrepReminder(prayer: String, isFriday: Boolean) {
        if (!hasNotificationPermission()) return
        val parsedPrayer = runCatching { PrayerName.valueOf(prayer) }.getOrNull()
        val accentColor = when {
            prayer == "QIYAM" -> PrayerColors.argbForQiyam()
            parsedPrayer != null -> PrayerColors.argbFor(parsedPrayer)
            else -> PrayerColors.argbForSalawat()
        }
        val largeIcon = when {
            parsedPrayer != null -> PrayerColors.renderPrayerLargeIcon(context, parsedPrayer)
            else -> PrayerColors.renderBrandedLargeIcon(context, "reminder_qiyam", accentColor)
        }
        val title = when {
            prayer == "DHUHR" && isFriday -> context.getString(R.string.reminder_prep_jumuah_title)
            prayer == "QIYAM" -> context.getString(R.string.settings_prep_qiyam)
            else -> context.getString(R.string.reminder_prep_title)
        }
        val body = when (prayer) {
            "FAJR" -> context.getString(R.string.reminder_prep_fajr)
            "DHUHR" -> context.getString(if (isFriday) R.string.reminder_prep_jumuah else R.string.reminder_prep_dhuhr)
            "ASR" -> context.getString(R.string.reminder_prep_asr)
            "MAGHRIB" -> context.getString(R.string.reminder_prep_maghrib)
            "ISHA" -> context.getString(R.string.reminder_prep_isha)
            "QIYAM" -> context.getString(R.string.reminder_prep_qiyam)
            else -> context.getString(R.string.reminder_prep_generic)
        }
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_AUDIO_REMINDERS)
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
        postSafely(NOTIFICATION_ID_PREP_REMINDER, notification)
    }

    data class PrePrayerFullscreenPayload(
        val notificationId: Int,
        val notification: android.app.Notification,
        val fullScreenIntent: Intent
    )

    fun buildPrePrayerFullscreenPayload(
        prayer: String,
        minutesBefore: Int,
        targetPrayerTimeMs: Long,
        assetPath: String,
        isFriday: Boolean
    ): PrePrayerFullscreenPayload {
        val parsedPrayer = runCatching { PrayerName.valueOf(prayer) }.getOrNull()
        val accentColor = when {
            prayer == "QIYAM" -> PrayerColors.argbForQiyam()
            parsedPrayer != null -> PrayerColors.argbFor(parsedPrayer)
            else -> PrayerColors.argbForSalawat()
        }
        val largeIcon = when {
            parsedPrayer != null -> PrayerColors.renderPrayerLargeIcon(context, parsedPrayer)
            else -> PrayerColors.renderBrandedLargeIcon(context, "reminder_qiyam", accentColor)
        }
        val title = when {
            prayer == "DHUHR" && isFriday -> context.getString(R.string.pre_prayer_title_jumuah)
            prayer == "QIYAM" -> context.getString(R.string.settings_prep_qiyam)
            parsedPrayer != null -> context.getString(
                R.string.pre_prayer_title,
                context.getString(parsedPrayer.displayNameRes())
            )
            else -> context.getString(R.string.reminder_prep_title)
        }
        val body = when (prayer) {
            "FAJR" -> context.getString(R.string.reminder_prep_fajr)
            "DHUHR" -> context.getString(if (isFriday) R.string.reminder_prep_jumuah else R.string.reminder_prep_dhuhr)
            "ASR" -> context.getString(R.string.reminder_prep_asr)
            "MAGHRIB" -> context.getString(R.string.reminder_prep_maghrib)
            "ISHA" -> context.getString(R.string.reminder_prep_isha)
            "QIYAM" -> context.getString(R.string.reminder_prep_qiyam)
            else -> context.getString(R.string.reminder_prep_generic)
        }
        val previousPrayer = PrePrayerContentLoader.previousPrayerName(prayer, isFriday)
        val keyOffset = prePrayerKeyOffset(prayer)
        val notificationId = prePrayerNotificationId(prayer)

        val fullScreenIntent = PrePrayerReminderActivity.createIntent(
            context = context,
            prayerName = prayer,
            previousPrayerName = previousPrayer,
            minutesBefore = minutesBefore,
            targetPrayerTimeMs = targetPrayerTimeMs,
            assetPath = assetPath,
            colorArgb = accentColor,
            isFriday = isFriday,
            notificationId = notificationId
        )
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            PRE_PRAYER_FULLSCREEN_REQUEST_CODE_BASE + keyOffset,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPendingIntent = PendingIntent.getService(
            context,
            PRE_PRAYER_STOP_REQUEST_CODE_BASE + keyOffset,
            ReminderAudioService.stopIntent(
                context = context,
                cancelNotificationId = notificationId,
                notifyPrePrayerStop = true
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openAppPendingIntent = createLaunchPendingIntent()

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRE_PRAYER_FULLSCREEN)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setVibrate(longArrayOf(0L, 180L, 80L, 180L))
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, context.getString(R.string.pre_prayer_open_app), openAppPendingIntent)
            .addAction(0, context.getString(R.string.pre_prayer_stop_audio), stopPendingIntent)
            .build()

        return PrePrayerFullscreenPayload(
            notificationId = notificationId,
            notification = notification,
            fullScreenIntent = fullScreenIntent
        )
    }

    fun notifyPrePrayerFullscreen(
        prayer: String,
        minutesBefore: Int,
        targetPrayerTimeMs: Long,
        assetPath: String,
        isFriday: Boolean
    ): Intent? {
        val payload = buildPrePrayerFullscreenPayload(
            prayer = prayer,
            minutesBefore = minutesBefore,
            targetPrayerTimeMs = targetPrayerTimeMs,
            assetPath = assetPath,
            isFriday = isFriday
        )
        if (!hasNotificationPermission()) {
            Timber.d("POST_NOTIFICATIONS not granted; skipping pre-prayer fullscreen notification for %s", prayer)
            return payload.fullScreenIntent
        }
        postSafely(payload.notificationId, payload.notification)
        return payload.fullScreenIntent
    }

    fun notifyPostPrayerDua(prayer: PrayerName) {
        if (prayer == PrayerName.SUNRISE) return
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbFor(prayer)
        val largeIcon = PrayerColors.renderPrayerLargeIcon(context, prayer)
        val isFriday = IslamicDateHelper.isFriday()
        val prayerLabel = if (prayer == PrayerName.DHUHR && isFriday) {
            context.getString(R.string.prayer_jumuah)
        } else {
            context.getString(prayer.displayNameRes())
        }
        val title = context.getString(R.string.post_prayer_dua_notif_title, prayerLabel)
        val duaText = context.getString(R.string.post_prayer_dua_body)
        val refText = context.getString(R.string.post_prayer_dua_reference)
        val fullText = "$duaText\n$refText"

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRE_ADHAN)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(duaText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setSilent(true)
            .setVibrate(longArrayOf(0L, 140L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_POST_DUA_BASE + prayer.ordinal, notification)
    }

    fun notifyDuha() {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForDuha()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "duha_reminder", accentColor)
        val title = context.getString(R.string.notif_duha_title)
        val body = context.getString(R.string.notif_duha_body)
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
            .setVibrate(longArrayOf(0L, 140L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_DUHA, notification)
    }

    fun notifyIqamah(prayer: PrayerName, hasCustomAudio: Boolean = false) {
        if (prayer == PrayerName.SUNRISE) return
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbFor(prayer)
        val largeIcon = PrayerColors.renderPrayerLargeIcon(context, prayer)
        val isFriday = IslamicDateHelper.isFriday()
        val prayerLabel = if (prayer == PrayerName.DHUHR && isFriday) {
            context.getString(R.string.prayer_jumuah)
        } else {
            context.getString(prayer.displayNameRes())
        }
        val title = context.getString(R.string.notif_iqamah_title, prayerLabel)
        val body = context.getString(R.string.notif_iqamah_body, prayerLabel)
        val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_IQAMAH)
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
            .setVibrate(longArrayOf(0L, 220L, 120L, 220L))
            .setContentIntent(createLaunchPendingIntent())
        if (hasCustomAudio) {
            builder.setSilent(true)
        }
        postSafely(NOTIFICATION_ID_IQAMAH_BASE + prayer.ordinal, builder.build())
    }

    fun notifyFridayKahf() {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbFor(PrayerName.DHUHR)
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "friday_kahf", accentColor)
        val title = context.getString(R.string.notif_friday_kahf_title)
        val body = context.getString(R.string.notif_friday_kahf_body)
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
            .setVibrate(longArrayOf(0L, 160L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_FRIDAY_KAHF, notification)
    }

    fun notifyFridayAdhan(isFirst: Boolean, muezzinId: String) {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbFor(PrayerName.DHUHR)
        val largeIcon = PrayerColors.renderPrayerLargeIcon(context, PrayerName.DHUHR)
        val title = context.getString(
            if (isFirst) R.string.notif_friday_first_adhan_title
            else R.string.notif_friday_second_adhan_title
        )
        val muezzinName = context.getString(MuezzinRegistry.byId(muezzinId).nameRes)
        val body = context.getString(R.string.notif_prayer_body_enhanced, muezzinName)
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
        postSafely(
            if (isFirst) NOTIFICATION_ID_FRIDAY_ADHAN_FIRST else NOTIFICATION_ID_FRIDAY_ADHAN_SECOND,
            notification
        )
    }

    fun notifyRamadanIftarDua() {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForRamadan()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "ramadan_iftar_dua", accentColor)
        val title = context.getString(R.string.notif_ramadan_iftar_dua_title)
        val body = context.getString(R.string.notif_ramadan_iftar_dua_body)
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_AUDIO_REMINDERS)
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
            .setVibrate(longArrayOf(0L, 140L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_RAMADAN_IFTAR_DUA, notification)
    }

    fun notifyEidTakbeer(isAdha: Boolean) {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForRamadan()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "eid_takbeer", accentColor)
        val title = context.getString(
            if (isAdha) R.string.notif_eid_adha_takbeer_title else R.string.notif_eid_fitr_takbeer_title
        )
        val body = context.getString(R.string.notif_eid_takbeer_body)
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_AUDIO_REMINDERS)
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
            .setVibrate(longArrayOf(0L, 180L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(if (isAdha) NOTIFICATION_ID_EID_ADHA_TAKBEER else NOTIFICATION_ID_EID_FITR_TAKBEER, notification)
    }

    fun notifyVoluntaryFast(fastTitle: String, dateLabel: String) {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForDailyDhikr()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "voluntary_fast", accentColor)
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRE_ADHAN)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(fastTitle)
            .setContentText(dateLabel)
            .setStyle(NotificationCompat.BigTextStyle().bigText(dateLabel))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setSilent(true)
            .setVibrate(longArrayOf(0L, 140L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_VOLUNTARY_FAST, notification)
    }

    fun notifyQadaFastingReminder(remainingDays: Int) {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForRamadan()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "qada_fast", accentColor)
        val title = context.getString(R.string.fasting_qada_notif_title)
        val body = context.getString(R.string.fasting_qada_notif_body, remainingDays.coerceAtLeast(0))
        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_PRE_ADHAN)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentColor)
            .setColorized(true)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setSilent(true)
            .setVibrate(longArrayOf(0L, 120L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_QADA_FAST, notification)
    }

    fun notifyRamadanSuhoor(minutesBefore: Int) {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForRamadan()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "ramadan_suhoor", accentColor)
        val title = context.getString(R.string.ramadan_suhoor_notif_title)
        val body = context.getString(R.string.ramadan_suhoor_notif_body, minutesBefore)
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
            .setVibrate(longArrayOf(0L, 150L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_RAMADAN_SUHOOR, notification)
    }

    fun notifyRamadanIftarAlert(minutesBefore: Int) {
        if (!hasNotificationPermission()) return
        val accentColor = PrayerColors.argbForRamadan()
        val largeIcon = PrayerColors.renderBrandedLargeIcon(context, "ramadan_iftar_alert", accentColor)
        val title = context.getString(R.string.ramadan_iftar_alert_notif_title)
        val body = context.getString(R.string.ramadan_iftar_alert_notif_body, minutesBefore)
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
            .setVibrate(longArrayOf(0L, 150L))
            .setContentIntent(createLaunchPendingIntent())
            .build()
        postSafely(NOTIFICATION_ID_RAMADAN_IFTAR_ALERT, notification)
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
        private const val NOTIFICATION_ID_RAMADAN_IMSAK = 2201
        private const val NOTIFICATION_ID_RAMADAN_IFTAR = 2202
        private const val NOTIFICATION_ID_RAMADAN_QIYAM = 2203
        private const val NOTIFICATION_ID_SALAWAT = 2204
        private const val NOTIFICATION_ID_PREP_REMINDER = 2205
        private const val NOTIFICATION_ID_DUHA = 2206
        private const val NOTIFICATION_ID_FRIDAY_KAHF = 2207
        private const val NOTIFICATION_ID_FRIDAY_ADHAN_FIRST = 2208
        private const val NOTIFICATION_ID_FRIDAY_ADHAN_SECOND = 2209
        private const val NOTIFICATION_ID_POST_DUA_BASE = 2300
        private const val NOTIFICATION_ID_IQAMAH_BASE = 2350
        private const val NOTIFICATION_ID_RAMADAN_IFTAR_DUA = 2400
        private const val NOTIFICATION_ID_EID_FITR_TAKBEER = 2401
        private const val NOTIFICATION_ID_EID_ADHA_TAKBEER = 2402
        private const val NOTIFICATION_ID_VOLUNTARY_FAST = 2403
        private const val NOTIFICATION_ID_QADA_FAST = 2404
        private const val NOTIFICATION_ID_RAMADAN_SUHOOR = 2210
        private const val NOTIFICATION_ID_RAMADAN_IFTAR_ALERT = 2211
        private const val FULLSCREEN_REQUEST_CODE_BASE = 3000
        private const val STOP_FULLSCREEN_REQUEST_CODE_BASE = 3100
        private const val NOTIFICATION_ID_PRE_PRAYER_FULLSCREEN_BASE = 3200
        private const val PRE_PRAYER_FULLSCREEN_REQUEST_CODE_BASE = 3300
        private const val PRE_PRAYER_STOP_REQUEST_CODE_BASE = 3400

        fun prePrayerKeyOffset(prayer: String): Int = prayer.hashCode().absoluteValue % 100

        fun prePrayerNotificationId(prayer: String): Int =
            NOTIFICATION_ID_PRE_PRAYER_FULLSCREEN_BASE + prePrayerKeyOffset(prayer)
    }
}
