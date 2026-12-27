package com.logicart.sakinah

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.SalawatRandomScheduler
import com.logicart.sakinah.core.utils.AllahName
import kotlinx.coroutines.flow.first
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
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase29Tests {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `salawat dynamic before-fajr-30 window handles before, inside, near-end, after, and tomorrow shift`() {
        val zone = ZoneId.of("UTC")
        val day = LocalDate.of(2026, 5, 10)
        val todayStart = LocalTime.of(4, 15)    // e.g. Fajr 04:45 - 30m
        val tomorrowStart = LocalTime.of(4, 13) // e.g. next Fajr 04:43 - 30m
        val endHour = 22

        val beforeStart = day.atTime(3, 40).atZone(zone).toInstant().toEpochMilli()
        assertEquals(
            day.atTime(4, 15).atZone(zone).toInstant().toEpochMilli(),
            SalawatRandomScheduler.findNextTriggerMillisForWindow(
                nowMillis = beforeStart,
                zone = zone,
                intervalMinutes = 15,
                todayStart = todayStart,
                tomorrowStart = tomorrowStart,
                endHour = endHour
            )
        )

        val insideWindow = day.atTime(12, 5).atZone(zone).toInstant().toEpochMilli()
        assertEquals(
            day.atTime(12, 20).atZone(zone).toInstant().toEpochMilli(),
            SalawatRandomScheduler.findNextTriggerMillisForWindow(
                nowMillis = insideWindow,
                zone = zone,
                intervalMinutes = 15,
                todayStart = todayStart,
                tomorrowStart = tomorrowStart,
                endHour = endHour
            )
        )

        val nearEnd = day.atTime(21, 50).atZone(zone).toInstant().toEpochMilli()
        assertEquals(
            day.plusDays(1).atTime(4, 13).atZone(zone).toInstant().toEpochMilli(),
            SalawatRandomScheduler.findNextTriggerMillisForWindow(
                nowMillis = nearEnd,
                zone = zone,
                intervalMinutes = 20,
                todayStart = todayStart,
                tomorrowStart = tomorrowStart,
                endHour = endHour
            )
        )

        val afterEnd = day.atTime(22, 30).atZone(zone).toInstant().toEpochMilli()
        assertEquals(
            day.plusDays(1).atTime(4, 13).atZone(zone).toInstant().toEpochMilli(),
            SalawatRandomScheduler.findNextTriggerMillisForWindow(
                nowMillis = afterEnd,
                zone = zone,
                intervalMinutes = 10,
                todayStart = todayStart,
                tomorrowStart = tomorrowStart,
                endHour = endHour
            )
        )
    }

    @Test
    fun `salawat start mode defaults to before fajr 30 and round-trips presets`() = runTest {
        val ds = PreferenceDataStoreFactory.create { tempFolder.newFile("phase29_prefs.preferences_pb") }
        val repo = SettingsRepository(ds)

        assertEquals(SettingsRepository.SALAWAT_MODE_BEFORE_FAJR_30, repo.getSalawatStartMode())
        assertEquals(SettingsRepository.SALAWAT_MODE_BEFORE_FAJR_30, repo.salawatStartMode.first())

        repo.setSalawatSchedule(SettingsRepository.SALAWAT_MODE_FIXED, 8, 22)
        assertEquals(SettingsRepository.SALAWAT_MODE_FIXED, repo.getSalawatStartMode())
        assertEquals(8 to 22, repo.getSalawatHours())

        repo.setSalawatSchedule(SettingsRepository.SALAWAT_MODE_BEFORE_FAJR_30, 6, 22)
        assertEquals(SettingsRepository.SALAWAT_MODE_BEFORE_FAJR_30, repo.getSalawatStartMode())
        assertEquals(6 to 22, repo.getSalawatHours())

        repo.setSalawatHours(9, 23)
        assertEquals(SettingsRepository.SALAWAT_MODE_FIXED, repo.getSalawatStartMode())
        assertEquals(9 to 23, repo.getSalawatHours())
    }

    @Test
    fun `all 99 names of allah include non-blank arabic and english descriptions`() {
        val raw = File("src/main/assets/names_of_allah/99_names.json").readText()
        val names = Json { ignoreUnknownKeys = true }.decodeFromString<List<AllahName>>(raw)
        assertEquals(99, names.size)
        names.forEach { n ->
            assertTrue("Blank arabic for #${n.number}", n.arabic.isNotBlank())
            assertTrue("Blank transliteration for #${n.number}", n.transliteration.isNotBlank())
            assertTrue("Blank meaning_ar for #${n.number}", n.meaning_ar.isNotBlank())
            assertTrue("Blank meaning_en for #${n.number}", n.meaning_en.isNotBlank())
            assertTrue("Blank descriptionAr for #${n.number}", n.descriptionAr.isNotBlank())
            assertTrue("Blank descriptionEn for #${n.number}", n.descriptionEn.isNotBlank())
        }
    }

    @Test
    fun `quran vertical direction label is shortened and free of forbidden names`() {
        val regex = Regex("""<string name="quran_direction_vertical">(.*?)</string>""")
        val enValue = regex.find(File("src/main/res/values/strings.xml").readText())?.groupValues?.get(1).orEmpty()
        val arValue = regex.find(File("src/main/res/values-ar/strings.xml").readText())?.groupValues?.get(1).orEmpty()

        assertEquals("Continuous Vertical", enValue)
        assertEquals("عمودي متصل", arValue)
        listOf(enValue, arValue).forEach { value ->
            assertFalse("Unexpected Shamarly mention: $value", value.contains("Shamarly", ignoreCase = true))
            assertFalse("Unexpected Arabic Shamarly mention: $value", value.contains("شمرلي"))
            assertFalse("Unexpected Mushaf mention: $value", value.contains("Mushaf", ignoreCase = true))
            assertFalse("Unexpected Arabic Mushaf mention: $value", value.contains("المصحف"))
        }
    }
}
