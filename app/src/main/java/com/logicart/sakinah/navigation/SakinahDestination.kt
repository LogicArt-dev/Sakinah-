package com.logicart.sakinah.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.ui.graphics.vector.ImageVector
import com.logicart.sakinah.R

enum class SakinahDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    HOME("home", R.string.tab_home, Icons.Outlined.Home),
    QURAN("quran", R.string.tab_quran, Icons.AutoMirrored.Outlined.MenuBook),
    ATHKAR("athkar", R.string.tab_athkar, Icons.Outlined.Spa),
    SETTINGS("settings", R.string.tab_settings, Icons.Outlined.Settings)
}

val bottomBarDestinations = SakinahDestination.entries.toList()
