package com.logicart.sakinah

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.logicart.sakinah.core.data.prefs.EidAdhaTakbeerFrequency
import com.logicart.sakinah.core.data.prefs.PreferenceKeys
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.EidTakbeerCalculator
import com.logicart.sakinah.core.notifications.RamadanScheduler
import com.logicart.sakinah.core.occasions.Occasion
import com.logicart.sakinah.core.occasions.OccasionEngine
import com.logicart.sakinah.core.occasions.OccasionPrefs
import com.logicart.sakinah.core.prayer.PrayerTimesData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahChronology

class Phase35AutoSeasonalAndSettingsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleTimes(date: LocalDate): PrayerTimesData = PrayerTimesData(
        date = date,
        fajr = date.atTime(5, 0),
        sunrise = date.atTime(6, 20),
        dhuhr = date.atTime(12, 15),
        asr = date.atTime(15, 35),
        maghrib = date.atTime(18, 10),
        isha = date.atTime(19, 30)
    )

    @Test
    fun `flows force automatic occasion and ramadan behavior despite legacy stored values`() = runTest {
        val ds = PreferenceDataStoreFactory.create { tempFolder.newFile("p35_forced.preferences_pb") }
        ds.edit { prefs ->
            prefs[PreferenceKeys.RAMADAN_MODE_AUTO] = false
            prefs[PreferenceKeys.RAMADAN_MANUAL_FORCE] = true
            prefs[PreferenceKeys.HIJRI_DAY_OFFSET] = 2
            prefs[PreferenceKeys.SHOW_CALENDAR_ON_HOME] = false
            prefs[PreferenceKeys.RAMADAN_IFTAR_NOTIF_ENABLED] = false
            prefs[PreferenceKeys.RAMADAN_IFTAR_CANNON_ENABLED] = false
            prefs[PreferenceKeys.RAMADAN_IMSAK_ENABLED] = false
            prefs[PreferenceKeys.RAMADAN_QIYAM_ENABLED] = false
            prefs[PreferenceKeys.RAMADAN_IFTAR_DUA_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_ATMOSPHERE_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_ANIMATIONS_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_RAMADAN_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_EID_FITR_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_EID_ADHA_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_OTHER_ENABLED] = false
            prefs[PreferenceKeys.EID_FITR_TAKBEER_ENABLED] = false
            prefs[PreferenceKeys.EID_ADHA_TAKBEER_ENABLED] = false
        }

        val repo = SettingsRepository(ds)
        assertTrue(repo.ramadanModeAuto.first())
        assertFalse(repo.ramadanManualForce.first())
        assertEquals(0, repo.hijriDayOffset.first())
        assertTrue(repo.showCalendarOnHome.first())
        assertTrue(repo.ramadanIftarNotifEnabled.first())
        assertTrue(repo.ramadanIftarCannonEnabled.first())
        assertTrue(repo.ramadanImsakEnabled.first())
        assertTrue(repo.ramadanQiyamEnabled.first())
        assertTrue(repo.ramadanIftarDuaEnabled.first())
        assertTrue(repo.eidFitrTakbeerEnabled.first())
        assertTrue(repo.eidAdhaTakbeerEnabled.first())

        val occasions = repo.occasionPrefs.first()
        assertEquals(
            OccasionPrefs(
                masterEnabled = true,
                animationsEnabled = true,
                ramadanEnabled = true,
                eidFitrEnabled = true,
                eidAdhaEnabled = true,
                otherEnabled = true
            ),
            occasions
        )
    }

    @Test
    fun `ensureAutoOccasionPrefsMigrated resets all stale legacy preference keys`() = runTest {
        val ds = PreferenceDataStoreFactory.create { tempFolder.newFile("p35_migrate.preferences_pb") }
        ds.edit { prefs ->
            prefs[PreferenceKeys.RAMADAN_MODE_AUTO] = false
            prefs[PreferenceKeys.RAMADAN_MANUAL_FORCE] = true
            prefs[PreferenceKeys.HIJRI_DAY_OFFSET] = -2
            prefs[PreferenceKeys.SHOW_CALENDAR_ON_HOME] = false
            prefs[PreferenceKeys.SEASONAL_ATMOSPHERE_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_ANIMATIONS_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_RAMADAN_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_EID_FITR_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_EID_ADHA_ENABLED] = false
            prefs[PreferenceKeys.SEASONAL_OTHER_ENABLED] = false
            prefs[PreferenceKeys.EID_FITR_TAKBEER_ENABLED] = false
            prefs[PreferenceKeys.EID_ADHA_TAKBEER_ENABLED] = false
        }

        val repo = SettingsRepository(ds)
        repo.ensureAutoOccasionPrefsMigrated()

        val raw = ds.data.first()
        assertEquals(true, raw[PreferenceKeys.RAMADAN_MODE_AUTO])
        assertEquals(false, raw[PreferenceKeys.RAMADAN_MANUAL_FORCE])
        assertEquals(0, raw[PreferenceKeys.HIJRI_DAY_OFFSET])
        assertEquals(true, raw[PreferenceKeys.SHOW_CALENDAR_ON_HOME])
        assertEquals(true, raw[PreferenceKeys.RAMADAN_IFTAR_NOTIF_ENABLED])
        assertEquals(true, raw[PreferenceKeys.RAMADAN_IFTAR_CANNON_ENABLED])
        assertEquals(true, raw[PreferenceKeys.RAMADAN_IMSAK_ENABLED])
        assertEquals(true, raw[PreferenceKeys.RAMADAN_QIYAM_ENABLED])
        assertEquals(true, raw[PreferenceKeys.RAMADAN_IFTAR_DUA_ENABLED])
        assertEquals(true, raw[PreferenceKeys.SEASONAL_ATMOSPHERE_ENABLED])
        assertEquals(true, raw[PreferenceKeys.SEASONAL_ANIMATIONS_ENABLED])
        assertEquals(true, raw[PreferenceKeys.SEASONAL_RAMADAN_ENABLED])
        assertEquals(true, raw[PreferenceKeys.SEASONAL_EID_FITR_ENABLED])
        assertEquals(true, raw[PreferenceKeys.SEASONAL_EID_ADHA_ENABLED])
        assertEquals(true, raw[PreferenceKeys.SEASONAL_OTHER_ENABLED])
        assertEquals(true, raw[PreferenceKeys.EID_FITR_TAKBEER_ENABLED])
        assertEquals(true, raw[PreferenceKeys.EID_ADHA_TAKBEER_ENABLED])
    }

    @Test
    fun `ramadan activation and scheduler ignore manualForce and auto false`() = runTest {
        val ds = PreferenceDataStoreFactory.create { tempFolder.newFile("p35_ramadan.preferences_pb") }
        val repo = SettingsRepository(ds)

        val ramadanDate = LocalDate.from(HijrahChronology.INSTANCE.date(1447, 9, 10))
        val nonRamadanDate = LocalDate.from(HijrahChronology.INSTANCE.date(1447, 4, 15))

        assertTrue(repo.isRamadanModeActiveNow(ramadanDate))
        assertFalse(repo.isRamadanModeActiveNow(nonRamadanDate))
        assertTrue(repo.isRamadanModeActive(auto = false, manualForce = false, hijriOffset = 0, date = ramadanDate))
        assertFalse(repo.isRamadanModeActive(auto = false, manualForce = true, hijriOffset = 0, date = nonRamadanDate))

        val config = RamadanScheduler.RamadanScheduleConfig(
            auto = false,
            manualForce = true,
            hijriOffset = 0,
            imsakEnabled = true,
            imsakMinutesBefore = 15,
            iftarEnabled = true,
            iftarDuaEnabled = true,
            iftarCannonEnabled = true,
            qiyamEnabled = true,
            qiyamAfterIshaMinutes = 30
        )

        val nonRamadanTriggers = RamadanScheduler.computeTriggers(
            today = nonRamadanDate,
            now = nonRamadanDate.atTime(0, 1),
            zone = ZoneId.of("UTC"),
            timesProvider = ::sampleTimes,
            config = config,
            horizonDays = 1
        )
        assertTrue("Non-Ramadan date must produce no triggers even with manualForce=true", nonRamadanTriggers.isEmpty())

        val ramadanTriggers = RamadanScheduler.computeTriggers(
            today = ramadanDate,
            now = ramadanDate.atTime(0, 1),
            zone = ZoneId.of("UTC"),
            timesProvider = ::sampleTimes,
            config = config,
            horizonDays = 1
        )
        val events = ramadanTriggers.map { it.event }.toSet()
        assertTrue(RamadanScheduler.RamadanEventType.IMSAK in events)
        assertTrue(RamadanScheduler.RamadanEventType.IFTAR in events)
        assertTrue(RamadanScheduler.RamadanEventType.QIYAM in events)
        assertTrue(RamadanScheduler.RamadanEventType.IFTAR_DUA in events)
    }

    @Test
    fun `eid takbeer triggers automatically on eid fitr and eid adha dates`() {
        val eidFitrDay = LocalDate.from(HijrahChronology.INSTANCE.date(1447, 10, 1))
        val eidAdhaDay = LocalDate.from(HijrahChronology.INSTANCE.date(1447, 12, 10))
        val regularDay = LocalDate.from(HijrahChronology.INSTANCE.date(1447, 5, 10))

        val fitrTriggers = EidTakbeerCalculator.computeTriggers(
            today = eidFitrDay,
            now = eidFitrDay.atTime(0, 1),
            zone = ZoneId.of("UTC"),
            hijriOffset = 0,
            fitrEnabled = true,
            adhaEnabled = true,
            adhaFrequency = EidAdhaTakbeerFrequency.AFTER_EACH_PRAYER,
            timesProvider = ::sampleTimes,
            horizonDays = 1
        )
        assertTrue(fitrTriggers.isNotEmpty())
        assertTrue(fitrTriggers.all { !it.isAdha })

        val adhaTriggers = EidTakbeerCalculator.computeTriggers(
            today = eidAdhaDay,
            now = eidAdhaDay.atTime(0, 1),
            zone = ZoneId.of("UTC"),
            hijriOffset = 0,
            fitrEnabled = true,
            adhaEnabled = true,
            adhaFrequency = EidAdhaTakbeerFrequency.AFTER_EACH_PRAYER,
            timesProvider = ::sampleTimes,
            horizonDays = 1
        )
        assertTrue(adhaTriggers.isNotEmpty())
        assertTrue(adhaTriggers.all { it.isAdha })

        val regularTriggers = EidTakbeerCalculator.computeTriggers(
            today = regularDay,
            now = regularDay.atTime(0, 1),
            zone = ZoneId.of("UTC"),
            hijriOffset = 0,
            fitrEnabled = true,
            adhaEnabled = true,
            adhaFrequency = EidAdhaTakbeerFrequency.AFTER_EACH_PRAYER,
            timesProvider = ::sampleTimes,
            horizonDays = 1
        )
        assertTrue(regularTriggers.isEmpty())
    }

    @Test
    fun `occasion transitions from ramadan to eid fitr automatically`() {
        val lastRamadan = LocalDate.from(HijrahChronology.INSTANCE.date(1447, 9, 29))
        val eidFitr1 = lastRamadan.plusDays(1)
        val hijriEid = HijrahChronology.INSTANCE.date(eidFitr1)
        assertEquals(Occasion.RAMADAN, OccasionEngine.detect(lastRamadan, hijriOffset = 0).primaryOccasion)
        val nextDayState = OccasionEngine.detect(eidFitr1, hijriOffset = 0)
        // Depending on whether 1447 Ramadan is 29 or 30 days, either day+1 or day+2 is 1 Shawwal.
        val firstShawwal = if (hijriEid.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) == 10) {
            eidFitr1
        } else {
            eidFitr1.plusDays(1)
        }
        val shawwalOccasion = OccasionEngine.detect(firstShawwal, hijriOffset = 0)
        assertEquals(Occasion.EID_FITR, shawwalOccasion.primaryOccasion)
        assertTrue(nextDayState.primaryOccasion == Occasion.RAMADAN || nextDayState.primaryOccasion == Occasion.EID_FITR)
    }

    @Test
    fun `settings UI cleanup navigation and cannon asset static audit`() {
        val root = File("").absoluteFile.let { dir ->
            if (File(dir, "app/src/main").exists()) dir else dir.parentFile
        }
        val settingsScreen = File(root, "app/src/main/java/com/logicart/sakinah/feature/settings/SettingsScreen.kt").readText()
        assertFalse(settingsScreen.contains("settings_ramadan_item"))
        assertFalse(settingsScreen.contains("settings_imsakiyya_item"))
        assertFalse(settingsScreen.contains("settings_seasonal_"))
        assertTrue(settingsScreen.contains("settings_voluntary_fasting_item"))

        val navHost = File(root, "app/src/main/java/com/logicart/sakinah/navigation/SakinahNavHost.kt").readText()
        assertFalse(navHost.contains("ROUTE_RAMADAN_SETTINGS"))
        assertTrue(navHost.contains("ROUTE_RAMADAN_IMSAKIYYA"))
        assertTrue(navHost.contains("ROUTE_VOLUNTARY_FASTING"))

        assertFalse(File(root, "app/src/main/java/com/logicart/sakinah/feature/settings/RamadanSettingsScreen.kt").exists())
        assertFalse(File(root, "app/src/main/java/com/logicart/sakinah/feature/settings/RamadanSettingsViewModel.kt").exists())

        val cannonInApk = File(root, "app/src/main/assets/audio/iftar_cannon.mp3")
        assertFalse("iftar_cannon.mp3 should be migrated out of APK assets", cannonInApk.exists())
        val cannonPackZip = File(root, "packs/iftar_cannon.zip")
        assertTrue("packs/iftar_cannon.zip must exist", cannonPackZip.exists())
        assertTrue("packs/iftar_cannon.zip must be non-empty", cannonPackZip.length() > 100_000L)

        val enKeys = Regex("<string name=\"([^\"]+)\"").findAll(File(root, "app/src/main/res/values/strings.xml").readText()).map { it.groupValues[1] }.toSet()
        val arKeys = Regex("<string name=\"([^\"]+)\"").findAll(File(root, "app/src/main/res/values-ar/strings.xml").readText()).map { it.groupValues[1] }.toSet()
        assertEquals("EN/AR strings must stay 1:1", enKeys, arKeys)
    }
}
