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
import com.logicart.sakinah.feature.islamicinfo.IslamicInfoArticlesScreen
import com.logicart.sakinah.feature.islamicinfo.IslamicInfoCategoriesScreen
import com.logicart.sakinah.feature.islamicinfo.IslamicInfoDetailScreen
import com.logicart.sakinah.feature.qibla.QiblaScreen
import com.logicart.sakinah.feature.radio.RadioScreen
import com.logicart.sakinah.feature.ruqyah.RuqyahPlayerScreen
import com.logicart.sakinah.feature.quran.AyahOfDayDetailScreen
import com.logicart.sakinah.feature.quran.QuranBookmarksScreen
import com.logicart.sakinah.feature.quran.QuranJuzListScreen
import com.logicart.sakinah.feature.quran.QuranPageScreen
import com.logicart.sakinah.feature.quran.ShareImageScreen
import com.logicart.sakinah.feature.quran.SurahListScreen
import com.logicart.sakinah.feature.quran.SurahReadingScreen
import com.logicart.sakinah.feature.ramadan.RamadanImsakiyyaScreen
import com.logicart.sakinah.feature.settings.FridaySettingsScreen
import com.logicart.sakinah.feature.settings.PerPrayerSettingsScreen
import com.logicart.sakinah.feature.settings.RamadanSettingsScreen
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
const val ROUTE_DUAS = "duas"
const val ROUTE_DUAS_CATEGORY = "duas_category/{categoryId}"
const val ROUTE_DUA_DETAIL = "dua_detail/{categoryId}/{duaId}"
const val ROUTE_HISTORY = "history"
const val ROUTE_HISTORY_CATEGORY = "history_category/{categoryId}"
const val ROUTE_HISTORY_ARTICLE = "history_article/{categoryId}/{articleId}"
const val ROUTE_AYAH_OF_DAY = "ayah_of_day"
const val ROUTE_PRAYER_SETTINGS = "prayer_settings/{prayerName}"
const val ROUTE_RAMADAN_SETTINGS = "ramadan_settings"
const val ROUTE_RAMADAN_IMSAKIYYA = "ramadan_imsakiyya"
const val ROUTE_HADITH_BUKHARI = "hadith_bukhari"
const val ROUTE_HADITH_MUSLIM = "hadith_muslim"
const val ROUTE_TASBIH = "tasbih"
const val ROUTE_FRIDAY_SETTINGS = "friday_settings"
const val ROUTE_VOLUNTARY_FASTING = "voluntary_fasting"
const val ROUTE_RADIO = "radio"
const val ROUTE_RUQYAH = "ruqyah"

@Composable
fun SakinahNavHost(navController: NavHostController) {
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
        ) {
            AthkarDetailScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(SakinahDestination.SETTINGS.route) {
            SettingsScreen(
                onOpenPrayerSettings = { prayer ->
                    navController.navigate("prayer_settings/${prayer.name}")
                },
                onOpenRamadanSettings = {
                    navController.navigate(ROUTE_RAMADAN_SETTINGS)
                },
                onOpenImsakiyya = {
                    navController.navigate(ROUTE_RAMADAN_IMSAKIYYA)
                },
                onOpenFridaySettings = {
                    navController.navigate(ROUTE_FRIDAY_SETTINGS)
                },
                onOpenVoluntaryFasting = {
                    navController.navigate(ROUTE_VOLUNTARY_FASTING)
                },
                onOpenRadio = {
                    navController.navigate(ROUTE_RADIO)
                }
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
        composable(ROUTE_RAMADAN_SETTINGS) {
            RamadanSettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenImsakiyya = { navController.navigate(ROUTE_RAMADAN_IMSAKIYYA) }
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
                onOpenMuslim = { navController.navigate(ROUTE_HADITH_MUSLIM) }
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
                onBack = { navController.popBackStack() }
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
                }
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
        composable(ROUTE_AYAH_OF_DAY) {
            AyahOfDayDetailScreen(
                onBack = { navController.popBackStack() },
                onReadInMushaf = { surah, ayah ->
                    navController.navigate("quran_surah/$surah?ayah=$ayah")
                },
                onShareAsImage = { surah, ayah ->
                    navController.navigate("share_image/$surah/$ayah")
                }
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
        composable(ROUTE_RADIO) {
            RadioScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_RUQYAH) {
            RuqyahPlayerScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
