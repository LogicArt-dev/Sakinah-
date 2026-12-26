package com.logicart.sakinah.core.audio

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AdhanPhraseTimelineTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `all bundled muezzin phrase JSON files parse cleanly with 15 sequential phrases`() {
        val phraseMuezzins = MuezzinRegistry.ALL.filter { it.phraseJsonPath.isNotBlank() }
        assertEquals(3, phraseMuezzins.size)
        phraseMuezzins.forEach { muezzin ->
            val raw = File("src/main/assets/${muezzin.phraseJsonPath}").readText()
            val items = json.decodeFromString<List<AdhanPhraseItem>>(raw)
            assertEquals("Expected 15 Adhan phrases for ${muezzin.id}", 15, items.size)
            items.forEachIndexed { idx, item ->
                assertTrue("Empty phrase at $idx for ${muezzin.id}", item.textAr.isNotBlank())
                assertTrue("Invalid interval at $idx for ${muezzin.id}", item.endMs > item.startMs)
                if (idx > 0) {
                    assertTrue(
                        "Non-monotonic startMs at $idx for ${muezzin.id}",
                        item.startMs >= items[idx - 1].startMs
                    )
                }
            }
            assertEquals("الله أكبر", items.first().textAr)
            assertEquals("لا إله إلا الله", items.last().textAr)
        }
    }

    @Test
    fun `buildProportionalFallback covers full duration across all 15 phrases`() {
        val fallback = AdhanPhraseTimeline.buildProportionalFallback(150_000L)
        assertEquals(15, fallback.size)
        assertEquals(0L, fallback.first().startMs)
        assertEquals(150_000L, fallback.last().endMs)
        assertEquals("الله أكبر", AdhanPhraseTimeline.activePhraseAt(fallback, 0L))
        assertEquals("حي على الصلاة", AdhanPhraseTimeline.activePhraseAt(fallback, 82_000L))
        assertEquals("لا إله إلا الله", AdhanPhraseTimeline.activePhraseAt(fallback, 149_000L))
    }

    @Test
    fun `activePhraseAt holds previous phrase cleanly during brief silence gaps`() {
        val phrases = listOf(
            AdhanPhraseItem(0L, 10_000L, "الله أكبر"),
            AdhanPhraseItem(11_500L, 20_000L, "أشهد أن لا إله إلا الله")
        )
        assertEquals("الله أكبر", AdhanPhraseTimeline.activePhraseAt(phrases, 5_000L))
        assertEquals("الله أكبر", AdhanPhraseTimeline.activePhraseAt(phrases, 10_800L))
        assertEquals("أشهد أن لا إله إلا الله", AdhanPhraseTimeline.activePhraseAt(phrases, 12_000L))
        assertEquals("أشهد أن لا إله إلا الله", AdhanPhraseTimeline.activePhraseAt(phrases, 25_000L))
    }
}
