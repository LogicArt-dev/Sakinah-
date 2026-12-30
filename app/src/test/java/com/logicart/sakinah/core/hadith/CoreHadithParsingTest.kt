package com.logicart.sakinah.core.hadith

import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class CoreHadithParsingTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun readPackJson(packZipName: String, entryPath: String): String {
        val packsDir = listOf(File("../packs"), File("packs")).first { it.exists() }
        val zipFile = File(packsDir, packZipName)
        assertTrue("Missing pack archive: ${zipFile.path}", zipFile.exists())
        return ZipFile(zipFile).use { zip ->
            val entry = zip.getEntry(entryPath) ?: error("Missing $entryPath in $packZipName")
            zip.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    @Test
    fun `bukhari json parses all chapters and non-empty hadiths`() {
        val raw = readPackJson("hadith_bukhari.zip", "hadith/bukhari.json")
        val parsed = json.decodeFromString<SahihCollectionFile>(raw)
        assertTrue("Expected >90 Bukhari chapters", parsed.chapters.size > 90)
        assertTrue("Expected >7000 Bukhari hadiths", parsed.hadiths.size > 7000)
        assertTrue("All Bukhari hadiths must have Arabic text", parsed.hadiths.all { it.arabic.isNotBlank() })
        assertTrue("Unique Bukhari IDs", parsed.hadiths.map { it.id }.toSet().size == parsed.hadiths.size)
    }

    @Test
    fun `muslim json parses all chapters and non-empty hadiths`() {
        val raw = readPackJson("hadith_muslim.zip", "hadith/muslim.json")
        val parsed = json.decodeFromString<SahihCollectionFile>(raw)
        assertTrue("Expected >50 Muslim chapters", parsed.chapters.size > 50)
        assertTrue("Expected >7000 Muslim hadiths", parsed.hadiths.size > 7000)
        assertTrue("All Muslim hadiths must have Arabic text", parsed.hadiths.all { it.arabic.isNotBlank() })
        assertTrue("Unique Muslim IDs", parsed.hadiths.map { it.id }.toSet().size == parsed.hadiths.size)
    }
}
