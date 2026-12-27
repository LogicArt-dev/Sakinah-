package com.logicart.sakinah.core.notifications

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.prayer.PrayerEngine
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SalawatReliabilityTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepository(scope: TestScope): SettingsRepository {
        val file = tempFolder.newFile("salawat_rel_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file }
        )
        return SettingsRepository(dataStore)
    }

    @Test
    fun `salawat scheduler schedules reliable alarm and cancels cleanly across intervals`() =
        runTest(UnconfinedTestDispatcher()) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val shadowAlarm = shadowOf(alarmManager)
            val repo = createRepository(this)
            val scheduler = SalawatRandomScheduler(context, repo, PrayerEngine())

            scheduler.rescheduleAll()
            assertEquals(0, shadowAlarm.scheduledAlarms.size)

            repo.setSalawatRemindersEnabled(true)
            repo.setSalawatHours(0, 23)
            listOf(3, 15, 60).forEach { interval ->
                repo.setSalawatIntervalMinutes(interval)
                val now = System.currentTimeMillis()
                scheduler.rescheduleAll()
                assertEquals(1, shadowAlarm.scheduledAlarms.size)
                val alarm = shadowAlarm.scheduledAlarms.first()
                assertTrue("Trigger time must be in future", alarm.triggerAtTime > now)
                val savedIntent = shadowOf(alarm.operation).savedIntent
                assertTrue(
                    "Expected SalawatReminderReceiver target",
                    savedIntent.component?.className?.endsWith("SalawatReminderReceiver") == true
                )
            }

            scheduler.cancel()
            assertEquals(0, shadowAlarm.scheduledAlarms.size)
        }

    @Test
    fun `short audio player safely reports real bundled salawat asset and missing paths`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(ShortAudioPlayer.hasAsset(context, "audio/reminders/salawat.mp3"))
        assertFalse(ShortAudioPlayer.hasAsset(context, "audio/reminders/nonexistent.mp3"))
    }

    @Test
    fun `boot receiver ignores unrelated broadcast actions safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val receiver = BootReceiver()
        receiver.onReceive(context, Intent(Intent.ACTION_VIEW))
    }
}
