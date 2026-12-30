package com.logicart.sakinah

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.duas.DuaLoader
import com.logicart.sakinah.core.hadith.HadithLoader
import com.logicart.sakinah.core.hadith.SahihHadith
import com.logicart.sakinah.core.history.HistoryLoader
import com.logicart.sakinah.core.stories.StoryLoader
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase59ContentExpansionTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun `sahih hadith model preserves backward compatibility with missing grade fields`() {
        val legacy = json.decodeFromString<SahihHadith>(
            """{"id":1,"number":1,"book":1,"arabic":"إنما الأعمال بالنيات"}"""
        )
        assertEquals("", legacy.grade)
        assertEquals("", legacy.gradeSource)

        val graded = json.decodeFromString<SahihHadith>(
            """{"id":2,"number":2,"book":1,"arabic":"نص","grade":"Sahih","grade_source":"Al-Albani"}"""
        )
        assertEquals("Sahih", graded.grade)
        assertEquals("Al-Albani", graded.gradeSource)
    }

    @Test
    fun `all six hadith collections load cleanly and four sunan collections include real scholarly grades`() {
        val packsDir = listOf(java.io.File("../packs"), java.io.File("packs")).first { it.exists() }
        val packIds = listOf(
            com.logicart.sakinah.core.packs.PackIds.HADITH_BUKHARI,
            com.logicart.sakinah.core.packs.PackIds.HADITH_MUSLIM,
            com.logicart.sakinah.core.packs.PackIds.HADITH_SUNAN_4
        )
        val stagingRoot = java.nio.file.Files.createTempDirectory("phase59_packs").toFile()
        try {
            packIds.forEach { packId ->
                val zip = java.io.File(packsDir, "$packId.zip")
                val tmpZip = java.io.File(stagingRoot, "$packId.zip").also { zip.copyTo(it, overwrite = true) }
                val spec = com.logicart.sakinah.core.packs.PackCatalog.byId(packId)!!
                assertTrue(
                    "Failed installing $packId",
                    com.logicart.sakinah.core.packs.PackStorage.installZip(context, packId, tmpZip, spec.defaultSha256)
                )
                HadithLoader.invalidateForPack(packId)
            }

            val bukhari = HadithLoader.loadBukhari(context)!!
            val muslim = HadithLoader.loadMuslim(context)!!
            assertTrue(bukhari.hadiths.size >= 7000)
            assertTrue(muslim.hadiths.size >= 7000)

            val sunanCollections = listOf(
                "abudawud" to HadithLoader.loadAbuDawud(context)!!,
                "tirmidhi" to HadithLoader.loadTirmidhi(context)!!,
                "nasai" to HadithLoader.loadNasai(context)!!,
                "ibnmajah" to HadithLoader.loadIbnMajah(context)!!
            )

            sunanCollections.forEach { (name, collection) ->
                assertTrue("$name should have hadiths", collection.hadiths.isNotEmpty())
                val gradedCount = collection.hadiths.count { it.grade.isNotBlank() }
                val sourcedCount = collection.hadiths.count { it.gradeSource.isNotBlank() }
                assertEquals("$name should have 100% graded entries", collection.hadiths.size, gradedCount)
                assertEquals("$name should have 100% grade_source entries", collection.hadiths.size, sourcedCount)
                assertTrue("$name should contain Sahih hadiths", collection.hadiths.any { it.grade.contains("Sahih", ignoreCase = true) })
                assertTrue("$name should contain Hasan hadiths", collection.hadiths.any { it.grade.contains("Hasan", ignoreCase = true) })
                assertTrue("$name should contain Daif hadiths", collection.hadiths.any { it.grade.contains("Da", ignoreCase = true) })
            }

            assertEquals(5272, sunanCollections.first { it.first == "abudawud" }.second.hadiths.size)
            assertEquals(3924, sunanCollections.first { it.first == "tirmidhi" }.second.hadiths.size)
            assertEquals(5679, sunanCollections.first { it.first == "nasai" }.second.hadiths.size)
            assertEquals(4338, sunanCollections.first { it.first == "ibnmajah" }.second.hadiths.size)
        } finally {
            packIds.forEach { packId ->
                com.logicart.sakinah.core.packs.PackStorage.deletePack(context, packId)
                HadithLoader.invalidateForPack(packId)
            }
            stagingRoot.deleteRecursively()
        }
    }

    @Test
    fun `sunan disclaimer and grade string resources are present and non blank`() {
        val required = listOf(
            R.string.hadith_sunan_graded_badge,
            R.string.hadith_sunan_disclaimer,
            R.string.hadith_grade_unverified,
            R.string.hadith_grade_label,
            R.string.hadith_grade_with_source,
            R.string.stories_section_events
        )
        required.forEach { resId ->
            assertTrue("String resource $resId must be non-blank", context.getString(resId).isNotBlank())
        }
    }

    @Test
    fun `duas expanded to 16 categories and 229 authentic duas without duplicates`() {
        val categories = DuaLoader.loadAll(context)
        assertEquals(16, categories.size)
        val allDuas = categories.flatMap { it.duas }
        assertEquals(229, allDuas.size)
        assertEquals("Duplicate Dua IDs detected", allDuas.size, allDuas.map { it.id }.toSet().size)

        val newCategories = mapOf(
            "mosque_duas" to 10,
            "food_drink_duas" to 10,
            "gathering_protection_duas" to 12,
            "prayer_duas" to 10
        )
        newCategories.forEach { (id, expectedCount) ->
            val cat = categories.first { it.id == id }
            assertEquals("Unexpected count for $id", expectedCount, cat.duas.size)
            cat.duas.forEach { dua ->
                assertTrue("Missing arabic on ${dua.id}", dua.arabic.isNotBlank())
                assertTrue("Missing referenceAr on ${dua.id}", dua.referenceAr.isNotBlank())
                assertTrue("Missing referenceEn on ${dua.id}", dua.referenceEn.isNotBlank())
                assertTrue("Missing translationEn on ${dua.id}", dua.translationEn.isNotBlank())
            }
        }
    }

    @Test
    fun `stories expanded to 61 stories with 20 companions and 4 events`() {
        val stories = StoryLoader.loadAll(context)
        assertEquals(61, stories.size)
        assertEquals("Duplicate Story IDs detected", stories.size, stories.map { it.id }.toSet().size)

        assertEquals(25, stories.count { it.category == "prophet" })
        assertEquals(12, stories.count { it.category == "quranic" })
        assertEquals(20, stories.count { it.category == "companion" })
        assertEquals(4, stories.count { it.category == "event" })

        val newIds = listOf(
            "musab_ibn_umayr", "zubayr_ibn_awwam", "sad_ibn_abi_waqqas",
            "talhah_ibn_ubaydillah", "abdur_rahman_ibn_awf", "abu_ubaydah_ibn_jarrah",
            "sad_ibn_muadh", "khalid_ibn_walid", "hamzah_ibn_abdul_muttalib",
            "jafar_ibn_abi_talib", "battle_of_badr", "battle_of_uhud",
            "treaty_of_hudaybiyyah", "conquest_of_makkah"
        )
        newIds.forEach { id ->
            val story = stories.first { it.id == id }
            assertTrue("Missing sourceAr on $id", story.sourceAr.isNotBlank())
            assertTrue("Missing bodyAr on $id", story.bodyAr.isNotBlank())
            assertTrue("Missing bodyEn on $id", story.bodyEn.isNotBlank())
        }
        val hamzah = stories.first { it.id == "hamzah_ibn_abdul_muttalib" }
        assertTrue(hamzah.bodyAr.contains("وتكريم شهدائه"))
    }

    @Test
    fun `history expanded to 8 categories and 37 articles including scholars`() {
        val categories = HistoryLoader.loadAll(context)
        assertEquals(8, categories.size)
        val allArticles = categories.flatMap { it.articles }
        assertEquals(37, allArticles.size)
        assertEquals("Duplicate History article IDs detected", allArticles.size, allArticles.map { it.id }.toSet().size)

        val scholars = HistoryLoader.getCategory(context, "scholars")!!
        assertEquals("school", scholars.icon)
        assertEquals(6, scholars.articles.size)
        allArticles.forEach { article ->
            assertTrue("Missing sourceAr on ${article.id}", article.sourceAr.isNotBlank())
            assertTrue("Missing bodyAr on ${article.id}", article.bodyAr.isNotBlank())
        }
    }
}
