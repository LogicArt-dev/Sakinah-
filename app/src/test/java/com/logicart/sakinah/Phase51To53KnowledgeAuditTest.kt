package com.logicart.sakinah

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.duas.Dua
import com.logicart.sakinah.core.duas.DuaLoader
import com.logicart.sakinah.core.history.HistoryLoader
import com.logicart.sakinah.core.islamicinfo.IslamicInfoLoader
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.knowledge.SukunLoader
import com.logicart.sakinah.core.knowledge.TadabburBlock
import com.logicart.sakinah.core.knowledge.TahqiqVerdict
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase51To53KnowledgeAuditTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun `duas has 16 categories including 45 quran_duas_by_juz and 20 prophets_duas and keeps backward compatibility`() {
        val legacy = json.decodeFromString<Dua>(
            """{"id":"legacy","title_ar":"عنوان","arabic":"ربنا آتنا في الدنيا حسنة"}"""
        )
        assertEquals("", legacy.contextAr)
        assertEquals("", legacy.contextEn)

        val categories = DuaLoader.loadAll(context)
        assertEquals(16, categories.size)
        assertEquals(32, categories.first { it.id == "quranic_duas" }.duas.size)

        val quranByJuz = categories.first { it.id == "quran_duas_by_juz" }
        assertEquals(45, quranByJuz.duas.size)
        assertTrue(quranByJuz.descriptionAr.contains("ثناء وذكر"))
        assertTrue(quranByJuz.descriptionAr.contains("المكي/المدني"))
        quranByJuz.duas.forEachIndexed { idx, dua ->
            assertEquals("qj_${idx + 1}", dua.id)
            assertTrue("Missing contextAr on ${dua.id}", dua.contextAr.isNotBlank())
            assertTrue("Missing contextEn on ${dua.id}", dua.contextEn.isNotBlank())
        }
    }

    @Test
    fun `phase 53 islamic info religious accuracy and sanitization hold`() {
        val (_, ramadan) = IslamicInfoLoader.getArticle(context, "muslim_character", "ramadan_dignified_replies")!!
        assertEquals("٢٢ عبارة جارحة… وبدلها رد يليق بالصائم", ramadan.titleAr)
        assertTrue(ramadan.bodyAr.contains("هذا للوعي اللغوي والسلوكي، ولا يُعلّم السب"))
        assertFalse(ramadan.titleAr.contains("شتيمة"))
        assertFalse(ramadan.titleAr.contains("مثقفة"))

        val (_, dignified) = IslamicInfoLoader.getArticle(context, "muslim_character", "dignified_replies")!!
        assertEquals("الرد بالتي هي أحسن: ألفاظ جارحة قديمة وبدائل راقية", dignified.titleAr)
        assertFalse(dignified.bodyAr.contains("درجة الوقاحة"))
        assertFalse(dignified.bodyAr.contains("قاموس السب"))
        assertFalse(dignified.bodyAr.contains("شتيمة مثقفة"))

        val (_, tasbih) = IslamicInfoLoader.getArticle(context, "adhkar_info", "tasbih_fadl")!!
        assertFalse(tasbih.bodyAr.contains("سبحانك وبحمدك لا إله إلا أنت"))
        assertTrue(tasbih.bodyAr.contains("سُبْحَانَكَ اللَّهُمَّ رَبَّنَا وَبِحَمْدِكَ"))
        assertTrue(tasbih.bodyAr.contains("موقوف"))

        val (_, pork) = IslamicInfoLoader.getArticle(context, "food_drink", "pork_prohibition")!!
        assertTrue(pork.bodyAr.contains("البقرة: 173"))
        assertTrue(pork.bodyAr.contains("المائدة: 3"))
        assertTrue(pork.bodyAr.contains("الأنعام: 145"))
        assertTrue(pork.bodyAr.contains("النحل: 115"))
        assertFalse(pork.bodyAr.contains("سبعي"))
        assertTrue(pork.bodyAr.contains("قمام/يأكل كل شيء"))
        assertTrue(pork.bodyAr.contains("تُذكر للاستئناس"))

        val (_, marriage) = IslamicInfoLoader.getArticle(context, "family_marriage", "simple_marriage")!!
        assertTrue(marriage.bodyAr.contains("أعظم النساء بركة أيسرهن مؤنة"))
        assertTrue(marriage.bodyAr.contains("اللهم بارك لهما، وبارك عليهما، واجمع بينهما في خير"))

        val (_, dates) = IslamicInfoLoader.getArticle(context, "food_drink", "dates_benefits")!!
        assertTrue(dates.bodyAr.contains("صحيح مسلم"))
        assertTrue(dates.referenceAr.contains("صحيح مسلم"))

        val (_, dastur) = IslamicInfoLoader.getArticle(context, "family_marriage", "dastur_al_bayt")!!
        assertTrue(dastur.bodyAr.contains("لا يثبت فيه حديث صريح"))
    }

    @Test
    fun `phase 52 and 53 tahqiq and history accuracy checks hold`() {
        KnowledgeLoader.clearCacheForTests()

        val arab = KnowledgeLoader.loadTahqiq(context, "arab_world_facts")!!
        assertEquals(TahqiqVerdict.MIXED, arab.verdict)
        assertTrue(arab.intro.contains("هذه المعلومات تحتاج تحريراً؛ لا تُنشر كحقائق مطلقة."))
        val totalItems = arab.sections.sumOf { it.items.size }
        assertEquals(17, totalItems)

        val istithmar = KnowledgeLoader.loadTahqiq(context, "istithmar_aldhanb")!!
        val sec3 = istithmar.sections.first { it.heading.contains("ثالثاً") }
        assertTrue(sec3.items.any { it.note.contains("أبو داود (1518)") })
        assertTrue(sec3.items.any { it.note.contains("لم يثبت بهذا اللفظ حديث مرفوع") })

        val alfaz = KnowledgeLoader.loadTahqiq(context, "alfaz_sharia")!!
        val sec2Alfaz = alfaz.sections.first { it.heading.contains("ثانياً") }
        assertTrue(sec2Alfaz.items.any { it.note.contains("آل عمران: 73") })
        assertTrue(sec2Alfaz.items.any { it.note.contains("الأنبياء: 20") })

        val whiteDays = KnowledgeLoader.loadTahqiq(context, "white_days")!!
        assertTrue(whiteDays.sections.first().items.first().note.contains("رواه أحمد وأبو داود والنسائي"))

        val fiveLaws = KnowledgeLoader.loadTahqiq(context, "five_laws_quran")!!
        assertTrue(fiveLaws.sections[1].items.first().note.contains("يرويه أحمد في المسند، ومختلف في ثبوته"))
        assertTrue(fiveLaws.sections[1].items.first().note.contains("وفي إسناده كلام"))

        val imams = HistoryLoader.getArticle(context, "national", "egypt_haram_imams")!!
        assertTrue(imams.bodyAr.contains("التواريخ والأرقام مستأنسة من مصادر تاريخية محلية وتحتاج تدقيقاً إضافياً."))
    }

    @Test
    fun `phase 53 sukun literary quotes are preserved and neutrally labeled`() {
        val decoded = json.decodeFromString<TadabburBlock>("""{"type":"quote","style":"literary","text":"مثال"}""")
        assertEquals("literary", decoded.style)

        val purity = SukunLoader.loadEntry(context, "purity_recovery")!!
        val purityRaw = purity.toString()
        assertFalse(purityRaw.contains("بورن"))
        assertTrue(purityRaw.contains("رواه الترمذي"))

        val love = SukunLoader.loadEntry(context, "love_and_naseeb")!!
        val loveQuotes = love.blocks.filter { it.type == "quote" }
        assertEquals(2, loveQuotes.size)
        assertTrue(loveQuotes.all { it.style == "literary" })
        assertTrue(loveQuotes.any { it.text.contains("عنتر وعبلة") && it.text.contains("قيس وليلى") && it.text.contains("روميو وجولييت") })
        assertTrue(loveQuotes.any { it.text.contains("مُرّ") && it.text.contains("طين") && it.text.contains("تُب") })
        assertTrue(love.blocks.toString().contains("دعاء جامع بمعناه — ليس حديثاً مرفوعاً"))

        val thoughts = SukunLoader.loadEntry(context, "thoughts_are_guests")!!
        assertTrue(thoughts.sourceListAr.any { it.contains("The Body Keeps the Score") && it.contains("مرجع نفسي/علمي") })
        assertFalse(thoughts.sourceListAr.any { it.contains("ليست أحاديث") })

        val khulasat = SukunLoader.loadEntry(context, "khulasat_qalb")!!
        assertTrue(khulasat.sourceListAr.any { it.contains("خواطر أدبية معاصرة") })

        val friend = SukunLoader.loadEntry(context, "the_friend_who_taught_me")!!
        assertTrue(friend.sourceListAr.any { it.contains("خواطر أدبية معاصرة") })

        val qimma = SukunLoader.loadEntry(context, "qimma_qum")!!
        assertTrue(qimma.sourceListAr.any { it.contains("تأملات أدبية") })

        val ten = SukunLoader.loadEntry(context, "ten_words")!!
        assertTrue(ten.sourceListAr.any { it.contains("خواطر أدبية معاصرة") })
    }

    @Test
    fun `phase 54 hayya_thuban, sukun expansions, righteous_spouses, and waqfas load with strict accuracy`() {
        KnowledgeLoader.clearCacheForTests()
        SukunLoader.clearCacheForTests()

        val hayya = KnowledgeLoader.loadTadabbur(context, "hayya_thuban")!!
        assertEquals(listOf(20, 26, 7), hayya.surahRefs)
        val hayyaVerses = hayya.sections.flatMap { it.blocks }.filter { it.type == "verse" }
        assertTrue("Expected at least 7 verses in hayya_thuban", hayyaVerses.size >= 7)
        assertTrue(hayyaVerses.all { it.text.isNotBlank() && it.surah != null && it.ayah != null })
        val hayyaText = hayya.sections.toString()
        assertTrue(hayyaText.contains("تنبيه منهجي"))
        assertTrue(hayyaText.contains("د. زغلول النجار"))

        val index = SukunLoader.loadIndex(context)
        val cats = index.map { it.categoryAr }.distinct()
        assertTrue(cats.contains("تأملات اجتماعية"))
        assertTrue(cats.contains("حكم وأدب"))

        val whoWills = SukunLoader.loadEntry(context, "who_wills_do")!!
        assertTrue(whoWills.blocks.toString().contains("للاستئناس"))
        assertTrue(whoWills.blocks.toString().contains("نور الوجه"))

        val age = SukunLoader.loadEntry(context, "age_20_30")!!
        assertEquals("تأملات اجتماعية", age.categoryAr)
        assertTrue(age.blocks.toString().contains("ناسا/أبولو"))
        assertTrue(age.blocks.toString().contains("د. عصام حجي"))

        val wisdoms = SukunLoader.loadEntry(context, "eight_wisdoms")!!
        assertEquals("حكم وأدب", wisdoms.categoryAr)
        assertTrue(wisdoms.blocks.toString().contains("ليست أحاديث نبوية"))

        val mosquito = SukunLoader.loadEntry(context, "mosquito_sign")!!
        assertEquals("تأملات في الخلق", mosquito.categoryAr)
        val mosquitoText = mosquito.blocks.toString()
        assertTrue(mosquitoText.contains("للاستئناس"))
        assertTrue(mosquitoText.contains("تقديريًا"))
        assertTrue(mosquitoText.contains("تصحيح علمي"))

        val (_, spouses) = IslamicInfoLoader.getArticle(context, "family_marriage", "righteous_spouses")!!
        assertTrue(spouses.bodyAr.contains("(نص أدبي/خاطرة)"))
        assertTrue(spouses.bodyAr.contains("خَيْرُكُمْ خَيْرُكُمْ لِأَهْلِهِ"))
        assertTrue(spouses.bodyAr.contains("الدُّنْيَا مَتَاعٌ"))
        assertTrue(spouses.bodyAr.contains("بعض الفقرات هنا أدبية/عاطفية"))

        (73..85).forEach { num ->
            val w = KnowledgeLoader.loadWaqfa(context, "waqfa_$num")
            assertNotNull("Missing waqfa_$num", w)
        }
    }

    @Test
    fun `phase 55 tahqiq, sukun, prophets_duas, and waqfas pass strict verification and labeling`() {
        KnowledgeLoader.clearCacheForTests()
        SukunLoader.clearCacheForTests()

        val ali = KnowledgeLoader.loadTahqiq(context, "ali_wasiyyas")!!
        assertEquals(TahqiqVerdict.MIXED, ali.verdict)
        val aliRaw = ali.toString()
        assertTrue(aliRaw.contains("المرجعية: القرآن والسنة الصحيحة؛ لا تُنسب للنبي ﷺ إلا ما ثبت؛ وما لم يثبت يُقال 'لا يثبت'."))
        assertTrue(aliRaw.contains("مكذوب") || aliRaw.contains("لا أصل له"))

        val zina = KnowledgeLoader.loadTahqiq(context, "zina_claims")!!
        assertEquals(TahqiqVerdict.MIXED, zina.verdict)
        val zinaRaw = zina.toString()
        assertTrue(zinaRaw.contains("أكثره مواعظ بلا سند، وبعضه ضعيف أو موضوع"))
        assertTrue(zinaRaw.contains("مَنْ حَدَّثَ عَنِّي حَدِيثًا وَهُوَ يَرَى أَنَّهُ كَذِبٌ"))
        val zinaVerses = zina.sections.flatMap { it.items }.mapNotNull { it.verse }
        assertEquals(4, zinaVerses.size)

        val stories = SukunLoader.loadEntry(context, "best_women_stories")!!
        assertEquals("قصص وعبر", stories.categoryAr)
        val storiesRaw = stories.toString()
        assertFalse("Must never contain offensive phrase", storiesRaw.contains("فقد خرج أغلبهم"))
        assertTrue(storiesRaw.contains("قصة المرأة التي سألت النبي ﷺ عن الخروج من الدين بشعرة — لا أصل لها"))
        assertTrue(storiesRaw.contains("يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ"))
        assertTrue(storiesRaw.contains("قول أدبي/حكمة"))
        assertTrue(storiesRaw.contains("قصة أدبية/إسرائيلية لا تثبت"))
        assertTrue(storiesRaw.contains("أثر/حكمة منسوبة لا تثبت"))

        val categories = DuaLoader.loadAll(context)
        val allDuaIds = categories.flatMap { it.duas }.map { it.id }
        assertEquals("Duplicate Dua IDs detected", allDuaIds.size, allDuaIds.distinct().size)

        val prophets = categories.first { it.id == "prophets_duas" }
        assertEquals(20, prophets.duas.size)
        assertTrue(prophets.descriptionAr.contains("بعض الآيات ثناء وذكر، تُقال دعاءً"))
        prophets.duas.forEachIndexed { idx, dua ->
            assertEquals("pd_${idx + 1}", dua.id)
            assertTrue("Missing arabic on ${dua.id}", dua.arabic.isNotBlank())
            assertTrue("Missing translationEn on ${dua.id}", dua.translationEn.isNotBlank())
            assertTrue("Missing referenceAr on ${dua.id}", dua.referenceAr.isNotBlank())
            assertTrue("Missing contextAr on ${dua.id}", dua.contextAr.isNotBlank())
        }
        val pd19 = prophets.duas.first { it.id == "pd_19" }
        assertTrue(pd19.contextAr.contains("ليس دعاءً بصيغة الطلب، لكنه شكوى لله وتوجه إليه"))

        val rules = SukunLoader.loadEntry(context, "sixteen_rules")!!
        assertEquals("حكم وأدب", rules.categoryAr)
        val rulesRaw = rules.toString()
        assertTrue(rulesRaw.contains("مثل/حكمة"))
        assertTrue(rulesRaw.contains("يُروى/حكمة"))
        assertTrue(rulesRaw.contains("البخاري"))

        val enemy = SukunLoader.loadEntry(context, "real_enemy")!!
        assertEquals("تطوير الذات", enemy.categoryAr)
        assertTrue(enemy.toString().contains("هذه تأملات تنموية معاصرة — ليست أحاديث نبوية."))

        (57..63).forEach { n ->
            assertNotNull("Missing sukun_short_$n", SukunLoader.loadEntry(context, "sukun_short_$n"))
        }
        (86..98).forEach { n ->
            assertNotNull("Missing waqfa_$n", KnowledgeLoader.loadWaqfa(context, "waqfa_$n"))
        }
    }

    @Test
    fun `phase 56 tahqiq, heroes history, aql_qalb, short sukun, and waqfas pass strict verification`() {
        KnowledgeLoader.clearCacheForTests()
        SukunLoader.clearCacheForTests()

        val quranClaims = KnowledgeLoader.loadTahqiq(context, "quran_info_claims")!!
        assertEquals(TahqiqVerdict.MIXED, quranClaims.verdict)
        val qRaw = quranClaims.toString()
        assertFalse("6,616 must be removed", qRaw.contains("6,616") || qRaw.contains("6616") || qRaw.contains("٦,٦١٦"))
        assertTrue(qRaw.contains("PARTIAL/HASSAN"))
        assertTrue(qRaw.contains("حروف مقطعة"))
        assertTrue(qRaw.contains("٦,٢٣٦"))
        assertTrue(quranClaims.sections.flatMap { it.items }.any { it.verse?.surah == 49 && it.verse?.ayah == 6 })

        val heroes = HistoryLoader.getCategory(context, "heroes")!!
        assertEquals("military_tech", heroes.icon)
        val ikrimah = HistoryLoader.getArticle(context, "heroes", "ikrimah_yarmouk")!!
        assertTrue(ikrimah.bodyAr.contains("تحتاج تدقيقًا"))
        assertTrue(ikrimah.bodyAr.contains("نحو أربعمائة"))
        assertTrue(ikrimah.bodyAr.contains("يُروى في كتب السير"))
        assertFalse(ikrimah.bodyAr.contains("ابن عمه"))
        assertTrue(ikrimah.sourceAr.contains("ابن كثير") && ikrimah.sourceAr.contains("الطبري"))

        val sky = KnowledgeLoader.loadTahqiq(context, "sky_doors_times")!!
        assertEquals(TahqiqVerdict.MIXED, sky.verdict)
        val skyRaw = sky.toString()
        assertTrue(skyRaw.contains("الأحاديث في هذا الباب منها الصحيح والحسن والضعيف"))
        assertTrue(skyRaw.contains("الثلث الأخير من الليل"))
        assertTrue(skyRaw.contains("وليس ضماناً لقبول كل دعاء"))

        val ruqyah = KnowledgeLoader.loadTahqiq(context, "ruqyah_7_times")!!
        assertEquals(TahqiqVerdict.MIXED, ruqyah.verdict)
        val ruqyahRaw = ruqyah.toString()
        assertTrue(ruqyahRaw.contains("WEAK / NO_EVIDENCE"))
        assertTrue(ruqyahRaw.contains("مَنْ أَحْدَثَ فِي أَمْرِنَا هَذَا مَا لَيْسَ فِيهِ فَهُوَ رَدٌّ"))
        assertTrue(ruqyahRaw.contains("الرقية ليست بديلاً عن العلاج الطبي"))
        assertTrue(ruqyah.sections.flatMap { it.items }.any { it.verse?.surah == 10 && it.verse?.ayah == 81 })
        assertTrue(ruqyah.sections.flatMap { it.items }.any { it.verse?.surah == 25 && it.verse?.ayah == 23 })

        val aql = SukunLoader.loadEntry(context, "aql_qalb")!!
        assertEquals("تطوير الذات", aql.categoryAr)
        assertTrue(aql.blocks.toString().contains("خاطرة أدبية/تأملات تربوية معاصرة — ليست أحاديث نبوية."))

        val fasting = KnowledgeLoader.loadTahqiq(context, "fasting_health")!!
        assertEquals(TahqiqVerdict.MIXED, fasting.verdict)
        val fastingRaw = fasting.toString()
        assertTrue(fastingRaw.contains("أولية/محدودة"))
        assertTrue(fastingRaw.contains("المرضى والحوامل والمرضعات"))
        assertTrue(fastingRaw.contains("الترمذي"))
        assertTrue(fastingRaw.contains("آية للتدبر العام، وليست دليلًا خاصًا على الصيام"))
        assertTrue(fasting.sections.flatMap { it.items }.any { it.verse?.surah == 55 && it.verse?.ayah == 13 })

        (64..70).forEach { n ->
            assertNotNull("Missing sukun_short_$n", SukunLoader.loadEntry(context, "sukun_short_$n"))
        }
        (99..110).forEach { n ->
            assertNotNull("Missing waqfa_$n", KnowledgeLoader.loadWaqfa(context, "waqfa_$n"))
        }
    }
}
