package com.logicart.sakinah

import com.logicart.sakinah.core.quran.Mushaf15LineLoader
import com.logicart.sakinah.core.quran.MushafPageFitLogic
import com.logicart.sakinah.core.quran.MushafPageFitLogic.MushafPageSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase36GlobalAyahMarkerTest {

    private fun mainFile(relative: String): File {
        val root = File("").absoluteFile.let { dir ->
            if (File(dir, "app/src/main").exists()) File(dir, "app/src/main") else File(dir, "src/main")
        }
        return File(root, relative)
    }

    @Test
    fun `all 604 pages contain exactly one U+06DD marker per ayah with zero duplicates globally`() {
        val raw = mainFile("assets/quran/mushaf_15_lines.json").readText(Charsets.UTF_8)
        val pages = Mushaf15LineLoader.parseJson(raw)
        assertEquals(604, pages.size)

        val duplicateSame = Regex("(\u06DD[\u0660-\u0669]+)(?:\\s*\\1)+")
        val adjacentAny = Regex("\u06DD[\u0660-\u0669]+\\s*\u06DD[\u0660-\u0669]+")
        val bareMarker = Regex("\u06DD(?![\u0660-\u0669]+)")
        val ornateParens = Regex("[\uFD3E\uFD3F]")

        var totalMarkers = 0
        for (page in pages) {
            val sections = MushafPageFitLogic.groupPageSections(page.lines)
            val blocks = sections.filterIsInstance<MushafPageSection.VerseBlock>()
            for (block in blocks) {
                assertFalse("Duplicate marker on page ${page.page}", duplicateSame.containsMatchIn(block.text))
                assertFalse("Adjacent markers on page ${page.page}", adjacentAny.containsMatchIn(block.text))
                assertFalse("Bare U+06DD without digits on page ${page.page}", bareMarker.containsMatchIn(block.text))
                assertFalse("Ornate parens on page ${page.page}", ornateParens.containsMatchIn(block.text))
                totalMarkers += MushafPageFitLogic.AYAH_MARKER_PATTERN.findAll(block.text).count()
            }
        }
        assertEquals(6236, totalMarkers)
    }

    @Test
    fun `sample pages across the entire Mushaf have exact single markers including 2-255 and 5-12`() {
        val raw = mainFile("assets/quran/mushaf_15_lines.json").readText(Charsets.UTF_8)
        val pagesByNum = Mushaf15LineLoader.parseJson(raw).associateBy { it.page }

        val expectedCounts = mapOf(
            1 to 7,    // Al-Fatiha (1:1..1:7)
            42 to 4,   // Al-Baqarah (2:253..2:256, incl. Ayat al-Kursi 2:255)
            49 to 4,   // Al-Baqarah end (2:283..2:286)
            109 to 4,  // Al-Ma'idah (5:10..5:13)
            255 to 6,  // Ar-Ra'd start (13:1..13:5 + 12:43 -> 13:43? Wait exact: 6 markers)
            461 to 10, // Az-Zumar (39:22..39:31)
            545 to 4,  // Al-Hashr start (58:22 + 59:1..59:3)
            604 to 15  // Al-Ikhlas, Al-Falaq, An-Nas
        )

        for ((pageNum, expectedCount) in expectedCounts) {
            val page = pagesByNum[pageNum] ?: error("Missing page $pageNum")
            val text = MushafPageFitLogic.groupPageSections(page.lines)
                .filterIsInstance<MushafPageSection.VerseBlock>()
                .joinToString(" ") { it.text }
            val matches = MushafPageFitLogic.AYAH_MARKER_PATTERN.findAll(text).map { it.value }.toList()
            assertEquals("Page $pageNum marker count mismatch", expectedCount, matches.size)
        }

        // Verify exact single marker tokens for 2:255 (Ayat al-Kursi) and 5:12
        val p42Text = MushafPageFitLogic.groupPageSections(pagesByNum.getValue(42).lines)
            .filterIsInstance<MushafPageSection.VerseBlock>().joinToString(" ") { it.text }
        assertEquals(1, Regex("\u06DD\u0662\u0665\u0665").findAll(p42Text).count())

        val p109Text = MushafPageFitLogic.groupPageSections(pagesByNum.getValue(109).lines)
            .filterIsInstance<MushafPageSection.VerseBlock>().joinToString(" ") { it.text }
        assertEquals(1, Regex("\u06DD\u0661\u0662").findAll(p109Text).count())
    }

    @Test
    fun `MushafPageView shapes ayah end markers via enclosed OpenType font with zero custom badge`() {
        val src = mainFile("java/com/logicart/sakinah/feature/quran/MushafPageView.kt").readText()
        assertTrue("Must keep MushafFontFamily for body script", src.contains("MushafFontFamily"))
        assertFalse("Must not reference QuranFontFamily", src.contains("QuranFontFamily"))
        assertFalse("Must not draw CircleShape badge", src.contains("CircleShape"))
        assertFalse("Must not append ornate parens", src.contains("\uFD3E"))
        assertTrue("Must define AyahMarkerFontFamily with amiri_quran", src.contains("R.font.amiri_quran"))
        assertTrue("Must apply AyahMarkerFontFamily on marker span", src.contains("fontFamily = AyahMarkerFontFamily"))
        assertTrue(
            "TextMeasurer must reuse buildMushafVerseAnnotatedString for exact wrap parity",
            src.contains("text = buildMushafVerseAnnotatedString(")
        )
    }
}
