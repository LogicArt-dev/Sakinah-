package com.logicart.sakinah.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.logicart.sakinah.core.design.SakinahThemeExt

@Composable
fun SakinahBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val tokens = SakinahThemeExt.tokens

    Column {
        HorizontalDivider(
            thickness = 1.dp,
            color = if (tokens.isArtMode) {
                tokens.accentPrimary.copy(alpha = 0.25f)
            } else {
                tokens.cardBorder
            }
        )
        NavigationBar(
            containerColor = tokens.surface,
            tonalElevation = 0.dp
        ) {
            bottomBarDestinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val tabAccent = when (dest.route) {
                    SakinahDestination.HOME.route -> tokens.accentPrimary
                    SakinahDestination.QURAN.route -> tokens.accentCyan
                    SakinahDestination.ATHKAR.route -> tokens.accentLime
                    SakinahDestination.SETTINGS.route -> tokens.accentWarm
                    else -> tokens.accentPrimary
                }
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (!selected) {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    modifier = Modifier.testTag("tab_${dest.route}"),
                    icon = {
                        Icon(
                            imageVector = dest.icon,
                            contentDescription = stringResource(dest.labelRes),
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(dest.labelRes),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = tabAccent,
                        selectedTextColor = tabAccent,
                        indicatorColor = tabAccent.copy(alpha = if (tokens.isArtMode) 0.18f else 0.14f),
                        unselectedIconColor = tokens.textSecondary,
                        unselectedTextColor = tokens.textSecondary
                    )
                )
            }
        }
    }
}

