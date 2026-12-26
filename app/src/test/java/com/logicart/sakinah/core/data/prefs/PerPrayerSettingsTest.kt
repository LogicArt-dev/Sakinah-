package com.logicart.sakinah.core.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.logicart.sakinah.core.prayer.PrayerName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class PerPrayerSettingsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createDataStoreAndRepo(scope: TestScope): Pair<DataStore<Preferences>, SettingsRepository> {
        val file = tempFolder.newFile("per_prayer_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file }
        )
        return dataStore to SettingsRepository(dataStore)
    }

    @Test
    fun `default per-prayer settings use Tobar, adhan off, 15m pre-reminder, notification on`() =
        runTest(UnconfinedTestDispatcher()) {
            val (_, repo) = createDataStoreAndRepo(this)
            PerPrayerSettings.CONFIGURABLE_PRAYERS.forEach { prayer ->
                val config = repo.getPerPrayerSettings(prayer)
                assertFalse(config.adhanEnabled)
                assertEquals("tobar", config.muezzinId)
                assertFalse(config.preReminderEnabled)
                assertEquals(15, config.preReminderMinutes)
                assertTrue(config.notificationEnabled)
            }
        }

    @Test
    fun `per-prayer settings persist independently per prayer and clamp minutes`() =
        runTest(UnconfinedTestDispatcher()) {
            val (_, repo) = createDataStoreAndRepo(this)

            repo.setPerPrayerSettings(
                PrayerName.FAJR,
                PerPrayerSettings(
                    adhanEnabled = true,
                    muezzinId = "warda",
                    preReminderEnabled = true,
                    preReminderMinutes = 30,
                    notificationEnabled = true
                )
            )
            repo.setPerPrayerSettings(
                PrayerName.ASR,
                PerPrayerSettings(
                    adhanEnabled = true,
                    muezzinId = "jazi",
                    preReminderEnabled = true,
                    preReminderMinutes = 2,
                    notificationEnabled = false
                )
            )

            val fajr = repo.getPerPrayerSettings(PrayerName.FAJR)
            val asr = repo.getPerPrayerSettings(PrayerName.ASR)
            val maghrib = repo.getPerPrayerSettings(PrayerName.MAGHRIB)

            assertEquals("warda", fajr.muezzinId)
            assertEquals(30, fajr.preReminderMinutes)
            assertTrue(fajr.adhanEnabled)
            assertTrue(fajr.notificationEnabled)

            assertEquals("jazi", asr.muezzinId)
            assertEquals(5, asr.preReminderMinutes) // clamped to >= 5
            assertFalse(asr.notificationEnabled)

            assertFalse(maghrib.adhanEnabled)
            assertEquals("tobar", maghrib.muezzinId)
        }

    @Test
    fun `legacy global audio and prep settings migrate once into per-prayer settings`() =
        runTest(UnconfinedTestDispatcher()) {
            val (dataStore, repo) = createDataStoreAndRepo(this)
            dataStore.edit { prefs ->
                prefs[PreferenceKeys.ADHAN_AUDIO_ENABLED] = true
                prefs[PreferenceKeys.PREP_REMINDERS_ENABLED] = true
                prefs[PreferenceKeys.PREP_FAJR_ENABLED] = false
                prefs[PreferenceKeys.PREP_DHUHR_ENABLED] = true
                prefs[PreferenceKeys.PREP_LEAD_MINUTES] = 20
            }

            repo.ensurePerPrayerMigrated()

            val fajr = repo.getPerPrayerSettings(PrayerName.FAJR)
            val dhuhr = repo.getPerPrayerSettings(PrayerName.DHUHR)

            assertTrue(fajr.adhanEnabled)
            assertFalse(fajr.preReminderEnabled)
            assertEquals(20, fajr.preReminderMinutes)
            assertTrue(fajr.notificationEnabled)

            assertTrue(dhuhr.adhanEnabled)
            assertTrue(dhuhr.preReminderEnabled)
            assertEquals(20, dhuhr.preReminderMinutes)

            // Updating Fajr afterward is preserved across repeated ensurePerPrayerMigrated() calls
            repo.setPerPrayerSettings(PrayerName.FAJR, fajr.copy(muezzinId = "jazi"))
            repo.ensurePerPrayerMigrated()
            assertEquals("jazi", repo.perPrayerSettingsFlow(PrayerName.FAJR).first().muezzinId)
        }

    @Test
    fun `custom adhan source and iqamah settings persist independently per prayer and clamp iqamah minutes`() =
        runTest(UnconfinedTestDispatcher()) {
            val (_, repo) = createDataStoreAndRepo(this)

            repo.setPerPrayerSettings(
                PrayerName.FAJR,
                PerPrayerSettings(
                    adhanEnabled = true,
                    muezzinId = "abdulbasit",
                    source = PerPrayerSettings.SOURCE_CUSTOM,
                    customFilePath = "/tmp/fajr_custom.mp3",
                    customDisplayName = "fajr_custom.mp3",
                    iqamahEnabled = true,
                    iqamahMinutes = 45 // clamped to 30
                )
            )
            repo.setPerPrayerSettings(
                PrayerName.DHUHR,
                PerPrayerSettings(
                    adhanEnabled = true,
                    source = "INVALID_SOURCE", // normalized to BUNDLED
                    iqamahEnabled = true,
                    iqamahMinutes = 0 // clamped to 1
                )
            )

            val fajr = repo.getPerPrayerSettings(PrayerName.FAJR)
            val dhuhr = repo.getPerPrayerSettings(PrayerName.DHUHR)

            assertEquals(PerPrayerSettings.SOURCE_CUSTOM, fajr.source)
            assertEquals("/tmp/fajr_custom.mp3", fajr.customFilePath)
            assertEquals("fajr_custom.mp3", fajr.customDisplayName)
            assertTrue(fajr.iqamahEnabled)
            assertEquals(30, fajr.iqamahMinutes)

            assertEquals(PerPrayerSettings.SOURCE_BUNDLED, dhuhr.source)
            assertTrue(dhuhr.iqamahEnabled)
            assertEquals(1, dhuhr.iqamahMinutes)
        }

    @Test
    fun `friday settings and ongoing prayers notification toggle persist with sensible defaults`() =
        runTest(UnconfinedTestDispatcher()) {
            val (_, repo) = createDataStoreAndRepo(this)

            assertFalse(repo.isOngoingPrayersNotificationEnabled())
            val defaults = repo.getFridaySettings()
            assertFalse(defaults.kahfEnabled)
            assertEquals(8, defaults.kahfHour)
            assertEquals(0, defaults.kahfMinute)
            assertEquals(30, defaults.firstAdhanMinutesBeforeDhuhr)
            assertEquals(10, defaults.secondAdhanMinutesBeforeDhuhr)
            assertEquals(35, defaults.khutbahDndDurationMinutes)

            repo.setOngoingPrayersNotificationEnabled(true)
            repo.setFridayKahfEnabled(true)
            repo.setFridayKahfTime(9, 15)
            repo.setFridayFirstAdhanEnabled(true)
            repo.setFridayFirstAdhanMinutes(45)
            repo.setFridayFirstAdhanMuezzinId("rifaat")
            repo.setFridaySecondAdhanEnabled(true)
            repo.setFridaySecondAdhanMinutes(10)
            repo.setFridaySecondAdhanMuezzinId("minshawi")
            repo.setFridayKhutbahDndEnabled(true)
            repo.setFridayKhutbahDndStartOffsetMinutes(5)
            repo.setFridayKhutbahDndDurationMinutes(40)

            assertTrue(repo.isOngoingPrayersNotificationEnabled())
            val updated = repo.getFridaySettings()
            assertTrue(updated.kahfEnabled)
            assertEquals(9, updated.kahfHour)
            assertEquals(15, updated.kahfMinute)
            assertTrue(updated.firstAdhanEnabled)
            assertEquals(45, updated.firstAdhanMinutesBeforeDhuhr)
            assertEquals("rifaat", updated.firstAdhanMuezzinId)
            assertTrue(updated.secondAdhanEnabled)
            assertEquals(10, updated.secondAdhanMinutesBeforeDhuhr)
            assertEquals("minshawi", updated.secondAdhanMuezzinId)
            assertTrue(updated.khutbahDndEnabled)
            assertEquals(5, updated.khutbahDndStartOffsetMinutes)
            assertEquals(40, updated.khutbahDndDurationMinutes)
        }
}
