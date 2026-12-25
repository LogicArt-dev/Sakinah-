package com.logicart.sakinah.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MuezzinRegistryTest {

    @Test
    fun `registry defines all 3 muezzins with unique ids and valid asset paths`() {
        val all = MuezzinRegistry.ALL
        assertEquals(3, all.size)
        assertEquals(listOf("tobar", "warda", "jazi"), all.map { it.id })
        assertEquals(3, all.map { it.assetPath }.distinct().size)
        assertEquals(3, all.map { it.cacheFileName }.distinct().size)

        all.forEach { muezzin ->
            val assetFile = File("src/main/assets/${muezzin.assetPath}")
            assertTrue(
                "Missing or empty muezzin asset: ${assetFile.path}",
                assetFile.exists() && assetFile.length() > 100_000L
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
