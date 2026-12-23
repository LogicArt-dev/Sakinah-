package com.logicart.sakinah.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.logicart.sakinah.R
import com.logicart.sakinah.feature.athkar.AthkarCategoriesScreen
import com.logicart.sakinah.feature.athkar.AthkarDetailScreen
import com.logicart.sakinah.feature.home.HomeScreen
import com.logicart.sakinah.feature.placeholder.ComingSoonScreen
import com.logicart.sakinah.feature.qibla.QiblaScreen
import com.logicart.sakinah.feature.quran.QuranBookmarksScreen
import com.logicart.sakinah.feature.quran.QuranJuzListScreen
import com.logicart.sakinah.feature.quran.QuranPageScreen
import com.logicart.sakinah.feature.quran.ShareImageScreen
import com.logicart.sakinah.feature.quran.SurahListScreen
import com.logicart.sakinah.feature.quran.SurahReadingScreen
import com.logicart.sakinah.feature.settings.SettingsScreen

const val ROUTE_COMING_SOON = "coming_soon/{titleRes}"
const val ROUTE_ATHKAR_DETAIL = "athkar_detail/{categoryId}"
const val ROUTE_QURAN_SURAH = "quran_surah/{surahNumber}?ayah={ayahNumber}"
const val ROUTE_QURAN_PAGE = "quran_page/{initialPage}"
const val ROUTE_QURAN_BOOKMARKS = "quran_bookmarks"
const val ROUTE_QURAN_JUZ_LIST = "quran_juz_list"
const val ROUTE_SHARE_IMAGE = "share_image/{surahNumber}/{ayahNumber}"
const val ROUTE_QIBLA = "qibla"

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
            SettingsScreen()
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
        composable(
            route = ROUTE_COMING_SOON,
            arguments = listOf(navArgument("titleRes") { type = NavType.IntType })
        ) { backStackEntry ->
            val titleRes = backStackEntry.arguments?.getInt("titleRes") ?: R.string.app_name
            ComingSoonScreen(
                titleRes = titleRes,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
