package com.logicart.sakinah

import com.logicart.sakinah.core.quran.MushafPageFitLogic
import com.logicart.sakinah.core.quran.PageTurnDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil

class Phase27FeaturesTest {

    @Test
    fun `mushaf page fit logic clamps user font offset and distributed line height`() {
        assertEquals(2f, MushafPageFitLogic.computeUserFontOffsetSp(34f), 0.001f)
        assertEquals(-2f, MushafPageFitLogic.computeUserFontOffsetSp(12f), 0.001f)
        assertEquals(0f, MushafPageFitLogic.computeUserFontOffsetSp(22f), 0.001f)

        val density = 2f
        val fontSp = 20f
        // Very spacious page: lineHeight clamped to max (2.6x)
        val maxClamped = MushafPageFitLogic.computeDistributedLineHeightSp(
            availableHeightPx = 1200f,
            lineCount = 4,
            fontSizeSp = fontSp,
            scaledDensity = density
        )
        assertEquals(fontSp * MushafPageFitLogic.MAX_LINE_HEIGHT_MULT, maxClamped, 0.01f)

        // Very tight page: lineHeight clamped to min (1.35x)
        val minClamped = MushafPageFitLogic.computeDistributedLineHeightSp(
            availableHeightPx = 400f,
            lineCount = 15,
            fontSizeSp = fontSp,
            scaledDensity = density
        )
        assertEquals(fontSp * MushafPageFitLogic.MIN_LINE_HEIGHT_MULT, minClamped, 0.01f)
    }

    @Test
    fun `mushaf page fit solver fills dense page without overflow and centers short page`() {
        val density = 2f
        val availableHeightPx = 900f

        // Dense page (~620 char units at 20sp)
        val denseFit = MushafPageFitLogic.solvePageFit(
            availableHeightPx = availableHeightPx,
            userFontSizeSp = 22f,
            scaledDensity = density
        ) { fs, lh ->
            val charsPerLine = (340f / (fs * 0.55f)).coerceAtLeast(10f)
            val lines = ceil(320f / charsPerLine).toInt().coerceAtLeast(1)
            lines to (lines * lh * density)
        }
        assertTrue(
            "Dense page fill ratio should be <= 1.01, was ${denseFit.fillRatio}",
            denseFit.fillRatio <= 1.01f
        )
        assertFalse(denseFit.shouldCenterVertically)

        // Very short page (e.g. Surah Al-Fatihah / final page)
        val shortFit = MushafPageFitLogic.solvePageFit(
            availableHeightPx = availableHeightPx,
            userFontSizeSp = 22f,
            scaledDensity = density
        ) { _, lh ->
            val lines = 4
            lines to (lines * lh * density)
        }
        assertTrue(
            "Short page should enlarge font toward SHORT_PAGE_MAX_FONT_SP, got ${shortFit.fontSizeSp}",
            shortFit.fontSizeSp >= MushafPageFitLogic.BASE_MAX_FONT_SP
        )
        assertTrue(shortFit.shouldCenterVertically)
    }

    @Test
    fun `continuous vertical page height follows 1_35 aspect ratio with safe floor`() {
        assertEquals(540f, MushafPageFitLogic.computeVerticalPageHeightDp(400f), 0.01f)
        assertEquals(486f, MushafPageFitLogic.computeVerticalPageHeightDp(360f), 0.01f)
        assertEquals(360f, MushafPageFitLogic.computeVerticalPageHeightDp(200f), 0.01f)
    }

    @Test
    fun `page turn direction values remain valid`() {
        assertTrue(PageTurnDirection.entries.contains(PageTurnDirection.HORIZONTAL))
        assertTrue(PageTurnDirection.entries.contains(PageTurnDirection.VERTICAL))
    }
}
