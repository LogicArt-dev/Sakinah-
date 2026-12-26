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

        val videoMuezzins = listOf(MuezzinRegistry.TOBAR, MuezzinRegistry.WARDA, MuezzinRegistry.JAZI)
        videoMuezzins.forEach { muezzin ->
            val videoFile = File("src/main/assets/${muezzin.videoAssetPath}")
            assertTrue(
                "Missing or too small muezzin video asset: ${videoFile.path}",
                videoFile.exists() && videoFile.length() > 1_000_000L
            )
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

        val audioOnlyMuezzins = listOf(
            MuezzinRegistry.ABDULBASIT,
            MuezzinRegistry.BANNA,
            MuezzinRegistry.YASSER,
            MuezzinRegistry.MANSOUR,
            MuezzinRegistry.RIFAAT,
            MuezzinRegistry.MINSHAWI
        )
        audioOnlyMuezzins.forEach { muezzin ->
            val audioFile = File("src/main/assets/${muezzin.assetPath}")
            assertTrue(
                "Missing or too small muezzin MP3 asset: ${audioFile.path}",
                audioFile.exists() && audioFile.length() > 1_000_000L
            )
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
