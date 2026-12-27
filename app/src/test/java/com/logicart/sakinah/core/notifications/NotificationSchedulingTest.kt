package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationSchedulingTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepository(scope: TestScope): SettingsRepository {
        val file = tempFolder.newFile("notif_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file }
        )
        return SettingsRepository(dataStore)
    }

    @Test
    fun `prayer alarm scheduler skips when disabled and schedules future alarms when enabled`() =
        runTest(UnconfinedTestDispatcher()) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val shadowAlarm = shadowOf(alarmManager)
            val repo = createRepository(this)
            val scheduler = PrayerAlarmScheduler(context, repo, PrayerEngine())

            scheduler.rescheduleAll()
            assertEquals(0, shadowAlarm.scheduledAlarms.size)

            repo.setUserLocation(UserLocation(30.0444, 31.2357, "Cairo"))
            repo.setNotificationsEnabled(true)
            val beforeScheduleMs = System.currentTimeMillis()
            scheduler.rescheduleAll()

            assertTrue("Expected at least tomorrow's 5 prayer alarms", shadowAlarm.scheduledAlarms.size >= 5)
            assertTrue(
                "All scheduled prayer alarms should be in the future",
                shadowAlarm.scheduledAlarms.all { it.triggerAtTime > beforeScheduleMs }
            )

            scheduler.cancelAll()
            assertEquals(0, shadowAlarm.scheduledAlarms.size)
        }

    @Test
    fun `prayer alarm scheduler schedules per-prayer adhan and pre-reminder with muezzin id`() =
        runTest(UnconfinedTestDispatcher()) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val shadowAlarm = shadowOf(alarmManager)
            val repo = createRepository(this)
            val scheduler = PrayerAlarmScheduler(context, repo, PrayerEngine())

            repo.setUserLocation(UserLocation(30.0444, 31.2357, "Cairo"))
            repo.setNotificationsEnabled(true)

            PerPrayerSettings.CONFIGURABLE_PRAYERS.forEach { prayer ->
                repo.setPerPrayerSettings(
                    prayer,
                    PerPrayerSettings(
                        adhanEnabled = prayer == PrayerName.FAJR,
                        muezzinId = if (prayer == PrayerName.FAJR) "warda" else "tobar",
                        preReminderEnabled = prayer == PrayerName.FAJR,
                        preReminderMinutes = 20,
                        notificationEnabled = prayer == PrayerName.FAJR
                    )
                )
            }

            scheduler.rescheduleAll()

            val scheduled = shadowAlarm.scheduledAlarms
            assertTrue("Expected >= 6 future alarms for Fajr (main + pre)", scheduled.size >= 12)
            val mainFajrAlarms = scheduled.filter { alarm ->
                val intent = shadowOf(alarm.operation).savedIntent
                intent.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME) == PrayerName.FAJR.name &&
                    !intent.getBooleanExtra(PrayerAlarmReceiver.EXTRA_IS_PRE_ADHAN, false)
            }
            val preFajrAlarms = scheduled.filter { alarm ->
                val intent = shadowOf(alarm.operation).savedIntent
                intent.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME) == PrayerName.FAJR.name &&
                    intent.getBooleanExtra(PrayerAlarmReceiver.EXTRA_IS_PRE_ADHAN, false)
            }
            assertTrue(mainFajrAlarms.isNotEmpty())
            assertTrue(preFajrAlarms.isNotEmpty())
            assertEquals(
                "warda",
                shadowOf(mainFajrAlarms.first().operation).savedIntent
                    .getStringExtra(PrayerAlarmReceiver.EXTRA_MUEZZIN_ID)
            )
            assertEquals(
                20,
                shadowOf(preFajrAlarms.first().operation).savedIntent
                    .getIntExtra(PrayerAlarmReceiver.EXTRA_MINUTES, 0)
            )
        }

    @Test
    fun `focus mode scheduler skips without DND permission and schedules when granted`() =
        runTest(UnconfinedTestDispatcher()) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val shadowAlarm = shadowOf(alarmManager)
            val shadowNm = shadowOf(notificationManager)
            val repo = createRepository(this)
            val scheduler = FocusModeScheduler(context, repo, PrayerEngine())

            for (prayer in com.logicart.sakinah.core.data.prefs.PerPrayerSettings.CONFIGURABLE_PRAYERS) {
                val existing = repo.getPerPrayerSettings(prayer)
                repo.setPerPrayerSettings(prayer, existing.copy(focusModeEnabled = true, focusModeDurationMinutes = 20))
            }
            shadowNm.setNotificationPolicyAccessGranted(false)
            assertFalse(FocusModeHelper.hasPermission(context))

            scheduler.rescheduleAll()
            assertEquals("Should not schedule without DND policy permission", 0, shadowAlarm.scheduledAlarms.size)

            shadowNm.setNotificationPolicyAccessGranted(true)
            assertTrue(FocusModeHelper.hasPermission(context))

            scheduler.rescheduleAll()
            assertTrue("Expected Focus Mode alarms when permission is granted", shadowAlarm.scheduledAlarms.size >= 5)
        }

    @Test
    fun `daily dhikr scheduler picks future firing time for enabled reminder`() =
        runTest(UnconfinedTestDispatcher()) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val shadowAlarm = shadowOf(alarmManager)
            val repo = createRepository(this)
            val scheduler = DailyDhikrScheduler(context, repo)

            val fixedClock = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC)
            val now = LocalDateTime.now(fixedClock)
            val pastTime = now.minusMinutes(10)
            repo.setDailyDhikrEnabled(true)
            repo.setDailyDhikrTime(pastTime.hour, pastTime.minute)

            scheduler.rescheduleAll(fixedClock)
            assertEquals(1, shadowAlarm.scheduledAlarms.size)

            val triggerAt = shadowAlarm.scheduledAlarms.first().triggerAtTime
            val scheduledTime = Instant.ofEpochMilli(triggerAt).atZone(ZoneOffset.UTC).toLocalDateTime()
            assertEquals(LocalDateTime.of(2026, 6, 16, 11, 50), scheduledTime)
            assertTrue("Daily dhikr alarm should be scheduled in the future", scheduledTime.isAfter(now))

            scheduler.cancel()
            assertEquals(0, shadowAlarm.scheduledAlarms.size)
        }
}
