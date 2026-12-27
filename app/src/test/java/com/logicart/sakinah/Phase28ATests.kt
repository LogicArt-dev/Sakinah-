package com.logicart.sakinah

import com.logicart.sakinah.core.quran.Mushaf15LineLoader
import com.logicart.sakinah.core.quran.MushafPageFitLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase28ATests {

    private fun mainFile(relative: String): File = File("src/main/$relative")

    @Test
    fun `kfgqpc uthmanic hafs font is a valid bundled ttf`() {
        val fontFile = mainFile("res/font/kfgqpc_uthmanic_hafs.ttf")
        assertTrue("Missing KFGQPC font file", fontFile.exists())
        assertTrue("Font file unexpectedly small: ${fontFile.length()}", fontFile.length() > 100_000L)
        val header = fontFile.inputStream().use { ins ->
            val buf = ByteArray(4)
            ins.read(buf)
            buf
        }
        // Standard TrueType sfnt header: 0x00 0x01 0x00 0x00
        assertEquals(0x00.toByte(), header[0])
        assertEquals(0x01.toByte(), header[1])
        assertEquals(0x00.toByte(), header[2])
        assertEquals(0x00.toByte(), header[3])
    }

    @Test
    fun `mushaf 15 line dataset has 604 pages with exact line counts and 6236 ayah markers`() {
        val jsonFile = mainFile("assets/quran/mushaf_15_lines.json")
        assertTrue("Missing mushaf_15_lines.json", jsonFile.exists())
        val pages = Mushaf15LineLoader.parseJson(jsonFile.readText(Charsets.UTF_8))
        assertEquals(604, pages.size)

        // Pages 1 & 2 are the ornate 8-line opening spread; pages 3..604 are all 15 lines
        assertEquals(8, pages.first { it.page == 1 }.lines.size)
        assertEquals(8, pages.first { it.page == 2 }.lines.size)
        for (pageNum in 3..604) {
            val page = pages.firstOrNull { it.page == pageNum }
            assertTrue("Missing page $pageNum", page != null)
            assertEquals("Page $pageNum must have exactly 15 lines", 15, page!!.lines.size)
        }

        // All 6,236 ayah-end markers wrapped with U+06DD ornate medallion
        val markerRegex = Regex("\u06DD[\u0660-\u0669]+")
        val markerCount = pages.sumOf { p ->
            p.lines.sumOf { ln ->
                if (ln.isText) markerRegex.findAll(ln.text).count() else 0
            }
        }
        assertEquals(6236, markerCount)

        // Verify 114 surah headers and 112 basmalas (excluding Surah 1 & Surah 9)
        val headerCount = pages.sumOf { p -> p.lines.count { it.isSurahHeader } }
        val basmalaCount = pages.sumOf { p -> p.lines.count { it.isBasmala } }
        assertEquals(114, headerCount)
        assertEquals(112, basmalaCount)
    }

    @Test
    fun `uniform single line solver fits widest line without overflow and respects slot height`() {
        assertEquals(30f, MushafPageFitLogic.computeLineSlotHeightDp(450f, 15), 0.01f)

        val fitted = MushafPageFitLogic.solveUniformSingleLineFontSizeSp(
            lineCount = 15,
            availableWidthPx = 640f,
            slotHeightPx = 60f,
            scaledDensity = 2f,
            maxFontSp = 28f,
            minFontSp = 10f
        ) { fs ->
            // Simulate a long line whose width scales linearly with font size
            fs * 34f
        }
        // Must fit within 640 * 0.975 = 624px -> fs <= 18.35sp
        assertTrue("Fitted font overflowed width: $fitted", fitted * 34f <= 640f * 0.975f)
        assertTrue("Fitted font dropped too low: $fitted", fitted >= 17.5f)

        val tightSlot = MushafPageFitLogic.solveUniformSingleLineFontSizeSp(
            lineCount = 15,
            availableWidthPx = 2000f,
            slotHeightPx = 40f,
            scaledDensity = 2f,
            maxFontSp = 28f,
            minFontSp = 10f
        ) { fs -> fs * 10f }
        // Height bound = (40 / 2) * 0.66 = 13.2sp
        assertTrue("Fitted font exceeded vertical slot height bound: $tightSlot", tightSlot <= 13.5f)
    }

    @Test
    fun `arabic word splitter and ayah marker detection work cleanly`() {
        val line = "الٓمٓ \u06DD١ ذَٰلِكَ ٱلْكِتَـٰبُ لَا رَيْبَ"
        val words = MushafPageFitLogic.splitArabicWords(line)
        assertEquals(6, words.size)
        assertTrue(MushafPageFitLogic.isAyahMarkerToken(words[1]))
        assertFalse(MushafPageFitLogic.isAyahMarkerToken(words[0]))
    }

    @Test
    fun `verse range matching highlights matching bookmarked ayahs only`() {
        assertTrue(Mushaf15LineLoader.isAyahInVerseRange("2:2", "2:1-2:3"))
        assertTrue(Mushaf15LineLoader.isAyahInVerseRange("2:1", "2:1-2:3"))
        assertFalse(Mushaf15LineLoader.isAyahInVerseRange("2:4", "2:1-2:3"))
        assertFalse(Mushaf15LineLoader.isAyahInVerseRange("3:1", "2:1-2:3"))
        assertFalse(Mushaf15LineLoader.isAyahInVerseRange(null, "2:1-2:3"))
    }

    @Test
    fun `mushaf page view uses kfgqpc font family and zero forbidden name references remain`() {
        val pageView = mainFile("java/com/logicart/sakinah/feature/quran/MushafPageView.kt").readText()
        assertTrue("MushafPageView must use MushafFontFamily", pageView.contains("MushafFontFamily"))
        assertFalse("MushafPageView must not use amiri/QuranFontFamily", pageView.contains("QuranFontFamily"))
        assertFalse("MushafPageView must not scroll internally", pageView.contains("verticalScroll("))

        // Enforce forbidden name ban across main sources, resources, and assets
        val forbidden = Regex(
            listOf("sha" + "marly", "\u0634\u0645\u0631\u0644\u064A", "\u0627\u0644\u0634\u0645\u0631\u0644\u064A").joinToString("|"),
            RegexOption.IGNORE_CASE
        )
        listOf(
            mainFile("java"),
            mainFile("res"),
            mainFile("assets/quran/mushaf_15_lines.json")
        ).forEach { target ->
            target.walkTopDown()
                .filter { it.isFile && it.extension in setOf("kt", "xml", "json", "md", "txt") }
                .forEach { file ->
                    val content = file.readText(Charsets.UTF_8)
                    assertFalse(
                        "Forbidden name found in ${file.path}",
                        forbidden.containsMatchIn(content)
                    )
                }
        }
    }
}
