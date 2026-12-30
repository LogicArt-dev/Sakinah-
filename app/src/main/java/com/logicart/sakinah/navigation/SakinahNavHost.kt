package com.logicart.sakinah.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.logicart.sakinah.feature.athkar.AthkarCategoriesScreen
import com.logicart.sakinah.feature.athkar.AthkarDetailScreen
import com.logicart.sakinah.feature.duas.DuaDetailScreen
import com.logicart.sakinah.feature.duas.DuasCategoriesScreen
import com.logicart.sakinah.feature.duas.DuasListScreen
import com.logicart.sakinah.feature.fasting.VoluntaryFastingScreen
import com.logicart.sakinah.feature.hadith.HadithDetailScreen
import com.logicart.sakinah.feature.hadith.HadithListScreen
import com.logicart.sakinah.feature.hadith.NawawiListScreen
import com.logicart.sakinah.feature.hadith.QudsiListScreen
import com.logicart.sakinah.feature.hadith.RiyadChapterHadithsScreen
import com.logicart.sakinah.feature.hadith.RiyadChaptersScreen
import com.logicart.sakinah.feature.hadith.SahihCollectionScreen
import com.logicart.sakinah.feature.history.HistoryArticlesScreen
import com.logicart.sakinah.feature.history.HistoryCategoriesScreen
import com.logicart.sakinah.feature.history.HistoryDetailScreen
import com.logicart.sakinah.feature.home.HomeScreen
import com.logicart.sakinah.core.islamicinfo.IslamicInfoLoader
import com.logicart.sakinah.core.knowledge.KnowledgeSearchItem
import com.logicart.sakinah.feature.islamicinfo.IllustratedLessonDetailScreen
import com.logicart.sakinah.feature.islamicinfo.IllustratedLessonsListScreen
import com.logicart.sakinah.feature.islamicinfo.IslamicInfoArticlesScreen
import com.logicart.sakinah.feature.islamicinfo.IslamicInfoCategoriesScreen
import com.logicart.sakinah.feature.islamicinfo.IslamicInfoDetailScreen
import com.logicart.sakinah.feature.knowledge.JourneyDayScreen
import com.logicart.sakinah.feature.knowledge.JourneyDetailScreen
import com.logicart.sakinah.feature.knowledge.JourneyListScreen
import com.logicart.sakinah.feature.knowledge.KnowledgeCardScreen
import com.logicart.sakinah.feature.knowledge.KnowledgeHubScreen
import com.logicart.sakinah.feature.knowledge.SukunDetailScreen
import com.logicart.sakinah.feature.knowledge.SukunListScreen
import com.logicart.sakinah.feature.knowledge.TadabburDetailScreen
import com.logicart.sakinah.feature.knowledge.TadabburListScreen
import com.logicart.sakinah.feature.knowledge.TahqiqDetailScreen
import com.logicart.sakinah.feature.knowledge.TahqiqListScreen
import com.logicart.sakinah.feature.knowledge.WaqfaDetailScreen
import com.logicart.sakinah.feature.qibla.QiblaScreen
import com.logicart.sakinah.feature.ruqyah.RuqyahPlayerScreen
import com.logicart.sakinah.feature.quran.QuranBookmarksScreen
import com.logicart.sakinah.feature.quran.QuranJuzListScreen
import com.logicart.sakinah.feature.quran.QuranPageScreen
import com.logicart.sakinah.feature.quran.ShareImageScreen
import com.logicart.sakinah.feature.quran.SurahListScreen
import com.logicart.sakinah.feature.quran.SurahReadingScreen
import com.logicart.sakinah.feature.ramadan.RamadanImsakiyyaScreen
import com.logicart.sakinah.feature.settings.ContentManagementScreen
import com.logicart.sakinah.feature.settings.FridaySettingsScreen
import com.logicart.sakinah.feature.settings.PackDiagnosticsScreen
import com.logicart.sakinah.feature.settings.PerPrayerSettingsScreen
import com.logicart.sakinah.feature.settings.SettingsScreen
import com.logicart.sakinah.feature.stories.StoriesListScreen
import com.logicart.sakinah.feature.stories.StoryDetailScreen
import com.logicart.sakinah.feature.tasbih.TasbihScreen

const val ROUTE_ATHKAR_DETAIL = "athkar_detail/{categoryId}"
const val ROUTE_QURAN_SURAH = "quran_surah/{surahNumber}?ayah={ayahNumber}"
const val ROUTE_QURAN_PAGE = "quran_page/{initialPage}"
const val ROUTE_QURAN_BOOKMARKS = "quran_bookmarks"
const val ROUTE_QURAN_JUZ_LIST = "quran_juz_list"
const val ROUTE_SHARE_IMAGE = "share_image/{surahNumber}/{ayahNumber}"
const val ROUTE_SHARE_IMAGE_HADITH = "share_image_hadith/{source}/{id}"
const val ROUTE_SHARE_IMAGE_DHIKR = "share_image_dhikr/{categoryId}/{itemId}"
const val ROUTE_QIBLA = "qibla"
const val ROUTE_HADITH_LIST = "hadith_list"
const val ROUTE_HADITH_NAWAWI = "hadith_nawawi"
const val ROUTE_HADITH_QUDSI = "hadith_qudsi"
const val ROUTE_HADITH_RIYAD = "hadith_riyad"
const val ROUTE_HADITH_RIYAD_CHAPTER = "hadith_riyad_chapter/{chapterId}"
const val ROUTE_HADITH_DETAIL = "hadith_detail/{source}/{id}"
const val ROUTE_STORIES_LIST = "stories_list"
const val ROUTE_STORY_DETAIL = "story/{storyId}"
const val ROUTE_ISLAMIC_INFO = "islamic_info"
const val ROUTE_ISLAMIC_INFO_CATEGORY = "islamic_info_category/{categoryId}"
const val ROUTE_ISLAMIC_INFO_ARTICLE = "islamic_info_article/{categoryId}/{articleId}"
const val ROUTE_ILLUSTRATED_LESSONS = "illustrated_lessons"
const val ROUTE_ILLUSTRATED_LESSON_DETAIL = "illustrated_lessons_detail/{lessonId}"
const val ROUTE_DUAS = "duas"
const val ROUTE_DUAS_CATEGORY = "duas_category/{categoryId}"
const val ROUTE_DUA_DETAIL = "dua_detail/{categoryId}/{duaId}"
const val ROUTE_HISTORY = "history"
const val ROUTE_HISTORY_CATEGORY = "history_category/{categoryId}"
const val ROUTE_HISTORY_ARTICLE = "history_article/{categoryId}/{articleId}"
const val ROUTE_PRAYER_SETTINGS = "prayer_settings/{prayerName}"
const val ROUTE_RAMADAN_IMSAKIYYA = "ramadan_imsakiyya"
const val ROUTE_HADITH_BUKHARI = "hadith_bukhari"
const val ROUTE_HADITH_MUSLIM = "hadith_muslim"
const val ROUTE_HADITH_ABUDAWUD = "hadith_abudawud"
const val ROUTE_HADITH_TIRMIDHI = "hadith_tirmidhi"
const val ROUTE_HADITH_NASAI = "hadith_nasai"
const val ROUTE_HADITH_IBNMAJAH = "hadith_ibnmajah"
const val ROUTE_TASBIH = "tasbih"
const val ROUTE_FRIDAY_SETTINGS = "friday_settings"
const val ROUTE_VOLUNTARY_FASTING = "voluntary_fasting"
const val ROUTE_RUQYAH = "ruqyah"
const val ROUTE_KNOWLEDGE_HUB = "knowledge_hub"
const val ROUTE_TADABBUR_LIST = "tadabbur_list"
const val ROUTE_TADABBUR_DETAIL = "tadabbur_detail/{id}"
const val ROUTE_TAHQIQ_LIST = "tahqiq_list"
const val ROUTE_TAHQIQ_DETAIL = "tahqiq_detail/{id}"
const val ROUTE_JOURNEY_LIST = "journey_list"
const val ROUTE_JOURNEY_DETAIL = "journey_detail/{id}"
const val ROUTE_JOURNEY_DAY = "journey_day/{journeyId}/{dayNumber}"
const val ROUTE_WAQFA_DETAIL = "waqfa_detail/{id}"
const val ROUTE_KNOWLEDGE_CARD = "knowledge_card/{type}/{id}"
const val ROUTE_SUKUN_LIST = "sukun_list"
const val ROUTE_SUKUN_DETAIL = "sukun_detail/{id}"
const val ROUTE_CONTENT_MANAGEMENT = "content_management"
const val ROUTE_PACK_DIAGNOSTICS = "pack_diagnostics"

@Composable
fun SakinahNavHost(navController: NavHostController) {
    val openKnowledgeItem: (KnowledgeSearchItem) -> Unit = { item ->
        when (item) {
            is KnowledgeSearchItem.TadabburMatch ->
                navController.navigate("tadabbur_detail/${Uri.encode(item.entry.id)}")
            is KnowledgeSearchItem.TahqiqMatch ->
                navController.navigate("tahqiq_detail/${Uri.encode(item.entry.id)}")
            is KnowledgeSearchItem.SukunMatch ->
                navController.navigate("sukun_detail/${Uri.encode(item.entry.id)}")
            is KnowledgeSearchItem.JourneyMatch ->
                navController.navigate("journey_detail/${Uri.encode(item.entry.id)}")
            is KnowledgeSearchItem.WaqfaMatch ->
                navController.navigate("waqfa_detail/${Uri.encode(item.entry.id)}")
        }
    }
    val openKnowledgeTarget: (String, String) -> Unit = { type, id ->
        when (type.lowercase()) {
            "tadabbur" -> navController.navigate("tadabbur_detail/${Uri.encode(id)}")
            "tahqiq" -> navController.navigate("tahqiq_detail/${Uri.encode(id)}")
            "sukun" -> navController.navigate("sukun_detail/${Uri.encode(id)}")
            "islamic_info" -> {
                val categoryId = IslamicInfoLoader.findCategoryForArticle(navController.context, id)
                if (!categoryId.isNullOrBlank()) {
                    navController.navigate(
                        "islamic_info_article/${Uri.encode(categoryId)}/${Uri.encode(id)}"
                    )
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = SakinahDestination.HOME.route
    ) {
        composable(SakinahDestination.HOME.route) {
            HomeScreen(navController = navController)
        }
        composable(SakinahDestination.QURAN.route) {
            SurahListScreen(
                onOpenSurah = { surahNumber, ayahNumber ->
                    navController.navigate("quran_surah/$surahNumber?ayah=$ayahNumber")
                },
                onOpenPage = { pageNumber ->
                    navController.navigate("quran_page/$pageNumber")
                },
                onOpenBookmarks = {
                    navController.navigate(ROUTE_QURAN_BOOKMARKS)
                },
                onOpenJuzList = {
                    navController.navigate(ROUTE_QURAN_JUZ_LIST)
                }
            )
        }
        composable(ROUTE_QURAN_BOOKMARKS) {
            QuranBookmarksScreen(
                onBack = { navController.popBackStack() },
                onNavigateToAyah = { surah, ayah ->
                    navController.navigate("quran_surah/$surah?ayah=$ayah")
                }
            )
        }
        composable(ROUTE_QURAN_JUZ_LIST) {
            QuranJuzListScreen(
                onBack = { navController.popBackStack() },
                onSelectJuz = { juz ->
                    navController.navigate("quran_surah/${juz.startSurah}?ayah=${juz.startAyah}")
                }
            )
        }
        composable(
            route = ROUTE_QURAN_SURAH,
            arguments = listOf(
                navArgument("surahNumber") { type = NavType.IntType },
                navArgument("ayahNumber") {
                    type = NavType.IntType
                    defaultValue = 1
                }
            )
        ) {
            SurahReadingScreen(
                onBack = { navController.popBackStack() },
                onNavigateToShareImage = { surahNum, ayahNum ->
                    navController.navigate("share_image/$surahNum/$ayahNum")
                },
                onSwitchToPageView = { pageNumber ->
                    navController.navigate("quran_page/$pageNumber") {
                        popUpTo(ROUTE_QURAN_SURAH) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onOpenSurahAyah = { surahNum, ayahNum ->
                    navController.navigate("quran_surah/$surahNum?ayah=$ayahNum") {
                        popUpTo(ROUTE_QURAN_SURAH) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onOpenTadabbur = { tadabburId ->
                    navController.navigate("tadabbur_detail/${Uri.encode(tadabburId)}")
                }
            )
        }
        composable(
            route = ROUTE_QURAN_PAGE,
            arguments = listOf(navArgument("initialPage") { type = NavType.IntType })
        ) { backStackEntry ->
            val initialPage = backStackEntry.arguments?.getInt("initialPage") ?: 1
            QuranPageScreen(
                initialPage = initialPage,
                onBack = { navController.popBackStack() },
                onSwitchToAyahView = { surahNumber, ayahNumber ->
                    navController.navigate("quran_surah/$surahNumber?ayah=$ayahNumber") {
                        popUpTo(ROUTE_QURAN_PAGE) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onShareAyah = { surahNumber, ayahNumber ->
                    navController.navigate("share_image/$surahNumber/$ayahNumber")
                }
            )
        }
        composable(
            route = ROUTE_SHARE_IMAGE,
            arguments = listOf(
                navArgument("surahNumber") { type = NavType.IntType },
                navArgument("ayahNumber") { type = NavType.IntType }
            )
        ) {
            ShareImageScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = ROUTE_SHARE_IMAGE_HADITH,
            arguments = listOf(
                navArgument("source") { type = NavType.StringType },
                navArgument("id") { type = NavType.IntType }
            )
        ) {
            ShareImageScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = ROUTE_SHARE_IMAGE_DHIKR,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.StringType },
                navArgument("itemId") { type = NavType.StringType }
            )
        ) {
            ShareImageScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(SakinahDestination.ATHKAR.route) {
            AthkarCategoriesScreen(
                onCategoryClick = { category ->
                    navController.navigate("athkar_detail/${category.id}")
                }
            )
        }
        composable(
            route = ROUTE_ATHKAR_DETAIL,
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { backStackEntry ->
            val categoryId = Uri.decode(backStackEntry.arguments?.getString("categoryId").orEmpty())
            AthkarDetailScreen(
                onBack = { navController.popBackStack() },
                onShareAsImage = { item ->
                    navController.navigate(
                        "share_image_dhikr/${Uri.encode(categoryId)}/${Uri.encode(item.id)}"
                    )
                }
            )
        }
        composable(SakinahDestination.SETTINGS.route) {
            SettingsScreen(
                onOpenPrayerSettings = { prayer ->
                    navController.navigate("prayer_settings/${prayer.name}")
                },
                onOpenFridaySettings = {
                    navController.navigate(ROUTE_FRIDAY_SETTINGS)
                },
                onOpenVoluntaryFasting = {
                    navController.navigate(ROUTE_VOLUNTARY_FASTING)
                },
                onOpenContentManagement = {
                    navController.navigate(ROUTE_CONTENT_MANAGEMENT)
                }
            )
        }
        composable(ROUTE_CONTENT_MANAGEMENT) {
            ContentManagementScreen(
                onBack = { navController.popBackStack() },
                onOpenDiagnostics = { navController.navigate(ROUTE_PACK_DIAGNOSTICS) }
            )
        }
        composable(ROUTE_PACK_DIAGNOSTICS) {
            PackDiagnosticsScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = ROUTE_PRAYER_SETTINGS,
            arguments = listOf(navArgument("prayerName") { type = NavType.StringType })
        ) {
            PerPrayerSettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_FRIDAY_SETTINGS) {
            FridaySettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_RAMADAN_IMSAKIYYA) {
            RamadanImsakiyyaScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_QIBLA) {
            QiblaScreen(
                onBack = { navController.popBackStack() },
                onOpenSettings = {
                    navController.navigate(SakinahDestination.SETTINGS.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
        composable(ROUTE_HADITH_LIST) {
            HadithListScreen(
                onBack = { navController.popBackStack() },
                onOpenNawawi = { navController.navigate(ROUTE_HADITH_NAWAWI) },
                onOpenQudsi = { navController.navigate(ROUTE_HADITH_QUDSI) },
                onOpenRiyad = { navController.navigate(ROUTE_HADITH_RIYAD) },
                onOpenBukhari = { navController.navigate(ROUTE_HADITH_BUKHARI) },
                onOpenMuslim = { navController.navigate(ROUTE_HADITH_MUSLIM) },
                onOpenAbuDawud = { navController.navigate(ROUTE_HADITH_ABUDAWUD) },
                onOpenTirmidhi = { navController.navigate(ROUTE_HADITH_TIRMIDHI) },
                onOpenNasai = { navController.navigate(ROUTE_HADITH_NASAI) },
                onOpenIbnMajah = { navController.navigate(ROUTE_HADITH_IBNMAJAH) }
            )
        }
        composable(ROUTE_HADITH_BUKHARI) {
            SahihCollectionScreen(
                source = "bukhari",
                onBack = { navController.popBackStack() },
                onOpenHadith = { id ->
                    navController.navigate("hadith_detail/bukhari/$id")
                }
            )
        }
        composable(ROUTE_HADITH_MUSLIM) {
            SahihCollectionScreen(
                source = "muslim",
                onBack = { navController.popBackStack() },
                onOpenHadith = { id ->
                    navController.navigate("hadith_detail/muslim/$id")
                }
            )
        }
        composable(ROUTE_HADITH_ABUDAWUD) {
            SahihCollectionScreen(
                source = "abudawud",
                onBack = { navController.popBackStack() },
                onOpenHadith = { id ->
                    navController.navigate("hadith_detail/abudawud/$id")
                }
            )
        }
        composable(ROUTE_HADITH_TIRMIDHI) {
            SahihCollectionScreen(
                source = "tirmidhi",
                onBack = { navController.popBackStack() },
                onOpenHadith = { id ->
                    navController.navigate("hadith_detail/tirmidhi/$id")
                }
            )
        }
        composable(ROUTE_HADITH_NASAI) {
            SahihCollectionScreen(
                source = "nasai",
                onBack = { navController.popBackStack() },
                onOpenHadith = { id ->
                    navController.navigate("hadith_detail/nasai/$id")
                }
            )
        }
        composable(ROUTE_HADITH_IBNMAJAH) {
            SahihCollectionScreen(
                source = "ibnmajah",
                onBack = { navController.popBackStack() },
                onOpenHadith = { id ->
                    navController.navigate("hadith_detail/ibnmajah/$id")
                }
            )
        }
        composable(ROUTE_HADITH_NAWAWI) {
            NawawiListScreen(
                onBack = { navController.popBackStack() },
                onOpenHadith = { number ->
                    navController.navigate("hadith_detail/nawawi/$number")
                }
            )
        }
        composable(ROUTE_HADITH_QUDSI) {
            QudsiListScreen(
                onBack = { navController.popBackStack() },
                onOpenHadith = { number ->
                    navController.navigate("hadith_detail/qudsi/$number")
                }
            )
        }
        composable(ROUTE_HADITH_RIYAD) {
            RiyadChaptersScreen(
                onBack = { navController.popBackStack() },
                onOpenChapter = { chapterId ->
                    navController.navigate("hadith_riyad_chapter/$chapterId")
                },
                onOpenHadith = { number ->
                    navController.navigate("hadith_detail/riyad/$number")
                }
            )
        }
        composable(
            route = ROUTE_HADITH_RIYAD_CHAPTER,
            arguments = listOf(navArgument("chapterId") { type = NavType.IntType })
        ) { backStackEntry ->
            val chapterId = backStackEntry.arguments?.getInt("chapterId") ?: 0
            RiyadChapterHadithsScreen(
                chapterId = chapterId,
                onBack = { navController.popBackStack() },
                onOpenHadith = { number ->
                    navController.navigate("hadith_detail/riyad/$number")
                }
            )
        }
        composable(
            route = ROUTE_HADITH_DETAIL,
            arguments = listOf(
                navArgument("source") { type = NavType.StringType },
                navArgument("id") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val source = backStackEntry.arguments?.getString("source").orEmpty()
            val id = backStackEntry.arguments?.getInt("id") ?: 1
            HadithDetailScreen(
                source = source,
                hadithId = id,
                onBack = { navController.popBackStack() },
                onShareAsImage = {
                    navController.navigate("share_image_hadith/${Uri.encode(source)}/$id")
                }
            )
        }
        composable(ROUTE_STORIES_LIST) {
            StoriesListScreen(
                onBack = { navController.popBackStack() },
                onOpenStory = { storyId ->
                    navController.navigate("story/${Uri.encode(storyId)}")
                }
            )
        }
        composable(
            route = ROUTE_STORY_DETAIL,
            arguments = listOf(navArgument("storyId") { type = NavType.StringType })
        ) { backStackEntry ->
            val storyId = Uri.decode(backStackEntry.arguments?.getString("storyId").orEmpty())
            StoryDetailScreen(
                storyId = storyId,
                onBack = { navController.popBackStack() },
                onReadInQuran = {
                    navController.navigate(SakinahDestination.QURAN.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
        composable(ROUTE_ISLAMIC_INFO) {
            IslamicInfoCategoriesScreen(
                onBack = { navController.popBackStack() },
                onOpenCategory = { categoryId ->
                    navController.navigate("islamic_info_category/${Uri.encode(categoryId)}")
                },
                onOpenIllustratedLessons = {
                    navController.navigate(ROUTE_ILLUSTRATED_LESSONS)
                }
            )
        }
        composable(ROUTE_ILLUSTRATED_LESSONS) {
            IllustratedLessonsListScreen(
                onBack = { navController.popBackStack() },
                onOpenLesson = { lessonId ->
                    navController.navigate("illustrated_lessons_detail/${Uri.encode(lessonId)}")
                }
            )
        }
        composable(
            route = ROUTE_ILLUSTRATED_LESSON_DETAIL,
            arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
        ) { backStackEntry ->
            val lessonId = Uri.decode(backStackEntry.arguments?.getString("lessonId").orEmpty())
            IllustratedLessonDetailScreen(
                lessonId = lessonId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = ROUTE_ISLAMIC_INFO_CATEGORY,
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { backStackEntry ->
            val categoryId = Uri.decode(backStackEntry.arguments?.getString("categoryId").orEmpty())
            IslamicInfoArticlesScreen(
                categoryId = categoryId,
                onBack = { navController.popBackStack() },
                onOpenArticle = { catId, articleId ->
                    navController.navigate(
                        "islamic_info_article/${Uri.encode(catId)}/${Uri.encode(articleId)}"
                    )
                }
            )
        }
        composable(
            route = ROUTE_ISLAMIC_INFO_ARTICLE,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.StringType },
                navArgument("articleId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val categoryId = Uri.decode(backStackEntry.arguments?.getString("categoryId").orEmpty())
            val articleId = Uri.decode(backStackEntry.arguments?.getString("articleId").orEmpty())
            IslamicInfoDetailScreen(
                categoryId = categoryId,
                articleId = articleId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_DUAS) {
            DuasCategoriesScreen(
                onBack = { navController.popBackStack() },
                onOpenCategory = { categoryId ->
                    navController.navigate("duas_category/${Uri.encode(categoryId)}")
                },
                onOpenDua = { categoryId, duaId ->
                    navController.navigate(
                        "dua_detail/${Uri.encode(categoryId)}/${Uri.encode(duaId)}"
                    )
                }
            )
        }
        composable(
            route = ROUTE_DUAS_CATEGORY,
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { backStackEntry ->
            val categoryId = Uri.decode(backStackEntry.arguments?.getString("categoryId").orEmpty())
            DuasListScreen(
                categoryId = categoryId,
                onBack = { navController.popBackStack() },
                onOpenDua = { catId, duaId ->
                    navController.navigate(
                        "dua_detail/${Uri.encode(catId)}/${Uri.encode(duaId)}"
                    )
                }
            )
        }
        composable(
            route = ROUTE_DUA_DETAIL,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.StringType },
                navArgument("duaId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val categoryId = Uri.decode(backStackEntry.arguments?.getString("categoryId").orEmpty())
            val duaId = Uri.decode(backStackEntry.arguments?.getString("duaId").orEmpty())
            DuaDetailScreen(
                categoryId = categoryId,
                duaId = duaId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_HISTORY) {
            HistoryCategoriesScreen(
                onBack = { navController.popBackStack() },
                onOpenCategory = { categoryId ->
                    navController.navigate("history_category/${Uri.encode(categoryId)}")
                }
            )
        }
        composable(
            route = ROUTE_HISTORY_CATEGORY,
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { backStackEntry ->
            val categoryId = Uri.decode(backStackEntry.arguments?.getString("categoryId").orEmpty())
            HistoryArticlesScreen(
                categoryId = categoryId,
                onBack = { navController.popBackStack() },
                onOpenArticle = { catId, articleId ->
                    navController.navigate(
                        "history_article/${Uri.encode(catId)}/${Uri.encode(articleId)}"
                    )
                }
            )
        }
        composable(
            route = ROUTE_HISTORY_ARTICLE,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.StringType },
                navArgument("articleId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val categoryId = Uri.decode(backStackEntry.arguments?.getString("categoryId").orEmpty())
            val articleId = Uri.decode(backStackEntry.arguments?.getString("articleId").orEmpty())
            HistoryDetailScreen(
                categoryId = categoryId,
                articleId = articleId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_TASBIH) {
            TasbihScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_VOLUNTARY_FASTING) {
            VoluntaryFastingScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_RUQYAH) {
            RuqyahPlayerScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_KNOWLEDGE_HUB) {
            KnowledgeHubScreen(
                onBack = { navController.popBackStack() },
                onOpenTadabburList = { navController.navigate(ROUTE_TADABBUR_LIST) },
                onOpenTadabburDetail = { id ->
                    navController.navigate("tadabbur_detail/${Uri.encode(id)}")
                },
                onOpenTahqiqList = { navController.navigate(ROUTE_TAHQIQ_LIST) },
                onOpenTahqiqDetail = { id ->
                    navController.navigate("tahqiq_detail/${Uri.encode(id)}")
                },
                onOpenJourneyList = { navController.navigate(ROUTE_JOURNEY_LIST) },
                onOpenJourneyDetail = { id ->
                    navController.navigate("journey_detail/${Uri.encode(id)}")
                },
                onOpenSukunList = { navController.navigate(ROUTE_SUKUN_LIST) },
                onOpenSukunDetail = { id ->
                    navController.navigate("sukun_detail/${Uri.encode(id)}")
                },
                onOpenWaqfa = { id ->
                    navController.navigate("waqfa_detail/${Uri.encode(id)}")
                }
            )
        }
        composable(ROUTE_TADABBUR_LIST) {
            TadabburListScreen(
                onBack = { navController.popBackStack() },
                onOpenTadabbur = { id ->
                    navController.navigate("tadabbur_detail/${Uri.encode(id)}")
                }
            )
        }
        composable(
            route = ROUTE_TADABBUR_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = Uri.decode(backStackEntry.arguments?.getString("id").orEmpty())
            TadabburDetailScreen(
                id = id,
                onBack = { navController.popBackStack() },
                onShareCard = { cardId ->
                    navController.navigate("knowledge_card/tadabbur/${Uri.encode(cardId)}")
                },
                onReadInQuran = { surahNum ->
                    navController.navigate("quran_surah/$surahNum?ayah=1")
                },
                onOpenRelated = openKnowledgeItem
            )
        }
        composable(ROUTE_TAHQIQ_LIST) {
            TahqiqListScreen(
                onBack = { navController.popBackStack() },
                onOpenTahqiq = { id ->
                    navController.navigate("tahqiq_detail/${Uri.encode(id)}")
                }
            )
        }
        composable(
            route = ROUTE_TAHQIQ_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = Uri.decode(backStackEntry.arguments?.getString("id").orEmpty())
            TahqiqDetailScreen(
                id = id,
                onBack = { navController.popBackStack() },
                onShareCard = { cardId ->
                    navController.navigate("knowledge_card/tahqiq/${Uri.encode(cardId)}")
                },
                onOpenRelated = openKnowledgeItem
            )
        }
        composable(ROUTE_SUKUN_LIST) {
            SukunListScreen(
                onBack = { navController.popBackStack() },
                onOpenSukun = { id ->
                    navController.navigate("sukun_detail/${Uri.encode(id)}")
                }
            )
        }
        composable(
            route = ROUTE_SUKUN_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = Uri.decode(backStackEntry.arguments?.getString("id").orEmpty())
            SukunDetailScreen(
                id = id,
                onBack = { navController.popBackStack() },
                onShareCard = { cardId ->
                    navController.navigate("knowledge_card/sukun/${Uri.encode(cardId)}")
                },
                onOpenRelated = openKnowledgeItem
            )
        }
        composable(ROUTE_JOURNEY_LIST) {
            JourneyListScreen(
                onBack = { navController.popBackStack() },
                onOpenJourney = { id ->
                    navController.navigate("journey_detail/${Uri.encode(id)}")
                }
            )
        }
        composable(
            route = ROUTE_JOURNEY_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = Uri.decode(backStackEntry.arguments?.getString("id").orEmpty())
            JourneyDetailScreen(
                id = id,
                onBack = { navController.popBackStack() },
                onOpenDay = { journeyId, dayNum ->
                    navController.navigate("journey_day/${Uri.encode(journeyId)}/$dayNum")
                }
            )
        }
        composable(
            route = ROUTE_JOURNEY_DAY,
            arguments = listOf(
                navArgument("journeyId") { type = NavType.StringType },
                navArgument("dayNumber") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val journeyId = Uri.decode(backStackEntry.arguments?.getString("journeyId").orEmpty())
            val dayNumber = backStackEntry.arguments?.getInt("dayNumber") ?: 1
            JourneyDayScreen(
                journeyId = journeyId,
                dayNumber = dayNumber,
                onBack = { navController.popBackStack() },
                onOpenNextDay = { jId, nextDay ->
                    navController.navigate("journey_day/${Uri.encode(jId)}/$nextDay")
                },
                onOpenTadabbur = { tadabburId ->
                    navController.navigate("tadabbur_detail/${Uri.encode(tadabburId)}")
                }
            )
        }
        composable(
            route = ROUTE_WAQFA_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = Uri.decode(backStackEntry.arguments?.getString("id").orEmpty())
            WaqfaDetailScreen(
                id = id,
                onBack = { navController.popBackStack() },
                onShareCard = { cardId ->
                    navController.navigate("knowledge_card/waqfa/${Uri.encode(cardId)}")
                },
                onOpenTadabbur = { tadabburId ->
                    navController.navigate("tadabbur_detail/${Uri.encode(tadabburId)}")
                },
                onOpenTarget = openKnowledgeTarget
            )
        }
        composable(
            route = ROUTE_KNOWLEDGE_CARD,
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("id") { type = NavType.StringType }
            )
        ) {
            KnowledgeCardScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
