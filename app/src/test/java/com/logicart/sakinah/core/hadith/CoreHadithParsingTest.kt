package com.logicart.sakinah.core.hadith

import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CoreHadithParsingTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `bukhari json parses all chapters and non-empty hadiths`() {
        val file = File("src/main/assets/hadith/bukhari.json")
        assertTrue(file.exists())
        val parsed = json.decodeFromString<SahihCollectionFile>(file.readText())
        assertTrue("Expected >90 Bukhari chapters", parsed.chapters.size > 90)
        assertTrue("Expected >7000 Bukhari hadiths", parsed.hadiths.size > 7000)
        assertTrue("All Bukhari hadiths must have Arabic text", parsed.hadiths.all { it.arabic.isNotBlank() })
        assertTrue("Unique Bukhari IDs", parsed.hadiths.map { it.id }.toSet().size == parsed.hadiths.size)
    }

    @Test
    fun `muslim json parses all chapters and non-empty hadiths`() {
        val file = File("src/main/assets/hadith/muslim.json")
        assertTrue(file.exists())
        val parsed = json.decodeFromString<SahihCollectionFile>(file.readText())
        assertTrue("Expected >50 Muslim chapters", parsed.chapters.size > 50)
        assertTrue("Expected >7000 Muslim hadiths", parsed.hadiths.size > 7000)
        assertTrue("All Muslim hadiths must have Arabic text", parsed.hadiths.all { it.arabic.isNotBlank() })
        assertTrue("Unique Muslim IDs", parsed.hadiths.map { it.id }.toSet().size == parsed.hadiths.size)
    }
}
