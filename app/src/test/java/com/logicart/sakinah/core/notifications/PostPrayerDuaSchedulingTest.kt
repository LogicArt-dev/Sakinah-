package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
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
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PostPrayerDuaSchedulingTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepository(scope: TestScope): SettingsRepository {
        val file = tempFolder.newFile("post_dua_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file }
        )
        return SettingsRepository(dataStore)
    }

    @Test
    fun `legacy PerPrayerSettings JSON without dua fields deserializes cleanly with defaults`() {
        val json = Json { ignoreUnknownKeys = true }
        val legacy = """{"adhan_enabled":true,"muezzin_id":"warda","pre_reminder_enabled":true,"pre_reminder_minutes":10,"notification_enabled":true}"""
        val decoded = json.decodeFromString<PerPrayerSettings>(legacy)

        assertTrue(decoded.adhanEnabled)
        assertEquals("warda", decoded.muezzinId)
        assertFalse(decoded.duaAfterEnabled)
        assertEquals(PerPrayerSettings.DEFAULT_DUA_AFTER_DELAY_MINUTES, decoded.duaAfterDelayMinutes)
    }

    @Test
    fun `computePostPrayerDuaTime respects all delay options`() {
        val base = LocalDateTime.of(2026, 6, 1, 12, 15)
        PerPrayerSettings.DUA_AFTER_DELAY_OPTIONS.forEach { delayMinutes ->
            val expected = base.plusMinutes(delayMinutes.toLong())
            assertEquals(expected, PrayerAlarmScheduler.computePostPrayerDuaTime(base, delayMinutes))
        }
        // Out of bounds values are coerced cleanly to 0..15
        assertEquals(base, PrayerAlarmScheduler.computePostPrayerDuaTime(base, -5))
        assertEquals(base.plusMinutes(15), PrayerAlarmScheduler.computePostPrayerDuaTime(base, 45))
    }

    @Test
    fun `post prayer dua request codes are unique across prayers and days`() {
        val codes = mutableSetOf<Int>()
        for (dayOffset in 0 until PrayerAlarmScheduler.HORIZON_DAYS) {
            PerPrayerSettings.CONFIGURABLE_PRAYERS.forEach { prayer ->
                val code = PrayerAlarmScheduler.postPrayerDuaRequestCode(dayOffset, prayer)
                assertTrue("Duplicate request code $code for $prayer day $dayOffset", codes.add(code))
            }
        }
        assertEquals(
            PrayerAlarmScheduler.HORIZON_DAYS * PerPrayerSettings.CONFIGURABLE_PRAYERS.size,
            codes.size
        )
    }

    @Test
    fun `scheduler schedules and cancels post-prayer dua per prayer independently`() =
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
                        adhanEnabled = false,
                        notificationEnabled = false,
                        preReminderEnabled = false,
                        duaAfterEnabled = prayer == PrayerName.FAJR || prayer == PrayerName.ISHA,
                        duaAfterDelayMinutes = if (prayer == PrayerName.FAJR) 10 else 2
                    )
                )
            }

            scheduler.rescheduleAll()

            val duaAlarms = shadowAlarm.scheduledAlarms.filter { alarm ->
                shadowOf(alarm.operation).savedIntent.component?.className?.endsWith("PostPrayerDuaReceiver") == true
            }
            val prayersScheduled = duaAlarms.mapNotNull { alarm ->
                shadowOf(alarm.operation).savedIntent.getStringExtra(PostPrayerDuaReceiver.EXTRA_PRAYER_NAME)
            }.toSet()

            assertTrue("Expected Fajr post-prayer dua alarms", prayersScheduled.contains(PrayerName.FAJR.name))
            assertTrue("Expected Isha post-prayer dua alarms", prayersScheduled.contains(PrayerName.ISHA.name))
            assertFalse("Dhuhr post-prayer dua should not be scheduled", prayersScheduled.contains(PrayerName.DHUHR.name))
            assertTrue("Expected >= 12 future post-prayer dua alarms across 7 days", duaAlarms.size >= 12)

            scheduler.cancelAll()
            assertEquals(0, shadowAlarm.scheduledAlarms.size)
        }

    @Test
    fun `optional post-prayer dua audio missing check is safe and receiver handles blank intent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(ShortAudioPlayer.hasAsset(context, PostPrayerDuaReceiver.DUA_ASSET_PATH))

        val receiver = PostPrayerDuaReceiver()
        receiver.onReceive(context, Intent(context, PostPrayerDuaReceiver::class.java))
    }
}
