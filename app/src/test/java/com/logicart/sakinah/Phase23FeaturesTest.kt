package com.logicart.sakinah

import android.media.AudioManager
import com.logicart.sakinah.core.audio.AdhanAudioPolicy
import com.logicart.sakinah.core.audio.AdhanMediaChoice
import com.logicart.sakinah.core.audio.MuezzinRegistry
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.notifications.FridayScheduler
import com.logicart.sakinah.core.notifications.PrayerAlarmScheduler
import com.logicart.sakinah.core.prayer.PrayerDisplayFormatter
import com.logicart.sakinah.core.prayer.PrayerLabelSet
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.prayer.PrayerTimesData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class Phase23FeaturesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `call detection treats in-call and VoIP communication modes as active calls only`() {
        assertTrue(AdhanAudioPolicy.isCallActive(AudioManager.MODE_IN_CALL))
        assertTrue(AdhanAudioPolicy.isCallActive(AudioManager.MODE_IN_COMMUNICATION))
        assertFalse(AdhanAudioPolicy.isCallActive(AudioManager.MODE_NORMAL))
        assertFalse(AdhanAudioPolicy.isCallActive(AudioManager.MODE_RINGTONE))
    }

    @Test
    fun `custom adhan resolves readable file or cleanly falls back to Tobar`() {
        val customFile = tempFolder.newFile("my_adhan.mp3").apply {
            writeBytes(ByteArray(128) { 1 })
        }
        val validChoice = AdhanAudioPolicy.resolveAdhanMediaChoice(
            source = PerPrayerSettings.SOURCE_CUSTOM,
            customFilePath = customFile.absolutePath,
            muezzinId = "yasser"
        )
        assertTrue(validChoice is AdhanMediaChoice.CustomFile)
        assertEquals(customFile.absolutePath, (validChoice as AdhanMediaChoice.CustomFile).file.absolutePath)

        val missingChoice = AdhanAudioPolicy.resolveAdhanMediaChoice(
            source = PerPrayerSettings.SOURCE_CUSTOM,
            customFilePath = "${tempFolder.root.absolutePath}/missing_adhan.mp3",
            muezzinId = "yasser"
        )
        assertTrue(missingChoice is AdhanMediaChoice.BundledMuezzin)
        val fallback = missingChoice as AdhanMediaChoice.BundledMuezzin
        assertEquals(MuezzinRegistry.TOBAR, fallback.muezzin)
        assertTrue(fallback.fallbackUsed)

        val bundledChoice = AdhanAudioPolicy.resolveAdhanMediaChoice(
            source = PerPrayerSettings.SOURCE_BUNDLED,
            customFilePath = null,
            muezzinId = "minshawi"
        ) as AdhanMediaChoice.BundledMuezzin
        assertEquals(MuezzinRegistry.MINSHAWI, bundledChoice.muezzin)
        assertFalse(bundledChoice.fallbackUsed)
    }

    @Test
    fun `iqamah computation and request codes do not collide with prayer or post-dua codes`() {
        val asr = LocalDateTime.of(2026, 4, 15, 15, 25)
        assertEquals(LocalDateTime.of(2026, 4, 15, 15, 35), PrayerAlarmScheduler.computeIqamahTime(asr, 10))
        assertEquals(LocalDateTime.of(2026, 4, 15, 15, 26), PrayerAlarmScheduler.computeIqamahTime(asr, 0))
        assertEquals(LocalDateTime.of(2026, 4, 15, 15, 55), PrayerAlarmScheduler.computeIqamahTime(asr, 99))

        val seenCodes = mutableSetOf<Int>()
        PerPrayerSettings.CONFIGURABLE_PRAYERS.forEach { prayer ->
            for (day in 0 until PrayerAlarmScheduler.HORIZON_DAYS) {
                val iqamahCode = PrayerAlarmScheduler.iqamahRequestCode(day, prayer)
                val duaCode = PrayerAlarmScheduler.postPrayerDuaRequestCode(day, prayer)
                assertTrue("Duplicate code $iqamahCode", seenCodes.add(iqamahCode))
                assertTrue("Duplicate code $duaCode", seenCodes.add(duaCode))
            }
        }
    }

    @Test
    fun `ongoing prayers notification swaps Dhuhr for Jumuah on Friday and formats next countdown`() {
        val labels = PrayerLabelSet(
            fajr = "Fajr",
            dhuhr = "Dhuhr",
            jumuah = "Jumu'ah",
            asr = "Asr",
            maghrib = "Maghrib",
            isha = "Isha"
        )
        val friday = LocalDate.of(2026, 4, 17) // Friday
        val saturday = friday.plusDays(1)
        assertEquals(DayOfWeek.FRIDAY, friday.dayOfWeek)

        val fridayTimes = PrayerTimesData(
            date = friday,
            fajr = friday.atTime(4, 10),
            sunrise = friday.atTime(5, 35),
            dhuhr = friday.atTime(12, 0),
            asr = friday.atTime(15, 30),
            maghrib = friday.atTime(18, 25),
            isha = friday.atTime(19, 45)
        )
        val saturdayTimes = PrayerTimesData(
            date = saturday,
            fajr = saturday.atTime(4, 9),
            sunrise = saturday.atTime(5, 34),
            dhuhr = saturday.atTime(12, 0),
            asr = saturday.atTime(15, 30),
            maghrib = saturday.atTime(18, 26),
            isha = saturday.atTime(19, 46)
        )

        val zone = ZoneId.of("UTC")
        val beforeJumuah = PrayerDisplayFormatter.resolveSchedule(
            now = friday.atTime(10, 30),
            zone = zone,
            todayTimes = fridayTimes,
            tomorrowTimes = saturdayTimes,
            hijriOffset = 0,
            labels = labels,
            isArabic = false,
            nextLabelPrefix = "Next"
        )

        assertEquals(PrayerName.DHUHR, beforeJumuah.nextPrayer)
        assertEquals("Jumu'ah", beforeJumuah.nextPrayerLabel)
        assertEquals("01:30:00", beforeJumuah.countdownText)
        assertEquals("Next: Jumu'ah • 12:00 PM", beforeJumuah.heroSingleLine)
        assertTrue(beforeJumuah.prayers.any { it.prayer == PrayerName.DHUHR && it.label == "Jumu'ah" && it.isNext })
        assertFalse(beforeJumuah.prayers.any { it.label == "Dhuhr" })

        val afterIsha = PrayerDisplayFormatter.resolveSchedule(
            now = friday.atTime(22, 9),
            zone = zone,
            todayTimes = fridayTimes,
            tomorrowTimes = saturdayTimes,
            hijriOffset = 0,
            labels = labels,
            isArabic = false,
            nextLabelPrefix = "Next"
        )
        assertEquals(PrayerName.FAJR, afterIsha.nextPrayer)
        assertEquals("Fajr", afterIsha.nextPrayerLabel)
        assertEquals("06:00:00", afterIsha.countdownText)
        assertEquals("Next: Fajr • 4:09 AM", afterIsha.heroSingleLine)
    }

    @Test
    fun `friday scheduler finds upcoming Fridays and computes adhan and khutbah DND windows`() {
        val wednesday = LocalDate.of(2026, 4, 15)
        val fridays = FridayScheduler.nextFridays(wednesday, horizonDays = 14)
        assertEquals(listOf(LocalDate.of(2026, 4, 17), LocalDate.of(2026, 4, 24)), fridays)

        val dhuhr = LocalDateTime.of(2026, 4, 17, 12, 0)
        assertEquals(LocalDateTime.of(2026, 4, 17, 11, 30), FridayScheduler.computeBeforeDhuhr(dhuhr, 30))
        assertEquals(LocalDateTime.of(2026, 4, 17, 11, 50), FridayScheduler.computeBeforeDhuhr(dhuhr, 10))

        val (dndStart, dndEnd) = FridayScheduler.computeKhutbahWindow(
            dhuhrTime = dhuhr,
            startOffsetMinutes = 5,
            durationMinutes = 35
        )
        assertEquals(LocalDateTime.of(2026, 4, 17, 12, 5), dndStart)
        assertEquals(LocalDateTime.of(2026, 4, 17, 12, 40), dndEnd)

        val fridayCodes = (0 until 3).flatMap { idx ->
            listOf(
                FridayScheduler.kahfRequestCode(idx),
                FridayScheduler.firstAdhanRequestCode(idx),
                FridayScheduler.secondAdhanRequestCode(idx),
                FridayScheduler.khutbahStartRequestCode(idx)
            )
        }
        assertEquals(fridayCodes.size, fridayCodes.distinct().size)
    }
}
