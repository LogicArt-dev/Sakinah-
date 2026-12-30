package com.logicart.sakinah

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.hadith.HadithLoader
import com.logicart.sakinah.core.history.HistoryLoader
import com.logicart.sakinah.core.islamicinfo.IslamicInfoLoader
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.knowledge.KnowledgeSearchItem
import com.logicart.sakinah.core.knowledge.SukunLoader
import com.logicart.sakinah.core.knowledge.TahqiqVerdict
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase46To50KnowledgeHistoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private fun createDataStoreAndRepo(scope: TestScope): Pair<DataStore<Preferences>, SettingsRepository> {
        val file = tempFolder.newFile("phase46_50_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file }
        )
        return dataStore to SettingsRepository(dataStore)
    }

    @Test
    fun `history national, heroes, scholars categories and existing five categories load cleanly`() {
        val categories = HistoryLoader.loadAll(context)
        assertEquals(8, categories.size)
        listOf("rashidun", "conquests", "umayyad_abbasid", "defensive", "civilization", "national", "heroes", "scholars")
            .forEach { expectedId ->
                assertTrue("Missing history category: $expectedId", categories.any { it.id == expectedId })
            }

        val national = HistoryLoader.getCategory(context, "national")
        assertNotNull(national)
        assertEquals("flag", national!!.icon)
        assertEquals(listOf("egypt_haram_imams", "egypt_blessed"), national.articles.map { it.id })

        val imams = HistoryLoader.getArticle(context, "national", "egypt_haram_imams")!!
        assertEquals("مصر", imams.countryAr)
        assertEquals("Egypt", imams.countryEn)
        assertTrue(imams.tagsAr.isNotEmpty())

        val egyptBlessed = HistoryLoader.getArticle(context, "national", "egypt_blessed")!!
        assertTrue(egyptBlessed.bodyAr.contains("خمس مرات"))
        assertTrue(egyptBlessed.bodyAr.contains("البقرة: 61"))
        assertTrue(egyptBlessed.bodyAr.contains("٣٤"))
        assertTrue(egyptBlessed.bodyAr.contains("غير محرر ولا يُعتمد عليه"))
    }

    @Test
    fun `islamic info has food_drink, family_marriage, sujud_positions, and preserves all existing categories`() {
        val categories = IslamicInfoLoader.loadAll(context)
        assertEquals(14, categories.size)

        val expectedCounts = mapOf(
            "pillars_islam" to 5,
            "pillars_faith" to 6,
            "purification_wudu" to 5,
            "prayer_info" to 7,
            "zakat_info" to 3,
            "fasting_info" to 3,
            "hajj_umrah" to 3,
            "muslim_character" to 8,
            "quran_info" to 3,
            "prophet_info" to 4,
            "food_drink" to 2,
            "family_marriage" to 3,
            "adhkar_info" to 1,
            "tajweed_basics" to 9
        )
        expectedCounts.forEach { (id, count) ->
            val cat = IslamicInfoLoader.getCategory(context, id)
            assertNotNull("Missing islamic info category $id", cat)
            assertEquals("Unexpected article count for $id", count, cat!!.articles.size)
        }

        assertNotNull(IslamicInfoLoader.getArticle(context, "prayer_info", "sujud_positions"))
        assertNotNull(IslamicInfoLoader.getArticle(context, "food_drink", "pork_prohibition"))
        assertNotNull(IslamicInfoLoader.getArticle(context, "food_drink", "dates_benefits"))
        assertNotNull(IslamicInfoLoader.getArticle(context, "family_marriage", "simple_marriage"))
        assertNotNull(IslamicInfoLoader.getArticle(context, "family_marriage", "dastur_al_bayt"))
        assertNotNull(IslamicInfoLoader.getArticle(context, "family_marriage", "righteous_spouses"))
        assertNotNull(IslamicInfoLoader.getArticle(context, "muslim_character", "ramadan_dignified_replies"))
        assertNotNull(IslamicInfoLoader.getArticle(context, "muslim_character", "dignified_replies"))
        assertNotNull(IslamicInfoLoader.getArticle(context, "adhkar_info", "tasbih_fadl"))

        assertEquals("food_drink", IslamicInfoLoader.findCategoryForArticle(context, "pork_prohibition"))
        assertEquals("family_marriage", IslamicInfoLoader.findCategoryForArticle(context, "dastur_al_bayt"))
        assertEquals("adhkar_info", IslamicInfoLoader.findCategoryForArticle(context, "tasbih_fadl"))
    }

    @Test
    fun `knowledge tadabbur, tahqiq, journey, and 50 waqfas load cleanly`() {
        KnowledgeLoader.clearCacheForTests()

        val tadabburIndex = KnowledgeLoader.loadTadabburIndex(context)
        assertEquals(6, tadabburIndex.size)
        tadabburIndex.forEach { entry ->
            val full = KnowledgeLoader.loadTadabbur(context, entry.id)
            assertNotNull("Missing tadabbur ${entry.id}", full)
            assertTrue(full!!.sections.isNotEmpty())
        }
        assertTrue(KnowledgeLoader.tadabbursForSurah(context, 2).any { it.id == "baqarah_overview" })
        assertTrue(KnowledgeLoader.tadabbursForSurah(context, 20).any { it.id == "hayya_thuban" })

        val tahqiqIndex = KnowledgeLoader.loadTahqiqIndex(context)
        assertEquals(21, tahqiqIndex.size)
        tahqiqIndex.forEach { entry ->
            val full = KnowledgeLoader.loadTahqiq(context, entry.id)
            assertNotNull("Missing tahqiq ${entry.id}", full)
            assertTrue("Missing sources on ${entry.id}", full!!.resolvedSources().isNotEmpty())
        }

        assertEquals(TahqiqVerdict.FABRICATED, KnowledgeLoader.loadTahqiq(context, "fake_quotes")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "animals_fawaasiq")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "five_laws_quran")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "egypt_facts")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "synthol")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "phthalates")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "arab_world_facts")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "ali_wasiyyas")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "zina_claims")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "quran_info_claims")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "sky_doors_times")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "ruqyah_7_times")!!.verdict)
        assertEquals(TahqiqVerdict.MIXED, KnowledgeLoader.loadTahqiq(context, "fasting_health")!!.verdict)

        val journeyIndex = KnowledgeLoader.loadJourneyIndex(context)
        assertEquals(1, journeyIndex.size)
        val journey = KnowledgeLoader.loadJourney(context, "baqarah_journey")!!
        assertEquals(5, journey.days.size)

        val waqfaIndex = KnowledgeLoader.loadWaqfaIndex(context)
        assertEquals(115, waqfaIndex.size)
        waqfaIndex.forEach { entry ->
            val loaded = KnowledgeLoader.loadWaqfa(context, entry.id)
            assertNotNull("Missing waqfa ${entry.id}", loaded)
            assertTrue(loaded!!.shortTextAr.isNotBlank())
            val target = loaded.resolvedTarget()
            if (target != null) {
                when (target.first) {
                    "tadabbur" -> assertNotNull("Bad tadabbur target on ${entry.id}", KnowledgeLoader.loadTadabbur(context, target.second))
                    "tahqiq" -> assertNotNull("Bad tahqiq target on ${entry.id}", KnowledgeLoader.loadTahqiq(context, target.second))
                    "sukun" -> assertNotNull("Bad sukun target on ${entry.id}", SukunLoader.loadEntry(context, target.second))
                    "islamic_info" -> assertNotNull("Bad islamic_info target on ${entry.id}", IslamicInfoLoader.findCategoryForArticle(context, target.second))
                }
            }
        }
        assertNotNull(KnowledgeLoader.waqfaForSurah(context, 2))
    }

    @Test
    fun `sukun 104 entries, social, stories and wisdom categories, search, and related content work`() {
        SukunLoader.clearCacheForTests()

        val index = SukunLoader.loadIndex(context)
        assertEquals(104, index.size)
        assertTrue(index.any { it.categoryAr == "تأملات في الخلق" && it.id == "eye_blessing" })
        assertTrue(index.any { it.categoryAr == "تزكية النفس" && it.id == "purity_recovery" })
        assertTrue(index.any { it.categoryAr == "تأملات اجتماعية" && it.id == "age_20_30" })
        assertTrue(index.any { it.categoryAr == "حكم وأدب" && it.id == "eight_wisdoms" })
        assertTrue(index.any { it.categoryAr == "قصص وعبر" && it.id == "best_women_stories" })
        assertTrue(index.any { it.categoryAr == "حكم وأدب" && it.id == "sixteen_rules" })
        assertTrue(index.any { it.categoryAr == "تطوير الذات" && it.id == "real_enemy" })
        assertTrue(index.any { it.categoryAr == "تطوير الذات" && it.id == "aql_qalb" })

        listOf(
            "regrets_8",
            "small_habits",
            "poverty_habits",
            "five_monsters",
            "analytical_mind",
            "heart_attachment",
            "problem_solving_20",
            "eye_blessing",
            "purity_recovery",
            "thoughts_are_guests",
            "ten_words",
            "the_friend_who_taught_me",
            "khulasat_qalb",
            "excuses_small",
            "love_and_naseeb",
            "qimma_qum",
            "who_wills_do",
            "age_20_30",
            "eight_wisdoms",
            "mosquito_sign",
            "best_women_stories",
            "sixteen_rules",
            "real_enemy",
            "aql_qalb"
        ).forEach { id ->
            val entry = SukunLoader.loadEntry(context, id)
            assertNotNull("Missing long sukun $id", entry)
            assertTrue("Empty blocks on $id", entry!!.blocks.isNotEmpty())
        }

        (1..70).forEach { n ->
            assertNotNull("Missing sukun_short_$n", SukunLoader.loadEntry(context, "sukun_short_$n"))
        }
        (1..10).forEach { n ->
            assertNotNull("Missing sukun_wisdom_$n", SukunLoader.loadEntry(context, "sukun_wisdom_$n"))
        }

        val daily = SukunLoader.dailyEntry(context, 15)
        assertNotNull(daily)
        assertEquals(daily!!.id, SukunLoader.dailyEntry(context, 15)!!.id)

        val searchResults = KnowledgeLoader.searchAll(context, "البصر")
        assertTrue(searchResults.any { it is KnowledgeSearchItem.SukunMatch && it.entry.id == "eye_blessing" })

        val synthol = KnowledgeLoader.loadTahqiq(context, "synthol")!!
        assertTrue(KnowledgeLoader.relatedForTahqiq(context, synthol).isNotEmpty())
    }

    @Test
    fun `offline sunan collections load cleanly alongside existing collections`() {
        assertTrue(HadithLoader.loadNawawi(context).size >= 40)
        assertTrue(HadithLoader.loadQudsi(context).size >= 40)

        val packsDir = listOf(java.io.File("../packs"), java.io.File("packs")).first { it.exists() }
        val packIds = listOf(
            com.logicart.sakinah.core.packs.PackIds.HADITH_RIYAD,
            com.logicart.sakinah.core.packs.PackIds.HADITH_BUKHARI,
            com.logicart.sakinah.core.packs.PackIds.HADITH_MUSLIM,
            com.logicart.sakinah.core.packs.PackIds.HADITH_SUNAN_4
        )
        try {
            packIds.forEach { packId ->
                val zip = java.io.File(packsDir, "$packId.zip")
                val tmpZip = tempFolder.newFile("$packId.zip").also { zip.copyTo(it, overwrite = true) }
                val spec = com.logicart.sakinah.core.packs.PackCatalog.byId(packId)!!
                assertTrue(
                    "Failed installing $packId for test",
                    com.logicart.sakinah.core.packs.PackStorage.installZip(context, packId, tmpZip, spec.defaultSha256)
                )
                HadithLoader.invalidateForPack(packId)
            }

            assertTrue(HadithLoader.loadRiyad(context)!!.hadiths.size > 1500)
            assertTrue(HadithLoader.loadBukhari(context)!!.hadiths.size > 7000)
            assertTrue(HadithLoader.loadMuslim(context)!!.hadiths.size > 5000)

            assertTrue(HadithLoader.loadAbuDawud(context)!!.hadiths.size > 5000)
            assertTrue(HadithLoader.loadTirmidhi(context)!!.hadiths.size > 3500)
            assertTrue(HadithLoader.loadNasai(context)!!.hadiths.size > 5000)
            assertTrue(HadithLoader.loadIbnMajah(context)!!.hadiths.size > 4000)
        } finally {
            packIds.forEach { packId ->
                com.logicart.sakinah.core.packs.PackStorage.deletePack(context, packId)
                HadithLoader.invalidateForPack(packId)
            }
        }
    }

    @Test
    fun `sukun daily notification defaults to false at 9am and journey progress persists`() =
        runTest(UnconfinedTestDispatcher()) {
            val (_, repo) = createDataStoreAndRepo(this)

            assertFalse(repo.sukunDailyNotifEnabled.first())
            assertEquals(9, repo.sukunDailyNotifHour.first())
            assertEquals(0, repo.sukunDailyNotifMinute.first())

            repo.setSukunDailyNotifEnabled(true)
            repo.setSukunDailyNotifTime(20, 30)
            assertTrue(repo.sukunDailyNotifEnabled.first())
            assertEquals(20, repo.sukunDailyNotifHour.first())
            assertEquals(30, repo.sukunDailyNotifMinute.first())

            repo.markJourneyDayComplete("baqarah_journey", 1)
            repo.markJourneyDayComplete("baqarah_journey", 3)
            assertEquals(setOf(1, 3), repo.getJourneyCompletedDays("baqarah_journey"))

            repo.resetJourneyProgress("baqarah_journey")
            assertTrue(repo.getJourneyCompletedDays("baqarah_journey").isEmpty())
        }
}
