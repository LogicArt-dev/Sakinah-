package com.logicart.sakinah.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MuezzinRegistryTest {

    @Test
    fun `registry defines all 3 muezzins with unique ids, video assets, and phrase timelines`() {
        val all = MuezzinRegistry.ALL
        assertEquals(3, all.size)
        assertEquals(listOf("tobar", "warda", "jazi"), all.map { it.id })
        assertEquals(3, all.map { it.assetPath }.distinct().size)
        assertEquals(3, all.map { it.videoAssetPath }.distinct().size)
        assertEquals(3, all.map { it.phraseJsonPath }.distinct().size)
        assertEquals(3, all.map { it.videoCacheFileName }.distinct().size)

        all.forEach { muezzin ->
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
    }

    @Test
    fun `byId resolves known muezzins and falls back to Tobar`() {
        assertEquals(MuezzinRegistry.TOBAR, MuezzinRegistry.byId("tobar"))
        assertEquals(MuezzinRegistry.WARDA, MuezzinRegistry.byId("warda"))
        assertEquals(MuezzinRegistry.JAZI, MuezzinRegistry.byId("jazi"))
        assertEquals(MuezzinRegistry.TOBAR, MuezzinRegistry.byId("nonexistent"))
        assertEquals(MuezzinRegistry.TOBAR, MuezzinRegistry.byId(null))
    }
}
