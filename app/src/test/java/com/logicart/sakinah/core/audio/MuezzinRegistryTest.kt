package com.logicart.sakinah.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MuezzinRegistryTest {

    @Test
    fun `registry defines all 9 muezzins with unique ids and valid assets`() {
        val all = MuezzinRegistry.ALL
        assertEquals(9, all.size)
        assertEquals(
            listOf(
                "tobar",
                "warda",
                "jazi",
                "abdulbasit",
                "banna",
                "yasser",
                "mansour",
                "rifaat",
                "minshawi"
            ),
            all.map { it.id }
        )
        assertEquals(9, all.map { it.assetPath }.distinct().size)
        assertEquals(9, all.map { it.cacheFileName }.distinct().size)

        assertEquals(
            setOf("tobar", "rifaat", "minshawi"),
            all.filter { it.isEssential }.map { it.id }.toSet()
        )
        assertEquals(
            setOf("warda", "jazi", "abdulbasit", "banna", "yasser", "mansour"),
            all.filter { !it.isEssential }.map { it.id }.toSet()
        )

        // All 3 video phrase timelines stay bundled in APK
        listOf(MuezzinRegistry.TOBAR, MuezzinRegistry.WARDA, MuezzinRegistry.JAZI).forEach { muezzin ->
            val phraseFile = File("src/main/assets/${muezzin.phraseJsonPath}")
            assertTrue(
                "Missing or empty muezzin phrase JSON: ${phraseFile.path}",
                phraseFile.exists() && phraseFile.length() > 200L
            )
            // Standalone duplicate MP3s intentionally removed once muxed into MP4s
            val duplicateMp3 = File("src/main/assets/${muezzin.assetPath}")
            assertFalse(
                "Redundant MP3 asset should be cleaned up: ${duplicateMp3.path}",
                duplicateMp3.exists()
            )
        }

        // Essential 3 media files MUST remain in APK assets
        val tobarVideo = File("src/main/assets/${MuezzinRegistry.TOBAR.videoAssetPath}")
        assertTrue("Essential Tobar video must remain in APK", tobarVideo.exists() && tobarVideo.length() > 1_000_000L)
        listOf(MuezzinRegistry.RIFAAT, MuezzinRegistry.MINSHAWI).forEach { muezzin ->
            val audioFile = File("src/main/assets/${muezzin.assetPath}")
            assertTrue("Essential ${muezzin.id} MP3 must remain in APK", audioFile.exists() && audioFile.length() > 1_000_000L)
        }

        // Optional 6 muezzin media files MUST be in adhan_extra.zip, not in APK assets
        val packsDir = listOf(File("../packs"), File("packs")).first { it.exists() }
        val extraZip = java.util.zip.ZipFile(File(packsDir, "adhan_extra.zip"))
        extraZip.use { zip ->
            listOf(MuezzinRegistry.WARDA, MuezzinRegistry.JAZI).forEach { muezzin ->
                assertFalse("${muezzin.id} video must not remain in APK", File("src/main/assets/${muezzin.videoAssetPath}").exists())
                val entry = zip.getEntry(muezzin.videoAssetPath)
                assertTrue("Missing ${muezzin.videoAssetPath} in adhan_extra.zip", entry != null && entry.size > 1_000_000L)
            }
            listOf(
                MuezzinRegistry.ABDULBASIT,
                MuezzinRegistry.BANNA,
                MuezzinRegistry.YASSER,
                MuezzinRegistry.MANSOUR
            ).forEach { muezzin ->
                assertFalse("${muezzin.id} audio must not remain in APK", File("src/main/assets/${muezzin.assetPath}").exists())
                val entry = zip.getEntry(muezzin.assetPath)
                assertTrue("Missing ${muezzin.assetPath} in adhan_extra.zip", entry != null && entry.size > 1_000_000L)
            }
        }
    }

    @Test
    fun `byId resolves all 9 muezzins and falls back to Tobar`() {
        assertEquals(MuezzinRegistry.TOBAR, MuezzinRegistry.byId("tobar"))
        assertEquals(MuezzinRegistry.WARDA, MuezzinRegistry.byId("warda"))
        assertEquals(MuezzinRegistry.JAZI, MuezzinRegistry.byId("jazi"))
        assertEquals(MuezzinRegistry.ABDULBASIT, MuezzinRegistry.byId("abdulbasit"))
        assertEquals(MuezzinRegistry.BANNA, MuezzinRegistry.byId("banna"))
        assertEquals(MuezzinRegistry.YASSER, MuezzinRegistry.byId("yasser"))
        assertEquals(MuezzinRegistry.MANSOUR, MuezzinRegistry.byId("mansour"))
        assertEquals(MuezzinRegistry.RIFAAT, MuezzinRegistry.byId("rifaat"))
        assertEquals(MuezzinRegistry.MINSHAWI, MuezzinRegistry.byId("minshawi"))
        assertEquals(MuezzinRegistry.TOBAR, MuezzinRegistry.byId("nonexistent"))
        assertEquals(MuezzinRegistry.TOBAR, MuezzinRegistry.byId(null))
    }
}
