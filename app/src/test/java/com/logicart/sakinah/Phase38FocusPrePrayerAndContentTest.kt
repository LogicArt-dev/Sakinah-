package com.logicart.sakinah

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.duas.DuaLoader
import com.logicart.sakinah.core.notifications.FocusModeScheduler
import com.logicart.sakinah.core.notifications.FocusModeStartReceiver
import com.logicart.sakinah.core.notifications.PrePrayerContentLoader
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.stories.StoryLoader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase38FocusPrePrayerAndContentTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepo(scope: TestScope): SettingsRepository {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { tempFolder.newFile("phase38_prefs.preferences_pb") }
        )
        return SettingsRepository(dataStore)
    }

    @Test
    fun `per prayer settings defaults and backward compatible json decoding for focus mode`() {
        val defaults = PerPrayerSettings()
        assertFalse(defaults.focusModeEnabled)
        assertEquals(15, defaults.focusModeDurationMinutes)

        val json = Json { ignoreUnknownKeys = true }
        val legacyJson = """{"adhan_enabled":true,"muezzin_id":"tobar","iqamah_enabled":true,"iqamah_minutes":10}"""
        val decoded = json.decodeFromString<PerPrayerSettings>(legacyJson)
        assertTrue(decoded.adhanEnabled)
        assertTrue(decoded.iqamahEnabled)
        assertEquals(10, decoded.iqamahMinutes)
        assertFalse(decoded.focusModeEnabled)
        assertEquals(15, decoded.focusModeDurationMinutes)
    }

    @Test
    fun `focus mode scheduler schedules only enabled prayers across 7 days and ignores legacy global flag`() =
        runTest(UnconfinedTestDispatcher()) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val shadowAlarm = shadowOf(alarmManager)
            val shadowNm = shadowOf(nm)
            shadowNm.setNotificationPolicyAccessGranted(true)

            val repo = createRepo(this)
            val scheduler = FocusModeScheduler(context, repo, PrayerEngine())

            // Legacy global flag alone must NOT schedule alarms
            repo.setFocusModeEnabled(true)
            scheduler.rescheduleAll()
            assertEquals(0, shadowAlarm.scheduledAlarms.size)

            // Enable ONLY Fajr (10m) and Maghrib (25m)
            repo.setPerPrayerSettings(
                PrayerName.FAJR,
                PerPrayerSettings(focusModeEnabled = true, focusModeDurationMinutes = 10)
            )
            repo.setPerPrayerSettings(
                PrayerName.MAGHRIB,
                PerPrayerSettings(focusModeEnabled = true, focusModeDurationMinutes = 25)
            )
            scheduler.rescheduleAll()

            val scheduled = shadowAlarm.scheduledAlarms
            assertTrue("Expected >= 12 alarms across 7 days for 2 prayers, got ${scheduled.size}", scheduled.size >= 12)
            assertTrue("Expected <= 14 alarms across 7 days for 2 prayers, got ${scheduled.size}", scheduled.size <= 14)

            val prayers = scheduled.map { shadowOf(it.operation).savedIntent.getStringExtra(FocusModeStartReceiver.EXTRA_PRAYER_NAME) }.toSet()
            assertEquals(setOf("FAJR", "MAGHRIB"), prayers)

            scheduled.forEach { alarm ->
                val intent = shadowOf(alarm.operation).savedIntent
                val prayer = intent.getStringExtra(FocusModeStartReceiver.EXTRA_PRAYER_NAME)
                val duration = intent.getIntExtra(FocusModeStartReceiver.EXTRA_DURATION_MINUTES, -1)
                if (prayer == "FAJR") assertEquals(10, duration)
                if (prayer == "MAGHRIB") assertEquals(25, duration)
            }
        }

    @Test
    fun `pre prayer content pools meet richness targets and include Abu Hurayrah narrations`() {
        val raw = File("src/main/assets/pre_prayer/content.json").readText()
        val entries = PrePrayerContentLoader.parseJson(raw)
        val keys = listOf("fajr", "dhuhr", "jumuah", "asr", "maghrib", "isha", "qiyam")
        var abuTotal = 0
        keys.forEach { key ->
            val entry = entries[key]
            assertNotNull("Missing entry $key", entry)
            entry!!
            assertTrue("$key verses < 8: ${entry.verses.size}", entry.verses.size >= 8)
            assertTrue("$key hadiths < 10: ${entry.hadiths.size}", entry.hadiths.size >= 10)
            assertTrue("$key duas < 6: ${entry.duas.size}", entry.duas.size >= 6)
            assertTrue("$key adhkar < 5: ${entry.adhkar.size}", entry.adhkar.size >= 5)
            assertTrue("$key nudges < 6: ${entry.nudges.size}", entry.nudges.size >= 6)
            entry.hadiths.forEach {
                assertTrue("Empty hadith ref in $key", it.refAr.isNotBlank())
                assertTrue("Empty hadith narrator in $key", it.narratorAr.isNotBlank())
            }
            abuTotal += entry.hadiths.count { it.narratorAr.contains("أبو هريرة") }
        }
        assertTrue("Expected Abu Hurayrah narrations across pools", abuTotal >= 15)
        assertEquals("هل صليت قيام الليل؟", entries["fajr"]!!.resolvedQuestion(true))
        assertEquals(Triple(1L, 5L, 9L), PrePrayerContentLoader.formatCountdownFull(3909_500L))
    }

    @Test
    fun `pre prayer rotation avoids immediate repeats and persists per prayer`() = runTest {
        val repo = createRepo(this)
        val raw = File("src/main/assets/pre_prayer/content.json").readText()
        val fajr = PrePrayerContentLoader.parseJson(raw)["fajr"]!!

        val first = repo.nextPrePrayerSelection("fajr", fajr, randomSeed = 7)
        val second = repo.nextPrePrayerSelection("fajr", fajr, randomSeed = 7)

        assertNotEquals(first.verseIndex, second.verseIndex)
        assertNotEquals(first.hadithIndex, second.hadithIndex)
        assertNotEquals(first.duaIndex, second.duaIndex)
        assertNotEquals(first.dhikrIndex, second.dhikrIndex)
        assertNotEquals(first.nudgeIndex, second.nudgeIndex)

        assertEquals(0, PrePrayerContentLoader.nextRotatedIndex(0, 1))
        assertNotEquals(3, PrePrayerContentLoader.nextRotatedIndex(3, 8, stepOffset = 0))
    }

    @Test
    fun `stories include 37 original plus companion stories including Abu Hurayrah`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stories = StoryLoader.loadAll(context)
        assertTrue("Expected >= 45 stories, got ${stories.size}", stories.size >= 45)
        val companions = stories.filter { it.category == "companion" }
        assertTrue("Expected >= 8 companion stories, got ${companions.size}", companions.size >= 8)
        val abu = companions.find { it.id == "abu_hurayrah" }
        assertNotNull("Abu Hurayrah story missing", abu)
        assertTrue(abu!!.titleAr.contains("أبو هريرة"))
        assertTrue(abu.sourceAr.contains("صحيح البخاري"))
        assertEquals(stories.size, stories.map { it.id }.toSet().size)
    }

    @Test
    fun `duas include 102 original plus 20 new authentic duas without duplicate ids`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val categories = DuaLoader.loadAll(context)
        val allDuas = categories.flatMap { it.duas }
        assertTrue("Expected >= 117 duas, got ${allDuas.size}", allDuas.size >= 117)
        assertEquals(allDuas.size, allDuas.map { it.id }.toSet().size)
        assertTrue(allDuas.all { it.arabic.isNotBlank() && it.referenceAr.isNotBlank() && it.translationEn.isNotBlank() })
    }

    @Test
    fun `static checks confirm global focus ui removed and per prayer focus ui wired`() {
        val settingsScreen = File("src/main/java/com/logicart/sakinah/feature/settings/SettingsScreen.kt").readText()
        assertFalse(settingsScreen.contains("settings_focus_mode_switch"))
        assertFalse(settingsScreen.contains("settings_focus_mode_duration_item"))

        val perPrayerScreen = File("src/main/java/com/logicart/sakinah/feature/settings/PerPrayerSettingsScreen.kt").readText()
        assertTrue(perPrayerScreen.contains("per_prayer_focus_mode_switch"))
        assertTrue(perPrayerScreen.contains("per_prayer_focus_duration_item"))
        assertTrue(perPrayerScreen.contains("FocusModePermissionDialog"))

        val prePrayerActivity = File("src/main/java/com/logicart/sakinah/feature/reminder/PrePrayerReminderActivity.kt").readText()
        assertFalse("Raw hex forbidden in PrePrayerReminderActivity", Regex("Color\\(0x[0-9A-Fa-f]{6,8}\\)").containsMatchIn(prePrayerActivity))
        assertTrue(prePrayerActivity.contains("pre_prayer_countdown_pill"))
        assertTrue(prePrayerActivity.contains("pre_prayer_nudge_line"))
        assertTrue(prePrayerActivity.contains("nextPrePrayerSelection"))
    }
}
