package com.logicart.sakinah.core.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val CHANNEL_PRAYER = "prayer_times"
    const val CHANNEL_PRE_ADHAN = "pre_adhan"
    const val CHANNEL_DAILY_DHIKR = "daily_dhikr"
    const val CHANNEL_ADHAN_PLAYBACK = "adhan_playback"
    const val CHANNEL_AUDIO_REMINDERS = "audio_reminders"
    const val CHANNEL_ADHAN_FULLSCREEN = "adhan_fullscreen"
    const val CHANNEL_PRE_PRAYER_FULLSCREEN = "pre_prayer_fullscreen"
    const val CHANNEL_ONGOING_PRAYERS = "prayer_ongoing"
    const val CHANNEL_IQAMAH = "prayer_iqamah"
    const val CHANNEL_MEDIA_PLAYBACK = "media_playback"
    const val CHANNEL_DAILY_SUKUN = "daily_sukun"
    const val CHANNEL_PERIODIC_DHIKR = "periodic_dhikr"

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val prayerChannel = NotificationChannel(
            CHANNEL_PRAYER,
            "مواقيت الصلاة",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيهات عند دخول وقت الصلاة"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 200L, 100L, 200L)
        }

        val preAdhanChannel = NotificationChannel(
            CHANNEL_PRE_ADHAN,
            "تنبيه قبل الأذان",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تذكير قبل دخول وقت الصلاة"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 120L)
        }

        val dailyDhikrChannel = NotificationChannel(
            CHANNEL_DAILY_DHIKR,
            "الذكر اليومي",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "تذكير يومي بالأذكار"
            setSound(null, null)
            enableVibration(false)
        }

        val periodicDhikrChannel = NotificationChannel(
            CHANNEL_PERIODIC_DHIKR,
            "تذكيرات الأذكار الدورية",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "تذكيرات متكررة بالأذكار خلال اليوم"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 90L)
        }

        val adhanPlaybackChannel = NotificationChannel(
            CHANNEL_ADHAN_PLAYBACK,
            "تشغيل الأذان",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "إشعار ثابت أثناء تشغيل الأذان"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        val audioRemindersChannel = NotificationChannel(
            CHANNEL_AUDIO_REMINDERS,
            "التنبيهات الصوتية",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيهات الصلاة على النبي ﷺ والاستعداد للصلاة"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 180L)
        }

        val adhanFullscreenChannel = NotificationChannel(
            CHANNEL_ADHAN_FULLSCREEN,
            "أذان الفيديو بملء الشاشة",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "عرض فيديو الأذان بملء الشاشة فوق القفل"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 200L, 100L, 200L)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val ongoingPrayersChannel = NotificationChannel(
            CHANNEL_ONGOING_PRAYERS,
            "مواقيت الصلاة",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "عرض مواقيت الصلاة والعد التنازلي للصلاة القادمة"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val iqamahChannel = NotificationChannel(
            CHANNEL_IQAMAH,
            "تذكير الإقامة",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "تنبيه إقامة الصلاة بعد الأذان"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 220L, 120L, 220L)
        }

        val mediaPlaybackChannel = NotificationChannel(
            CHANNEL_MEDIA_PLAYBACK,
            "تشغيل الصوتيات",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "عناصر التحكم في إذاعة القرآن الكريم والرقية الشرعية"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        val prePrayerFullscreenChannel = NotificationChannel(
            CHANNEL_PRE_PRAYER_FULLSCREEN,
            "تنبيه ما قبل الصلاة بملء الشاشة",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "شاشة المؤذن الإلكتروني قبل دخول وقت الصلاة"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 180L, 80L, 180L)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
            setShowBadge(true)
        }

        val dailySukunChannel = NotificationChannel(
            CHANNEL_DAILY_SUKUN,
            "سُكون اليوم",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "نصيحة سُكون اليومية"
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannels(
            listOf(
                prayerChannel,
                preAdhanChannel,
                dailyDhikrChannel,
                periodicDhikrChannel,
                dailySukunChannel,
                adhanPlaybackChannel,
                audioRemindersChannel,
                adhanFullscreenChannel,
                prePrayerFullscreenChannel,
                ongoingPrayersChannel,
                iqamahChannel,
                mediaPlaybackChannel
            )
        )
    }
}
