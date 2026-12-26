package com.logicart.sakinah

import android.content.Context
import android.location.Location
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.UserLocation
import com.logicart.sakinah.core.location.CitiesLoader
import com.logicart.sakinah.core.location.LocationProvider
import com.logicart.sakinah.core.notifications.NotificationChannels
import com.logicart.sakinah.core.notifications.PrePrayerContentLoader
import com.logicart.sakinah.core.notifications.PreparationReminderScheduler
import com.logicart.sakinah.core.notifications.SalawatRandomScheduler
import com.logicart.sakinah.core.prayer.PrayerTimesData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase26FeaturesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `location staleness respects 24h threshold`() {
        val now = 1_760_000_000_000L
        assertTrue(LocationProvider.isLocationStale(0L, nowMs = now))
        assertTrue(LocationProvider.isLocationStale(now - (25L * 60L * 60L * 1000L), nowMs = now))
        assertFalse(LocationProvider.isLocationStale(now - (12L * 60L * 60L * 1000L), nowMs = now))
        assertFalse(LocationProvider.isLocationStale(now, nowMs = now))
    }

    @Test
    fun `pickBestLocation prefers newer and more accurate fixes`() {
        val baseTime = 1_760_000_000_000L
        val staleAccurate = Location("gps").apply {
            latitude = 30.0
            longitude = 31.0
            accuracy = 5f
            time = baseTime - (10L * 60L * 1000L)
        }
        val freshCoarse = Location("network").apply {
            latitude = 30.04
            longitude = 31.23
            accuracy = 50f
            time = baseTime
        }
        val freshAccurate = Location("gps").apply {
            latitude = 30.0444
            longitude = 31.2357
            accuracy = 8f
            time = baseTime + 15_000L
        }

        val bestNewer = LocationProvider.pickBestLocation(listOf(staleAccurate, freshCoarse))
        assertEquals("network", bestNewer?.provider)

        val bestAccurate = LocationProvider.pickBestLocation(listOf(freshCoarse, freshAccurate, staleAccurate))
        assertEquals(30.0444, bestAccurate?.latitude ?: 0.0, 0.0001)
        assertNull(LocationProvider.pickBestLocation(emptyList()))
    }

    @Test
    fun `nearest city resolution uses 0_25 degree tolerance`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(0.25, CitiesLoader.DEFAULT_TOLERANCE_DEGREES, 0.0001)

        // Pick a city isolated from neighbors by > 0.6 degrees so boundary behavior is deterministic
        val all = CitiesLoader.loadAll(context)
        val isolated = all.first { candidate ->
            all.none { other ->
                other.id != candidate.id &&
                    kotlin.math.abs(other.lat - candidate.lat) < 0.6 &&
                    kotlin.math.abs(other.lng - candidate.lng) < 0.6
            }
        }

        // Inside 0.25° tolerance (~0.20° offset) must match the isolated city
        val inside = CitiesLoader.resolveNearestCity(context, isolated.lat + 0.20, isolated.lng)
        assertNotNull(inside)
        assertEquals(isolated.name_en, inside?.name_en)

        // Outside 0.25° tolerance (0.28° offset) must return null (custom location fallback)
        val outside = CitiesLoader.resolveNearestCity(context, isolated.lat + 0.28, isolated.lng)
        assertNull(outside)
    }

    @Test
    fun `preparation reminder scheduler computes per prayer and qiyam triggers across 7 days`() {
        val today = LocalDate.of(2026, 12, 26)
        val now = today.atTime(1, 0)
        val zone = ZoneId.of("UTC")
        val config = PreparationReminderScheduler.PrepConfig(
            enabled = true,
            fajr = true,
            dhuhr = true,
            asr = false,
            maghrib = true,
            isha = true,
            qiyam = true,
            leadMinutes = 15,
            qiyamLeadMinutes = 40,
            leadMinutesByPrayer = mapOf(
                PreparationReminderScheduler.PrepPrayer.FAJR to 20,
                PreparationReminderScheduler.PrepPrayer.DHUHR to 10,
                PreparationReminderScheduler.PrepPrayer.MAGHRIB to 15,
                PreparationReminderScheduler.PrepPrayer.ISHA to 25,
                PreparationReminderScheduler.PrepPrayer.QIYAM to 45
            )
        )

        val triggers = PreparationReminderScheduler.computeTriggers(
            today = today,
            now = now,
            zone = zone,
            timesProvider = { d ->
                PrayerTimesData(
                    date = d,
                    fajr = d.atTime(5, 0),
                    sunrise = d.atTime(6, 30),
                    dhuhr = d.atTime(12, 0),
                    asr = d.atTime(15, 15),
                    maghrib = d.atTime(17, 30),
                    isha = d.atTime(19, 0)
                )
            },
            config = config,
            horizonDays = 7
        )

        // 5 enabled (FAJR, DHUHR, MAGHRIB, ISHA, QIYAM) * 7 days = 35
        assertEquals(35, triggers.size)
        // Unique request codes
        assertEquals(triggers.size, triggers.map { it.requestCode }.toSet().size)
        // Per-prayer custom leads respected
        val day0Fajr = triggers.first {
            it.dayOffset == 0 && it.prayer == PreparationReminderScheduler.PrepPrayer.FAJR
        }
        assertEquals(20, day0Fajr.minutesBefore)
        val day0Dhuhr = triggers.first {
            it.dayOffset == 0 && it.prayer == PreparationReminderScheduler.PrepPrayer.DHUHR
        }
        assertEquals(10, day0Dhuhr.minutesBefore)
        val day0Qiyam = triggers.first {
            it.dayOffset == 0 && it.prayer == PreparationReminderScheduler.PrepPrayer.QIYAM
        }
        assertEquals(45, day0Qiyam.minutesBefore)
    }

    @Test
    fun `salawat next trigger respects active window and wraps to next day`() {
        val zone = ZoneId.of("UTC")
        val insideMs = LocalDateTime.of(2026, 12, 26, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val nextInside = SalawatRandomScheduler.findNextTriggerMillis(
            nowMillis = insideMs,
            zone = zone,
            intervalMinutes = 30,
            startHour = 8,
            endHour = 22
        )
        assertEquals(insideMs + 30L * 60_000L, nextInside)

        val pastEndMs = LocalDateTime.of(2026, 12, 26, 22, 15).atZone(zone).toInstant().toEpochMilli()
        val wrapped = SalawatRandomScheduler.findNextTriggerMillis(
            nowMillis = pastEndMs,
            zone = zone,
            intervalMinutes = 30,
            startHour = 8,
            endHour = 22
        )
        val expectedNextMorning = LocalDateTime.of(2026, 12, 27, 8, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expectedNextMorning, wrapped)
    }

    @Test
    fun `pre prayer content json parses all 7 entries with authentic references`() {
        val raw = File("src/main/assets/pre_prayer/content.json").readText()
        val entries = PrePrayerContentLoader.parseJson(raw)
        val expectedKeys = listOf("fajr", "dhuhr", "jumuah", "asr", "maghrib", "isha", "qiyam")
        expectedKeys.forEach { key ->
            val entry = entries[key]
            assertNotNull("Missing content entry: $key", entry)
            assertTrue("Empty verse for $key", !entry!!.verseText.isBlank())
            assertTrue("Empty hadith for $key", !entry.hadithText.isBlank())
            assertTrue("Empty istighfar ref for $key", !entry.istighfarHadithRef.isBlank())
            assertTrue("Missing dhikr targets for $key", entry.dhikrTargets.containsAll(listOf(20, 33, 100)))
        }
        assertTrue(entries["fajr"]!!.verseRef.contains("الأعراف"))
        assertTrue(entries["fajr"]!!.istighfarHadithText.contains("مِائَةَ مَرَّةٍ"))
        assertTrue(entries["fajr"]!!.istighfarHadithRef.contains("النسائي"))
        assertEquals("pre_prayer_fullscreen", NotificationChannels.CHANNEL_PRE_PRAYER_FULLSCREEN)
        assertEquals("jumuah", PrePrayerContentLoader.keyFor("DHUHR", isFriday = true))
        assertEquals("dhuhr", PrePrayerContentLoader.keyFor("DHUHR", isFriday = false))
        assertEquals("JUMUAH", PrePrayerContentLoader.previousPrayerName("ASR", isFriday = true))
        assertEquals(1L to 25L, PrePrayerContentLoader.formatCountdown((85L * 60_000L) + 5_000L))
        assertEquals(0L to 0L, PrePrayerContentLoader.formatCountdown(-100L))
    }

    @Test
    fun `location provider fast fallback returns null safely without permission`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val provider = LocationProvider(context)
        assertFalse(provider.hasPermission())
        assertNull(provider.getLastKnownLocationFast())
    }

    @Test
    fun `settings repository persists location timestamp, istighfar daily count, and diagnostics`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tempFolder.newFile("phase26_prefs.preferences_pb") }
        )
        val repo = SettingsRepository(dataStore)

        val loc = UserLocation(30.0444, 31.2357, "القاهرة، مصر")
        repo.setUserLocation(loc, timestampMs = 1_760_000_123_000L)
        assertEquals(1_760_000_123_000L, repo.getLastLocationTimestamp())

        assertEquals(0, repo.getIstighfarDailyCount())
        assertEquals(1, repo.incrementIstighfarDailyCount())
        assertEquals(2, repo.incrementIstighfarDailyCount())
        assertEquals(2, repo.istighfarDailyCount.first())

        repo.recordPrepTrigger("FAJR", 1_760_000_200_000L)
        val (prepPrayer, prepMs) = repo.getLastPrepTriggerInfo()
        assertEquals("FAJR", prepPrayer)
        assertEquals(1_760_000_200_000L, prepMs)

        repo.recordSalawatTrigger(1_760_000_300_000L)
        assertEquals(1_760_000_300_000L, repo.lastSalawatTriggerMs.first())

        repo.recordAlarmError("Sample FGS error")
        assertEquals("Sample FGS error", repo.lastAlarmError.first())
    }
}
