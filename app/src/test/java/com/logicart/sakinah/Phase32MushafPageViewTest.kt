package com.logicart.sakinah

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.data.db.QuranBookmarkDao
import com.logicart.sakinah.core.data.db.QuranBookmarkEntity
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.quran.Mushaf15LineLoader
import com.logicart.sakinah.core.quran.MushafPageFitLogic
import com.logicart.sakinah.core.quran.MushafPageFitLogic.MushafPageSection
import com.logicart.sakinah.feature.quran.QuranPageViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase32MushafPageViewTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun mainFile(relative: String): File = File("src/main/$relative")

    private class FakeBookmarkDao : QuranBookmarkDao {
        override fun observeAll(): Flow<List<QuranBookmarkEntity>> = flowOf(emptyList())
        override suspend fun find(surahNumber: Int, ayahNumber: Int): QuranBookmarkEntity? = null
        override fun observeAt(surahNumber: Int, ayahNumber: Int): Flow<QuranBookmarkEntity?> = flowOf(null)
        override suspend fun insert(entity: QuranBookmarkEntity): Long = 1L
        override suspend fun delete(entity: QuranBookmarkEntity) = Unit
        override suspend fun deleteAt(surahNumber: Int, ayahNumber: Int) = Unit
        override suspend fun deleteById(id: Long) = Unit
    }

    @Test
    fun `all 604 pages end at complete ayah boundary with single marker only including pages 77, 461, and 546`() {
        val raw = mainFile("assets/quran/mushaf_15_lines.json").readText(Charsets.UTF_8)
        val pages = Mushaf15LineLoader.parseJson(raw)
        assertEquals(604, pages.size)

        val ornateParens = Regex("[\uFD3E\uFD3F]")
        val adjacentDupMarkers = Regex("(\u06DD[\u0660-\u0669]+)\\s*\\1")
        val endsWithMarker = Regex("\u06DD[\u0660-\u0669]+$")

        var totalMarkers = 0
        var prevEndVerse: String? = null

        for (page in pages) {
            val sections = MushafPageFitLogic.groupPageSections(page.lines)
            val verseBlocks = sections.filterIsInstance<MushafPageSection.VerseBlock>()
            assertTrue("Page ${page.page} must have at least one VerseBlock", verseBlocks.isNotEmpty())

            // Complete ayah ending: last VerseBlock on every page ends cleanly with U+06DD<digits>
            val lastBlockText = verseBlocks.last().text.trim()
            assertTrue(
                "Page ${page.page} does not end at complete ayah marker: ${lastBlockText.takeLast(12)}",
                endsWithMarker.containsMatchIn(lastBlockText)
            )

            // No split ayah start across consecutive pages
            val firstRange = verseBlocks.first().verseRanges.firstOrNull().orEmpty()
            val lastRange = verseBlocks.last().verseRanges.lastOrNull().orEmpty()
            val startKey = firstRange.substringBefore('-')
            val endKey = lastRange.substringAfter('-')
            if (prevEndVerse != null && startKey.isNotEmpty()) {
                assertFalse(
                    "Page ${page.page} starts mid-ayah ($startKey == prevEnd $prevEndVerse)",
                    prevEndVerse == startKey
                )
            }
            prevEndVerse = endKey

            for (block in verseBlocks) {
                assertFalse("Unexpected ornate parens on page ${page.page}", ornateParens.containsMatchIn(block.text))
                assertFalse("Duplicate adjacent marker on page ${page.page}", adjacentDupMarkers.containsMatchIn(block.text))
                totalMarkers += MushafPageFitLogic.AYAH_MARKER_PATTERN.findAll(block.text).count()
            }
        }
        assertEquals(6236, totalMarkers)

        // Spot-check sample Page 77 (An-Nisa: Basmala + 4:1..4:6)
        val p77Sections = MushafPageFitLogic.groupPageSections(pages.first { it.page == 77 }.lines)
        assertTrue(p77Sections.first() is MushafPageSection.Basmala)
        val p77Verses = p77Sections.filterIsInstance<MushafPageSection.VerseBlock>().single()
        assertEquals(6, MushafPageFitLogic.AYAH_MARKER_PATTERN.findAll(p77Verses.text).count())
        assertTrue(p77Verses.text.endsWith("\u06DD\u0666"))

        // Spot-check Page 461 (Az-Zumar 39:22..39:31) and Page 546 (Al-Hashr 59:4..59:9)
        val p461Verses = MushafPageFitLogic.groupPageSections(pages.first { it.page == 461 }.lines)
            .filterIsInstance<MushafPageSection.VerseBlock>().single()
        assertEquals(10, MushafPageFitLogic.AYAH_MARKER_PATTERN.findAll(p461Verses.text).count())
        assertTrue(p461Verses.text.endsWith("\u06DD\u0663\u0661"))

        val p546Verses = MushafPageFitLogic.groupPageSections(pages.first { it.page == 546 }.lines)
            .filterIsInstance<MushafPageSection.VerseBlock>().single()
        assertEquals(6, MushafPageFitLogic.AYAH_MARKER_PATTERN.findAll(p546Verses.text).count())
        assertTrue(p546Verses.text.endsWith("\u06DD\u0669"))
    }

    @Test
    fun `sanitizeSingleAyahMarkers strips accidental duplicate markers while keeping single markers`() {
        val raw = "ذَٰلِكَ   \u06DD\u0662 \u06DD\u0662  ٱلْكِتَـٰبُ \u06DD\u0663"
        val cleaned = MushafPageFitLogic.sanitizeSingleAyahMarkers(raw)
        assertEquals("ذَٰلِكَ \u06DD\u0662 ٱلْكِتَـٰبُ \u06DD\u0663", cleaned)
    }

    @Test
    fun `reflowed fit honors user font size steps immediately and fills frame without bottom gap`() {
        val density = 2f
        val bodyHeightPx = 1200f // 600dp frame body

        // Simulate typical 150-word Mushaf page wrapping cleanly inside ~340dp width
        val measureTypical: (Float, Float) -> Pair<Int, Float> = { fontSp, lineHeightSp ->
            val wordsPerLine = (340f / (fontSp * 1.9f)).coerceAtLeast(3f)
            val lines = kotlin.math.ceil(150f / wordsPerLine).toInt().coerceAtLeast(1)
            lines to (lines * lineHeightSp * density)
        }

        // In horizontal mode, user sizes 16sp..20sp render at exact user size and fill >= 92% of frame
        val fit16 = MushafPageFitLogic.solveReflowedMushafFit(
            targetBodyHeightPx = bodyHeightPx,
            fixedDecorHeightPx = 0f,
            userFontSizeSp = 16f,
            scaledDensity = density,
            isOpeningSpread = false,
            allowHeightExpansion = false,
            measureText = measureTypical
        )
        val fit18 = MushafPageFitLogic.solveReflowedMushafFit(
            targetBodyHeightPx = bodyHeightPx,
            fixedDecorHeightPx = 0f,
            userFontSizeSp = 18f,
            scaledDensity = density,
            isOpeningSpread = false,
            allowHeightExpansion = false,
            measureText = measureTypical
        )
        val fit20 = MushafPageFitLogic.solveReflowedMushafFit(
            targetBodyHeightPx = bodyHeightPx,
            fixedDecorHeightPx = 0f,
            userFontSizeSp = 20f,
            scaledDensity = density,
            isOpeningSpread = false,
            allowHeightExpansion = false,
            measureText = measureTypical
        )

        assertEquals(16f, fit16.fontSizeSp, 0.01f)
        assertEquals(18f, fit18.fontSizeSp, 0.01f)
        assertEquals(20f, fit20.fontSizeSp, 0.01f)
        assertTrue("16sp should fill near bottom: ${fit16.fillRatio}", fit16.fillRatio in 0.90f..1.01f)
        assertTrue("18sp should fill near bottom: ${fit18.fillRatio}", fit18.fillRatio in 0.90f..1.01f)
        assertTrue("20sp should fill near bottom: ${fit20.fillRatio}", fit20.fillRatio in 0.90f..1.01f)

        // In vertical continuous mode, every step 16..28sp renders at exact requested user font size
        val verticalSizes = listOf(16f, 18f, 20f, 22f, 24f, 26f, 28f).map { req ->
            MushafPageFitLogic.solveReflowedMushafFit(
                targetBodyHeightPx = bodyHeightPx,
                fixedDecorHeightPx = 0f,
                userFontSizeSp = req,
                scaledDensity = density,
                isOpeningSpread = false,
                allowHeightExpansion = true,
                measureText = measureTypical
            ).fontSizeSp
        }
        assertEquals(listOf(16f, 18f, 20f, 22f, 24f, 26f, 28f), verticalSizes)
    }

    @Test
    fun `QuranPageViewModel A- and A+ buttons update fontSize immediately and persist across recreation`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dsFile = File(tempFolder.root, "phase32_font_prefs.preferences_pb")
        val ds = PreferenceDataStoreFactory.create { dsFile }
        val repo = SettingsRepository(ds)

        val vm1 = QuranPageViewModel(context, repo, FakeBookmarkDao())
        delay(50)
        assertEquals(SettingsRepository.DEFAULT_QURAN_FONT_SIZE, vm1.fontSize.value, 0.01f)

        vm1.increaseFontSize()
        delay(50)
        assertEquals(24f, repo.quranFontSize.first(), 0.01f)

        vm1.increaseFontSize()
        vm1.increaseFontSize()
        vm1.increaseFontSize() // clamped at 28f
        delay(50)
        assertEquals(QuranPageViewModel.MAX_PAGE_FONT_SIZE, repo.quranFontSize.first(), 0.01f)

        vm1.decreaseFontSize()
        delay(50)
        assertEquals(26f, repo.quranFontSize.first(), 0.01f)

        // Recreate ViewModel over persisted DataStore -> survives restart/navigation
        val vm2 = QuranPageViewModel(context, repo, FakeBookmarkDao())
        delay(50)
        assertEquals(26f, vm2.fontSize.value, 0.01f)

        // Step down to min (16f)
        repeat(8) { vm2.decreaseFontSize() }
        delay(50)
        assertEquals(QuranPageViewModel.MIN_PAGE_FONT_SIZE, repo.quranFontSize.first(), 0.01f)
    }

    @Test
    fun `MushafPageView keeps single inline marker rendering and no internal verticalScroll`() {
        val pageViewSrc = mainFile("java/com/logicart/sakinah/feature/quran/MushafPageView.kt").readText()
        assertTrue(pageViewSrc.contains("MushafFontFamily"))
        assertFalse(pageViewSrc.contains("QuranFontFamily"))
        assertFalse(pageViewSrc.contains("verticalScroll("))
        assertTrue(pageViewSrc.contains("TextAlign.Justify"))
        assertTrue(pageViewSrc.contains("solveReflowedMushafFit"))
    }
}
