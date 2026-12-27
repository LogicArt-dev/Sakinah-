package com.logicart.sakinah

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.notifications.FullScreenIntentHelper
import com.logicart.sakinah.core.notifications.NotificationChannels
import com.logicart.sakinah.core.notifications.PrayerNotifier
import com.logicart.sakinah.core.notifications.PreparationReminderScheduler
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.feature.reminder.PrePrayerReminderActivity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase33PrePrayerFullscreenTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `fullscreen notification payload builds alarm notification with fullScreenIntent and actions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NotificationChannels.createAll(context)
        val notifier = PrayerNotifier(context)
        val targetMs = Instant.parse("2026-06-15T12:15:00Z").toEpochMilli()

        val payload = notifier.buildPrePrayerFullscreenPayload(
            prayer = "FAJR",
            minutesBefore = 15,
            targetPrayerTimeMs = targetMs,
            assetPath = "audio/reminders/prep_fajr.mp3",
            isFriday = false
        )

        val notif = payload.notification
        assertEquals(NotificationChannels.CHANNEL_PRE_PRAYER_FULLSCREEN, notif.channelId)
        assertEquals(Notification.CATEGORY_ALARM, notif.category)
        assertEquals(Notification.VISIBILITY_PUBLIC, notif.visibility)
        assertNotNull("fullScreenIntent must be attached", notif.fullScreenIntent)
        assertNotNull("contentIntent must be attached", notif.contentIntent)
        assertTrue(
            "Ongoing alarm flag must be set",
            (notif.flags and Notification.FLAG_ONGOING_EVENT) != 0
        )
        assertFalse(
            "Auto-cancel must not clear active alarm notification",
            (notif.flags and Notification.FLAG_AUTO_CANCEL) != 0
        )
        assertEquals(2, notif.actions.size)

        val fullScreenShadow = Shadows.shadowOf(notif.fullScreenIntent)
        assertEquals(
            PrePrayerReminderActivity::class.java.name,
            fullScreenShadow.savedIntent.component?.className
        )
        assertEquals("FAJR", fullScreenShadow.savedIntent.getStringExtra(PrePrayerReminderActivity.EXTRA_PRAYER_NAME))
        assertEquals(payload.notificationId, fullScreenShadow.savedIntent.getIntExtra(PrePrayerReminderActivity.EXTRA_NOTIFICATION_ID, -1))

        val stopShadow = Shadows.shadowOf(notif.actions[1].actionIntent)
        assertEquals(ReminderAudioService.ACTION_STOP, stopShadow.savedIntent.action)
        assertEquals(payload.notificationId, stopShadow.savedIntent.getIntExtra(ReminderAudioService.EXTRA_CANCEL_NOTIFICATION_ID, -1))
        assertTrue(stopShadow.savedIntent.getBooleanExtra(ReminderAudioService.EXTRA_NOTIFY_PRE_PRAYER_STOP, false))
    }

    @Test
    fun `pre_prayer_fullscreen channel uses high importance public lockscreen and silent sound`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NotificationChannels.createAll(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = nm.getNotificationChannel(NotificationChannels.CHANNEL_PRE_PRAYER_FULLSCREEN)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel!!.importance)
        assertEquals(Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)
        assertEquals(null, channel.sound)
        assertTrue(channel.shouldVibrate())
    }

    @Test
    fun `FullScreenIntentHelper builds API 34+ manage fullscreen settings intent cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settingsIntent = FullScreenIntentHelper.buildFullScreenIntentSettingsIntent(context)
        assertEquals(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, settingsIntent.action)
        assertEquals("package:${context.packageName}", settingsIntent.dataString)
        assertTrue((settingsIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        // Ensure permission query is safe in Robolectric
        FullScreenIntentHelper.canUseFullScreenIntent(context)
    }

    @Test
    fun `PrePrayerReminderActivity parseExtras handles full intent and defaults safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val now = 1_760_000_000_000L
        val intent = PrePrayerReminderActivity.createIntent(
            context = context,
            prayerName = "ASR",
            previousPrayerName = "JUMUAH",
            minutesBefore = 20,
            targetPrayerTimeMs = now + 1_200_000L,
            assetPath = "audio/reminders/prep_asr.mp3",
            colorArgb = 0x123456,
            isFriday = true,
            notificationId = 3242
        )

        val parsed = PrePrayerReminderActivity.parseExtras(intent, nowMs = now)
        assertEquals("ASR", parsed.prayerName)
        assertEquals("JUMUAH", parsed.previousPrayerName)
        assertEquals(20, parsed.minutesBefore)
        assertEquals(now + 1_200_000L, parsed.targetPrayerTimeMs)
        assertEquals("audio/reminders/prep_asr.mp3", parsed.assetPath)
        assertEquals(0x123456, parsed.accentColorArgb)
        assertTrue(parsed.isFriday)
        assertEquals(3242, parsed.notificationId)

        val fallback = PrePrayerReminderActivity.parseExtras(null, nowMs = now)
        assertEquals("FAJR", fallback.prayerName)
        assertEquals("QIYAM", fallback.previousPrayerName)
        assertEquals(15, fallback.minutesBefore)
        assertEquals(now + 15L * 60_000L, fallback.targetPrayerTimeMs)
        assertEquals(-1, fallback.notificationId)
    }

    @Test
    fun `PreparationReminderScheduler schedules AlarmClock alarms when enabled`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tempFolder.newFile("phase33_prep_prefs.preferences_pb") }
        )
        val repo = SettingsRepository(dataStore)
        repo.setUserLocation(UserLocation(30.0444, 31.2357, "Cairo"))
        repo.setPerPrayerSettings(
            PrayerName.FAJR,
            PerPrayerSettings(preReminderEnabled = true, preReminderMinutes = 15)
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val scheduler = PreparationReminderScheduler(context, repo, PrayerEngine())
        scheduler.rescheduleAll()

        val scheduledAlarms = Shadows.shadowOf(alarmManager).scheduledAlarms
        assertTrue("Expected AlarmClock / exact alarms scheduled", scheduledAlarms.isNotEmpty())
        assertNotNull("Expected AlarmClockInfo registered", alarmManager.nextAlarmClock)
        assertTrue(
            "Expected at least one AlarmClockInfo-backed alarm",
            scheduledAlarms.any { it.showIntent != null }
        )
    }
}
