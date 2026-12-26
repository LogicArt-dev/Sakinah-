package com.logicart.sakinah

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.quran.AutoPageTurnLogic
import com.logicart.sakinah.core.quran.DailyWirdLogic
import com.logicart.sakinah.core.quran.DailyWirdUnit
import com.logicart.sakinah.core.quran.MemorizationProgressLogic
import com.logicart.sakinah.core.quran.NightModeHelper
import com.logicart.sakinah.core.quran.PageTurnDirection
import com.logicart.sakinah.core.quran.QuranReadingMode
import com.logicart.sakinah.feature.quran.QuranRecitationEvaluator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase25QuranModesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `daily wird progress calculates remaining, completion, and date reset`() {
        val progressPages = DailyWirdLogic.computeProgress(
            unit = DailyWirdUnit.PAGES,
            target = 4,
            pagesReadToday = 3,
            ayahsReadToday = 0
        )
        assertEquals(3, progressPages.readCount)
        assertEquals(1, progressPages.remainingCount)
        assertFalse(progressPages.isCompleted)
        assertEquals(0.75f, progressPages.progressFraction, 0.001f)

        val completedAyahs = DailyWirdLogic.computeProgress(
            unit = DailyWirdUnit.AYAHS,
            target = 20,
            pagesReadToday = 0,
            ayahsReadToday = 25
        )
        assertEquals(0, completedAyahs.remainingCount)
        assertTrue(completedAyahs.isCompleted)
        assertEquals(1.0f, completedAyahs.progressFraction, 0.001f)

        val (sameDayPages, sameDayAyahs) = DailyWirdLogic.resolveForDate(
            storedDateIso = "2026-12-26",
            todayIso = "2026-12-26",
            storedPages = setOf(1, 2),
            storedAyahs = setOf("1:1")
        )
        assertEquals(setOf(1, 2), sameDayPages)
        assertEquals(setOf("1:1"), sameDayAyahs)

        val (nextDayPages, nextDayAyahs) = DailyWirdLogic.resolveForDate(
            storedDateIso = "2026-12-25",
            todayIso = "2026-12-26",
            storedPages = setOf(1, 2),
            storedAyahs = setOf("1:1")
        )
        assertTrue(nextDayPages.isEmpty())
        assertTrue(nextDayAyahs.isEmpty())
    }

    @Test
    fun `night mode helper activates for night mode and auto night window`() {
        assertTrue(NightModeHelper.isNightOverlayActive(QuranReadingMode.NIGHT, autoAtNight = false, hourOfDay = 13))
        assertTrue(NightModeHelper.isNightOverlayActive(QuranReadingMode.NORMAL, autoAtNight = true, hourOfDay = 21))
        assertTrue(NightModeHelper.isNightOverlayActive(QuranReadingMode.NORMAL, autoAtNight = true, hourOfDay = 3))
        assertFalse(NightModeHelper.isNightOverlayActive(QuranReadingMode.NORMAL, autoAtNight = true, hourOfDay = 12))
        assertFalse(NightModeHelper.isNightOverlayActive(QuranReadingMode.NORMAL, autoAtNight = false, hourOfDay = 22))
    }

    @Test
    fun `auto page turn timing respects road mode, repeat lock, user pause, and last page`() {
        assertTrue(AutoPageTurnLogic.isAutoTurnEnabled(QuranReadingMode.ROAD, autoTurnSettingEnabled = false))
        assertEquals(20, AutoPageTurnLogic.effectiveSpeedSeconds(QuranReadingMode.ROAD, AutoPageTurnLogic.DEFAULT_SPEED_SECONDS))
        assertEquals(10, AutoPageTurnLogic.effectiveSpeedSeconds(QuranReadingMode.ROAD, 10))

        assertTrue(
            AutoPageTurnLogic.shouldAdvanceTick(
                autoTurnActive = true,
                repeatPageLock = false,
                isUserPaused = false,
                currentPageIndex = 5,
                lastPageIndex = 603
            )
        )
        assertFalse(
            AutoPageTurnLogic.shouldAdvanceTick(
                autoTurnActive = true,
                repeatPageLock = true,
                isUserPaused = false,
                currentPageIndex = 5,
                lastPageIndex = 603
            )
        )
        assertFalse(
            AutoPageTurnLogic.shouldAdvanceTick(
                autoTurnActive = true,
                repeatPageLock = false,
                isUserPaused = false,
                currentPageIndex = 603,
                lastPageIndex = 603
            )
        )

        assertEquals(5, AutoPageTurnLogic.nextPageIndex(5, 603, repeatCurrentPage = true))
        assertEquals(6, AutoPageTurnLogic.nextPageIndex(5, 603, repeatCurrentPage = false))
        assertNull(AutoPageTurnLogic.nextPageIndex(603, 603, repeatCurrentPage = false))

        assertEquals(2_000L, AutoPageTurnLogic.interactionCooldownRemainingMs(10_000L, 13_000L))
        assertEquals(0L, AutoPageTurnLogic.interactionCooldownRemainingMs(10_000L, 16_000L))
    }

    @Test
    fun `memorization key helper counts and extracts surah ayahs`() {
        val keys = setOf(
            MemorizationProgressLogic.keyFor(112, 1),
            MemorizationProgressLogic.keyFor(112, 2),
            MemorizationProgressLogic.keyFor(1, 1)
        )
        assertEquals(2, MemorizationProgressLogic.countMemorizedInSurah(keys, 112))
        assertEquals(setOf(1, 2), MemorizationProgressLogic.memorizedAyahsInSurah(keys, 112))
    }

    @Test
    fun `recitation evaluator normalizes arabic and scores exact, partial, and empty input`() {
        val expected = "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾"
        val exactSpoken = "قل هو الله احد"
        val exactResult = QuranRecitationEvaluator.evaluate(expected, exactSpoken)
        assertEquals("قل هو الله احد", exactResult.expectedNormalized)
        assertEquals(100, exactResult.scorePercent)
        assertTrue(exactResult.evaluatedWords.all { it.isMatched })
        assertTrue(exactResult.extraWords.isEmpty())

        val partialResult = QuranRecitationEvaluator.evaluate(
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            "بسم الله العزيز"
        )
        assertEquals(2, partialResult.matchedCount)
        assertEquals(4, partialResult.totalExpected)
        assertEquals(50, partialResult.scorePercent)
        assertEquals(listOf("العزيز"), partialResult.extraWords)

        val emptyResult = QuranRecitationEvaluator.evaluate("الْحَمْدُ لِلَّهِ", "")
        assertEquals(0, emptyResult.scorePercent)
        assertTrue(emptyResult.evaluatedWords.none { it.isMatched })
    }

    @Test
    fun `phase 25 quran reading preferences persist and round-trip cleanly`() = runTest {
        val ds = PreferenceDataStoreFactory.create { tempFolder.newFile("phase25_prefs.preferences_pb") }
        val repo = SettingsRepository(ds)

        val defaults = repo.quranReadingPreferences.first()
        assertEquals(QuranReadingMode.NORMAL, defaults.readingMode)
        assertEquals(PageTurnDirection.HORIZONTAL, defaults.pageTurnDirection)
        assertFalse(defaults.allowRotation)
        assertFalse(defaults.autoPageTurnEnabled)
        assertTrue(defaults.keepScreenOn)

        repo.setQuranReadingMode(QuranReadingMode.MEMORIZATION)
        repo.setQuranPageTurnDirection(PageTurnDirection.VERTICAL)
        repo.setQuranAllowRotation(true)
        repo.setQuranAutoPageTurnEnabled(true)
        repo.setQuranAutoPageTurnSeconds(20)
        repo.setQuranKeepScreenOn(false)
        repo.setQuranNightAutoAtNight(true)
        repo.setQuranMemoRepeatTarget(5)
        repo.toggleAyahMemorized(112, 1)
        repo.setDailyWirdTarget(DailyWirdUnit.PAGES, 4)
        repo.recordDailyWirdRead(pageNumber = 604)

        val updated = repo.getQuranReadingPreferences()
        assertEquals(QuranReadingMode.MEMORIZATION, updated.readingMode)
        assertEquals(PageTurnDirection.VERTICAL, updated.pageTurnDirection)
        assertTrue(updated.allowRotation)
        assertTrue(updated.autoPageTurnEnabled)
        assertEquals(20, updated.autoPageTurnSeconds)
        assertFalse(updated.keepScreenOn)
        assertTrue(updated.nightAutoAtNight)
        assertEquals(5, updated.memoRepeatTarget)
        assertTrue("112:1" in updated.memorizedAyahKeys)
        assertEquals(DailyWirdUnit.PAGES, updated.wirdUnit)
        assertEquals(4, updated.wirdTarget)
        assertTrue(604 in updated.wirdPagesRead)
    }
}
