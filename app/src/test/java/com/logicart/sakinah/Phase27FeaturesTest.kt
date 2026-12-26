package com.logicart.sakinah

import com.logicart.sakinah.core.audio.QuranRandomRepository
import com.logicart.sakinah.core.data.prefs.QuranRandomSettings
import com.logicart.sakinah.core.notifications.QuranRandomScheduler
import com.logicart.sakinah.core.quran.MushafPageFitLogic
import com.logicart.sakinah.core.quran.PageTurnDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil
import kotlin.random.Random

class Phase27FeaturesTest {

    @Test
    fun `quran random repository parses both integer and string surah fields`() {
        val raw = """
            [
              {"file":"clip1.mp3","surah":2,"ayah":255,"text_ar":"اللَّهُ لَا إِلَهَ إِلَّا هُوَ","text_en":"Allah - there is no deity except Him"},
              {"file":"clip2.mp3","surah":"Al-Ikhlas","ayah":1,"text_ar":"قُلْ هُوَ اللَّهُ أَحَدٌ","reciter":"Minshawi","category":"Tawheed"},
              {"file":"clip3.mp3","surah":null,"ayah":0,"text_ar":"الْحَمْدُ لِلَّهِ"}
            ]
        """.trimIndent()

        val clips = QuranRandomRepository.parseIndexJson(raw)
        assertEquals(3, clips.size)
        assertEquals("2", clips[0].surah)
        assertEquals(255, clips[0].ayah)
        assertEquals("Al-Ikhlas", clips[1].surah)
        assertEquals("Minshawi", clips[1].reciter)
        assertEquals("", clips[2].surah)

        val tags = QuranRandomRepository.availableFilterTags(clips)
        assertEquals(listOf("Minshawi", "Tawheed"), tags)
        assertEquals(1, QuranRandomRepository.filterClips(clips, setOf("Tawheed")).size)
        assertNotNull(QuranRandomRepository.pickRandomClip(clips, setOf("Minshawi"), Random(7)))
        assertNull(QuranRandomRepository.pickRandomClip(emptyList()))
    }

    @Test
    fun `quran random repository safely handles malformed or empty json`() {
        assertTrue(QuranRandomRepository.parseIndexJson("").isEmpty())
        assertTrue(QuranRandomRepository.parseIndexJson("{broken").isEmpty())
        assertTrue(QuranRandomRepository.parseIndexJson("""[{"file":""}]""").isEmpty())
    }

    @Test
    fun `quran random scheduler uses exact deterministic interval and wraps next day`() {
        val zone = ZoneId.of("UTC")
        assertEquals(6500, QuranRandomScheduler.REQUEST_CODE)

        val beforeWindow = LocalDate.of(2026, 6, 1).atTime(6, 30).atZone(zone)
        val fromBefore = QuranRandomScheduler.findNextTriggerMillis(
            nowMillis = beforeWindow.toInstant().toEpochMilli(),
            zone = zone,
            intervalMinutes = 15,
            startHour = 8,
            endHour = 22
        )
        assertEquals(
            LocalDate.of(2026, 6, 1).atTime(8, 0).atZone(zone).toInstant().toEpochMilli(),
            fromBefore
        )

        val inside = LocalDate.of(2026, 6, 1).atTime(14, 10).atZone(zone)
        val nextInside = QuranRandomScheduler.findNextTriggerMillis(
            nowMillis = inside.toInstant().toEpochMilli(),
            zone = zone,
            intervalMinutes = 15,
            startHour = 8,
            endHour = 22
        )
        assertEquals(
            LocalDate.of(2026, 6, 1).atTime(14, 25).atZone(zone).toInstant().toEpochMilli(),
            nextInside
        )

        val nearEnd = LocalDate.of(2026, 6, 1).atTime(21, 50).atZone(zone)
        val wrapped = QuranRandomScheduler.findNextTriggerMillis(
            nowMillis = nearEnd.toInstant().toEpochMilli(),
            zone = zone,
            intervalMinutes = 30,
            startHour = 8,
            endHour = 22
        )
        assertEquals(
            LocalDate.of(2026, 6, 2).atTime(8, 0).atZone(zone).toInstant().toEpochMilli(),
            wrapped
        )

        val afterWindow = LocalDate.of(2026, 6, 1).atTime(23, 0).atZone(zone)
        val fromAfter = QuranRandomScheduler.findNextTriggerMillis(
            nowMillis = afterWindow.toInstant().toEpochMilli(),
            zone = zone,
            intervalMinutes = 10,
            startHour = 8,
            endHour = 22
        )
        assertEquals(
            LocalDate.of(2026, 6, 2).atTime(8, 0).atZone(zone).toInstant().toEpochMilli(),
            fromAfter
        )
    }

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
    fun `quran random default settings and page turn direction values remain valid`() {
        val defaults = QuranRandomSettings()
        assertFalse(defaults.enabled)
        assertEquals(8, defaults.startHour)
        assertEquals(22, defaults.endHour)
        assertTrue(PageTurnDirection.entries.contains(PageTurnDirection.HORIZONTAL))
        assertTrue(PageTurnDirection.entries.contains(PageTurnDirection.VERTICAL))
    }
}
