package com.logicart.sakinah.core.quran

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AyahOfDayLoaderTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun loadEntries(): List<AyahOfDay> {
        val text = File("src/main/assets/quran/ayah_of_day.json").readText()
        return json.decodeFromString<AyahOfDayFile>(text).entries.sortedBy { it.id }
    }

    private fun loadQuranMap(): Map<Int, QuranSurah> {
        val text = File("src/main/assets/quran/quran.json").readText()
        return json.decodeFromString<List<QuranSurah>>(text).associateBy { it.number }
    }

    @Test
    fun `json parses and has at least 60 entries`() {
        val entries = loadEntries()
        assertTrue("Expected >= 60 entries, found ${entries.size}", entries.size >= 60)
    }

    @Test
    fun `no duplicate surah and ayah pairs`() {
        val entries = loadEntries()
        val pairs = entries.map { it.surah to it.ayah }
        assertEquals("Found duplicate (surah, ayah) pairs", pairs.size, pairs.toSet().size)
    }

    @Test
    fun `all entries reference valid surah and ayah in quran json`() {
        val entries = loadEntries()
        val quran = loadQuranMap()
        entries.forEach { entry ->
            assertTrue("Surah ${entry.surah} out of range 1..114", entry.surah in 1..114)
            val surah = quran[entry.surah]
            assertTrue("Surah ${entry.surah} missing in quran.json", surah != null)
            assertTrue(
                "Ayah ${entry.surah}:${entry.ayah} exceeds ayahCount ${surah!!.ayahCount}",
                entry.ayah in 1..surah.ayahCount
            )
            assertTrue(
                "Ayah ${entry.surah}:${entry.ayah} not found in surah.ayahs",
                surah.ayahs.any { it.number == entry.ayah && it.text.isNotBlank() }
            )
        }
    }

    @Test
    fun `rotation by dayOfYear is deterministic and covers all entries`() {
        val entries = loadEntries()
        val pickFor = { dayOfYear: Int ->
            val idx = ((dayOfYear - 1).coerceAtLeast(0)) % entries.size
            entries[idx]
        }
        assertEquals(pickFor(1), pickFor(1))
        assertEquals(pickFor(1), pickFor(1 + entries.size))
        val covered = (1..entries.size).map { pickFor(it).id }.toSet()
        assertEquals(entries.map { it.id }.toSet(), covered)
    }

    @Test
    fun `all entries have non-empty tafsir_ar and tadabbur_ar`() {
        val entries = loadEntries()
        entries.forEach { entry ->
            assertTrue("Empty tafsir_ar for id=${entry.id}", entry.tafsirAr.isNotBlank())
            assertTrue("Empty tadabbur_ar for id=${entry.id}", entry.tadabburAr.isNotBlank())
        }
    }
}
