package com.logicart.sakinah

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.audio.QuranRandomRepository
import com.logicart.sakinah.core.audio.RadioAssetScanner
import com.logicart.sakinah.core.data.prefs.EidAdhaTakbeerFrequency
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.VoluntaryFastType
import com.logicart.sakinah.core.fasting.VoluntaryFastingEngine
import com.logicart.sakinah.core.notifications.EidTakbeerCalculator
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.core.notifications.QuranRandomScheduler
import com.logicart.sakinah.core.notifications.RamadanScheduler
import com.logicart.sakinah.core.notifications.VoluntaryFastingScheduler
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.ruqyah.RuqyahTextLoader
import com.logicart.sakinah.core.utils.IslamicDateHelper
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase24FeaturesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sampleTimes(date: LocalDate): PrayerTimesData = PrayerTimesData(
        date = date,
        fajr = date.atTime(4, 30),
        sunrise = date.atTime(6, 0),
        dhuhr = date.atTime(12, 0),
        asr = date.atTime(15, 30),
        maghrib = date.atTime(18, 0),
        isha = date.atTime(19, 30)
    )

    private fun findGregorianForHijri(year: Int, month: Int, day: Int): LocalDate {
        val hijrah = HijrahDate.of(year, month, day)
        return LocalDate.from(hijrah)
    }

    @Test
    fun `dnd merge extends end time when overlapping windows exist`() {
        val now = 1_000_000L
        val existingEnd = now + 40 * 60_000L

        val extended = FocusModeHelper.resolveDndMerge(
            nowEpochMs = now,
            currentManagedEndEpochMs = existingEnd,
            requestedDurationMinutes = 60,
            isAppDndActive = true,
            isSystemDndActive = true
        )
        assertEquals(now + 60 * 60_000L, extended.mergedEndEpochMs)
        assertFalse(extended.shouldActivateSystemDnd)
        assertTrue(extended.wasExtended)

        val keptLongerExisting = FocusModeHelper.resolveDndMerge(
            nowEpochMs = now,
            currentManagedEndEpochMs = now + 90 * 60_000L,
            requestedDurationMinutes = 30,
            isAppDndActive = true,
            isSystemDndActive = false
        )
        assertEquals(now + 90 * 60_000L, keptLongerExisting.mergedEndEpochMs)
        assertTrue(keptLongerExisting.shouldActivateSystemDnd)
        assertTrue(keptLongerExisting.wasExtended)
    }

    @Test
    fun `eid takbeer detects periods, all adha frequencies, and shifts away from adhan`() {
        val lastRamadanLen = IslamicDateHelper.hijriDateFor(findGregorianForHijri(1447, 9, 1), 0).lengthOfMonth()
        val waqfah = findGregorianForHijri(1447, 9, lastRamadanLen)
        val shawwal1 = findGregorianForHijri(1447, 10, 1)
        val shawwal3 = findGregorianForHijri(1447, 10, 3)
        val shawwal4 = findGregorianForHijri(1447, 10, 4)

        assertTrue(EidTakbeerCalculator.isEidFitrTakbeerPeriod(waqfah, 0))
        assertTrue(EidTakbeerCalculator.isEidFitrTakbeerPeriod(shawwal1, 0))
        assertTrue(EidTakbeerCalculator.isEidFitrTakbeerPeriod(shawwal3, 0))
        assertFalse(EidTakbeerCalculator.isEidFitrTakbeerPeriod(shawwal4, 0))

        val dhulHijjah1 = findGregorianForHijri(1447, 12, 1)
        val dhulHijjah9 = findGregorianForHijri(1447, 12, 9)
        val dhulHijjah13 = findGregorianForHijri(1447, 12, 13)
        val dhulHijjah14 = findGregorianForHijri(1447, 12, 14)

        assertTrue(EidTakbeerCalculator.isEidAdhaTakbeerPeriod(dhulHijjah1, 0))
        assertTrue(EidTakbeerCalculator.isEidAdhaTakbeerPeriod(dhulHijjah9, 0))
        assertTrue(EidTakbeerCalculator.isEidAdhaTakbeerPeriod(dhulHijjah13, 0))
        assertFalse(EidTakbeerCalculator.isEidAdhaTakbeerPeriod(dhulHijjah14, 0))

        val times = sampleTimes(dhulHijjah9)
        // Colliding 12:00 candidate with Dhuhr (12:00) must shift >= 6 min
        val shifted = EidTakbeerCalculator.shiftAwayFromPrayers(dhulHijjah9.atTime(12, 0), times)
        assertTrue(abs(ChronoUnit.MINUTES.between(shifted, times.dhuhr)) >= EidTakbeerCalculator.MIN_ADHAN_GAP_MINUTES)

        val everyPrayer = EidTakbeerCalculator.computeDayCandidates(
            date = dhulHijjah9,
            hijriOffset = 0,
            times = times,
            fitrEnabled = false,
            adhaEnabled = true,
            adhaFrequency = EidAdhaTakbeerFrequency.AFTER_EACH_PRAYER
        )
        assertEquals(5, everyPrayer.size)

        val every2Hours = EidTakbeerCalculator.computeDayCandidates(
            date = dhulHijjah9,
            hijriOffset = 0,
            times = times,
            fitrEnabled = false,
            adhaEnabled = true,
            adhaFrequency = EidAdhaTakbeerFrequency.EVERY_2_HOURS
        )
        assertEquals(7, every2Hours.size)
        every2Hours.forEach { (_, t) ->
            listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha).forEach { p ->
                assertTrue(abs(ChronoUnit.MINUTES.between(t, p)) >= EidTakbeerCalculator.MIN_ADHAN_GAP_MINUTES)
            }
        }

        val onceDaily = EidTakbeerCalculator.computeDayCandidates(
            date = dhulHijjah9,
            hijriOffset = 0,
            times = times,
            fitrEnabled = false,
            adhaEnabled = true,
            adhaFrequency = EidAdhaTakbeerFrequency.ONCE_DAILY
        )
        assertEquals(1, onceDaily.size)
    }

    @Test
    fun `voluntary fasting excludes ramadan and eid forbidden days and matches all 7 types`() {
        val ramadanDay = findGregorianForHijri(1447, 9, 15)
        val allTypes = VoluntaryFastType.entries.toSet()
        assertTrue(VoluntaryFastingEngine.matchingFastTypes(ramadanDay, 0, allTypes).isEmpty())

        val eidFitrDay1 = findGregorianForHijri(1447, 10, 1)
        assertTrue(VoluntaryFastingEngine.isForbiddenFastingDay(eidFitrDay1, 0))
        assertTrue(VoluntaryFastingEngine.matchingFastTypes(eidFitrDay1, 0, allTypes).isEmpty())

        (10..13).forEach { d ->
            val eidAdhaDay = findGregorianForHijri(1447, 12, d)
            assertTrue(VoluntaryFastingEngine.isForbiddenFastingDay(eidAdhaDay, 0))
            assertTrue(VoluntaryFastingEngine.matchingFastTypes(eidAdhaDay, 0, allTypes).isEmpty())
        }

        val shawwal2 = findGregorianForHijri(1447, 10, 2)
        assertTrue(VoluntaryFastingEngine.matchesType(shawwal2, 0, VoluntaryFastType.SHAWWAL_SIX))

        val ashura = findGregorianForHijri(1448, 1, 10)
        assertTrue(VoluntaryFastingEngine.matchesType(ashura, 0, VoluntaryFastType.TASUA_ASHURA))

        val arafah = findGregorianForHijri(1447, 12, 9)
        assertTrue(VoluntaryFastingEngine.matchesType(arafah, 0, VoluntaryFastType.ARAFAH))
        assertTrue(VoluntaryFastingEngine.matchesType(arafah, 0, VoluntaryFastType.DHUL_HIJJAH_NINE))

        val whiteDay14 = findGregorianForHijri(1447, 10, 14)
        assertTrue(VoluntaryFastingEngine.matchesType(whiteDay14, 0, VoluntaryFastType.WHITE_DAYS))

        // Monday / Thursday test in Shawwal
        var probe = shawwal2
        while (probe.dayOfWeek != DayOfWeek.MONDAY) probe = probe.plusDays(1)
        assertTrue(VoluntaryFastingEngine.matchesType(probe, 0, VoluntaryFastType.MONDAY_THURSDAY))

        // Dawud alternating days (outside Ramadan & Eid)
        val shawwal5 = findGregorianForHijri(1447, 10, 5)
        val d1 = VoluntaryFastingEngine.matchesType(shawwal5, 0, VoluntaryFastType.DAWUD)
        val d2 = VoluntaryFastingEngine.matchesType(shawwal5.plusDays(1), 0, VoluntaryFastType.DAWUD)
        assertTrue(d1 != d2)

        // Scheduler creates evening triggers at 20:00 the night before
        val triggers = VoluntaryFastingScheduler.computeTriggers(
            now = shawwal2.atTime(10, 0),
            zone = ZoneId.of("UTC"),
            hijriOffset = 0,
            enabledTypes = setOf(VoluntaryFastType.SHAWWAL_SIX),
            reminderHour = 20,
            reminderMinute = 0,
            horizonDays = 5
        )
        assertEquals(5, triggers.size)
        val upcoming = VoluntaryFastingEngine.upcomingFastsInMonth(shawwal2, 0, allTypes)
        assertTrue(upcoming.isNotEmpty())
        assertTrue(VoluntaryFastingEngine.upcomingFastsInMonth(ramadanDay, 0, allTypes).isEmpty())
    }

    @Test
    fun `ruqyah text loader loads all 20 sections cleanly without missing ayahs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sections = RuqyahTextLoader.loadSections(context)
        assertEquals(20, sections.size)
        sections.forEach { sec ->
            assertTrue("Empty titleAr for id=${sec.id}", sec.titleAr.isNotBlank())
            assertTrue("Empty titleEn for id=${sec.id}", sec.titleEn.isNotBlank())
            assertTrue("Empty bodyAr for id=${sec.id}", sec.bodyAr.isNotBlank())
        }
    }

    @Test
    fun `radio scanner and quran random parser and scheduler behave safely`() {
        val tracks = RadioAssetScanner.parseTrackNames(
            arrayOf("01_al_fatihah-maher.mp3", "readme.txt", "02_albaqarah.MP3")
        )
        assertEquals(2, tracks.size)
        assertEquals("01 al fatihah maher", tracks[0].displayTitle)
        assertEquals("audio/radio/02_albaqarah.MP3", tracks[1].assetPath)

        val emptyJsonClips = QuranRandomRepository.parseIndexJson("invalid-json")
        assertTrue(emptyJsonClips.isEmpty())

        val validClips = QuranRandomRepository.parseIndexJson(
            """
            [
              {"file":"fatihah_1.mp3","surah":"Al-Fatihah","ayah":1,"text_ar":"بِسْمِ اللَّهِ","reciter":"Minshawi","category":"Short"},
              {"file":"ikhlas_1.mp3","surah":"Al-Ikhlas","ayah":1,"text_ar":"قُلْ هُوَ اللَّهُ أَحَدٌ","reciter":"Husary","category":"Tawheed"}
            ]
            """.trimIndent()
        )
        assertEquals(2, validClips.size)
        assertEquals(listOf("Husary", "Minshawi", "Short", "Tawheed"), QuranRandomRepository.availableFilterTags(validClips))
        assertEquals(1, QuranRandomRepository.filterClips(validClips, setOf("Tawheed")).size)
        assertNotNull(QuranRandomRepository.pickRandomClip(validClips, setOf("Minshawi"), Random(42)))
        assertNull(QuranRandomRepository.pickRandomClip(emptyList()))

        val zone = ZoneId.of("UTC")
        val beforeWindow = LocalDate.of(2026, 4, 15).atTime(6, 0).atZone(zone)
        val nextFromBefore = QuranRandomScheduler.findNextTriggerMillis(
            nowMillis = beforeWindow.toInstant().toEpochMilli(),
            zone = zone,
            intervalMinutes = 15,
            startHour = 8,
            endHour = 22
        )
        assertEquals(LocalDate.of(2026, 4, 15).atTime(8, 0).atZone(zone).toInstant().toEpochMilli(), nextFromBefore)
    }

    @Test
    fun `ramadan scheduler computes iftar dua, qiyam dnd, tawashih, and ramadan radio triggers`() {
        val ramadan1 = findGregorianForHijri(1447, 9, 1)
        val config = RamadanScheduler.RamadanScheduleConfig(
            auto = true,
            manualForce = false,
            hijriOffset = 0,
            imsakEnabled = true,
            imsakMinutesBefore = 10,
            iftarEnabled = true,
            iftarDuaEnabled = true,
            iftarCannonEnabled = true,
            maghribAdhanEnabled = false,
            fajrAdhanEnabled = false,
            qiyamEnabled = true,
            qiyamAfterIshaMinutes = 30,
            qiyamDndEnabled = true,
            qiyamDndOffsetMinutes = 45,
            tawashihFajrEnabled = true,
            tawashihMaghribEnabled = true,
            tawashihAfterAdhan = false,
            radioFajrDirect = true,
            radioMaghribDirect = true
        )
        val triggers = RamadanScheduler.computeTriggers(
            today = ramadan1,
            now = ramadan1.atTime(0, 1),
            zone = ZoneId.of("UTC"),
            timesProvider = ::sampleTimes,
            config = config,
            horizonDays = 1
        )
        val events = triggers.map { it.event }.toSet()
        assertTrue(RamadanScheduler.RamadanEventType.IFTAR_DUA in events)
        assertTrue(RamadanScheduler.RamadanEventType.QIYAM_DND_START in events)
        assertTrue(RamadanScheduler.RamadanEventType.TAWASHIH_FAJR in events)
        assertTrue(RamadanScheduler.RamadanEventType.TAWASHIH_MAGHRIB in events)
        assertTrue(RamadanScheduler.RamadanEventType.RADIO_FAJR in events)
        assertTrue(RamadanScheduler.RamadanEventType.RADIO_MAGHRIB in events)
    }

    @Test
    fun `phase 24 datastore settings round-trip accurately`() = runTest {
        val ds = PreferenceDataStoreFactory.create { tempFolder.newFile("phase24_prefs.preferences_pb") }
        val repo = SettingsRepository(ds)

        repo.setRamadanIftarDuaEnabled(false)
        repo.setRamadanQiyamDndEnabled(true)
        repo.setRamadanQiyamDndOffsetMinutes(45)
        repo.setRamadanQiyamDndDurationMinutes(90)
        repo.setRamadanTawashihFajrEnabled(true)
        repo.setEidFitrTakbeerEnabled(true)
        repo.setEidAdhaTakbeerFrequency(EidAdhaTakbeerFrequency.EVERY_2_HOURS)
        repo.setVoluntaryFastEnabled(VoluntaryFastType.ARAFAH, true)
        repo.setVoluntaryFastReminderTime(21, 15)
        repo.setRadioRamadanFajrEnabled(true)
        repo.setRadioRamadanDurationMinutes(20)
        repo.setRuqyahPlaybackSpeed(1.25f)
        repo.setRuqyahLastPositionMs(42_000L)
        repo.setQuranRandomEnabled(true)
        repo.setQuranRandomIntervalMinutes(30)
        repo.setQuranRandomFilters(setOf("Minshawi", "Short"))

        assertFalse(repo.isRamadanIftarDuaEnabled())
        assertTrue(repo.isRamadanQiyamDndEnabled())
        assertEquals(45, repo.getRamadanQiyamDndOffsetMinutes())
        assertEquals(90, repo.getRamadanQiyamDndDurationMinutes())
        assertTrue(repo.isRamadanTawashihFajrEnabled())
        assertTrue(repo.isEidFitrTakbeerEnabled())
        assertEquals(EidAdhaTakbeerFrequency.EVERY_2_HOURS, repo.getEidAdhaTakbeerFrequency())
        val fasting = repo.voluntaryFastingSettings.first()
        assertEquals(setOf(VoluntaryFastType.ARAFAH), fasting.enabledTypes)
        assertEquals(21, fasting.reminderHour)
        assertEquals(15, fasting.reminderMinute)
        val radio = repo.getRadioSettings()
        assertTrue(radio.ramadanFajrEnabled)
        assertEquals(20, radio.ramadanDurationMinutes)
        val ruqyah = repo.getRuqyahSettings()
        assertEquals(1.25f, ruqyah.playbackSpeed)
        assertEquals(42_000L, ruqyah.lastPositionMs)
        val quranRandom = repo.getQuranRandomSettings()
        assertTrue(quranRandom.enabled)
        assertEquals(30, quranRandom.intervalMinutes)
        assertEquals(setOf("Minshawi", "Short"), quranRandom.selectedFilters)
    }
}
