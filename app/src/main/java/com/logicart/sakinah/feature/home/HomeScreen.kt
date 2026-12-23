package com.logicart.sakinah.feature.home

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.prayer.NextPrayerData
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.utils.AllahName
import com.logicart.sakinah.navigation.SakinahDestination
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BarTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

private data class HomeShortcut(
    val id: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    navController: NavHostController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val currentLocale = configuration.locales[0] ?: Locale.getDefault()
    val isArabic = currentLocale.language.startsWith("ar", ignoreCase = true)

    var heroVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { heroVisible = true }
    val heroAlpha by animateFloatAsState(
        targetValue = if (heroVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "home_hero_fade"
    )

    val shortcuts = remember(navController) {
        val navigateTab: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        listOf(
            HomeShortcut("quran", R.string.shortcut_quran, Icons.AutoMirrored.Outlined.MenuBook) {
                navigateTab(SakinahDestination.QURAN.route)
            },
            HomeShortcut("athkar", R.string.shortcut_athkar, Icons.Outlined.Spa) {
                navigateTab(SakinahDestination.ATHKAR.route)
            },
            HomeShortcut("qibla", R.string.shortcut_qibla, Icons.Outlined.Explore) {
                navController.navigate("qibla")
            },
            HomeShortcut("stories", R.string.shortcut_stories, Icons.Outlined.AutoStories) {
                navController.navigate("coming_soon/${R.string.stories_title}")
            },
            HomeShortcut("hadith", R.string.shortcut_hadith, Icons.Outlined.FormatQuote) {
                navController.navigate("coming_soon/${R.string.hadith_title}")
            },
            HomeShortcut("islamic_info", R.string.shortcut_islamic_info, Icons.Outlined.Info) {
                navController.navigate("coming_soon/${R.string.islamic_info_title}")
            },
            HomeShortcut("history", R.string.shortcut_history, Icons.Outlined.History) {
                navController.navigate("coming_soon/${R.string.history_title}")
            },
            HomeShortcut("duas", R.string.shortcut_duas, Icons.Outlined.FavoriteBorder) {
                navController.navigate("coming_soon/${R.string.duas_title}")
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.Top
        ) {
            // ═══ SECTION 1: NEXT PRAYER HERO (no header) ═══
            item {
                state.nextPrayer?.let { next ->
                    NextPrayerHero(
                        nextPrayer = next,
                        locale = currentLocale,
                        modifier = Modifier.alpha(heroAlpha)
                    )
                }
            }

            // ═══ SECTION 2: 5 PRAYER TIMES BAR (no sunrise) ═══
            item {
                state.times?.let { times ->
                    PrayerTimesBar(
                        times = times,
                        nextPrayer = state.nextPrayer
                    )
                }
            }

            // ═══ SECTION 3: QUICK SHORTCUTS ═══
            item {
                QuickShortcutsSection(shortcuts = shortcuts)
            }

            // ═══ SECTION 4: DAILY NAME OF ALLAH ═══
            item {
                state.todayName?.let { name ->
                    DailyNameCard(
                        name = name,
                        isArabic = isArabic
                    )
                }
            }
        }
    }
}

@Composable
private fun NextPrayerHero(
    nextPrayer: NextPrayerData,
    locale: Locale,
    modifier: Modifier = Modifier
) {
    val heroTimeFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("h:mm a", locale)
    }
    val colors = SakinahThemeExt.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 32.dp)
            .testTag("home_next_prayer_hero"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.home_next_prayer_label),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(nextPrayer.prayer.labelRes()),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("home_next_prayer_name")
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = formatCountdown(nextPrayer.remaining),
            fontSize = 48.sp,
            lineHeight = 56.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("home_next_prayer_countdown")
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = nextPrayer.time.format(heroTimeFormatter),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("home_next_prayer_time")
        )
    }
}

@Composable
private fun PrayerTimesBar(
    times: PrayerTimesData,
    nextPrayer: NextPrayerData?
) {
    val prayers = listOf(
        PrayerName.FAJR to times.fajr,
        PrayerName.DHUHR to times.dhuhr,
        PrayerName.ASR to times.asr,
        PrayerName.MAGHRIB to times.maghrib,
        PrayerName.ISHA to times.isha
    )
    val colors = SakinahThemeExt.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 32.dp)
            .testTag("home_prayer_times_bar"),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        prayers.forEach { (prayer, time) ->
            val isHighlighted = nextPrayer != null && !nextPrayer.isTomorrow && nextPrayer.prayer == prayer
            PrayerBarItem(
                name = stringResource(prayer.labelRes()),
                time = time,
                isHighlighted = isHighlighted,
                mutedColor = colors.muted,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PrayerBarItem(
    name: String,
    time: LocalDateTime,
    isHighlighted: Boolean,
    mutedColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val textColor = if (isHighlighted) MaterialTheme.colorScheme.primary else mutedColor
    Column(
        modifier = modifier.padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = time.format(BarTimeFormatter),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickShortcutsSection(shortcuts: List<HomeShortcut>) {
    val colors = SakinahThemeExt.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 32.dp)
    ) {
        Text(
            text = stringResource(R.string.home_shortcuts_title),
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_shortcuts_row")
        ) {
            items(shortcuts, key = { it.id }) { shortcut ->
                Column(
                    modifier = Modifier
                        .width(80.dp)
                        .heightIn(min = 72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = shortcut.onClick)
                        .padding(vertical = 10.dp, horizontal = 4.dp)
                        .testTag("shortcut_${shortcut.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Icon(
                        imageVector = shortcut.icon,
                        contentDescription = stringResource(shortcut.labelRes),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(shortcut.labelRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyNameCard(
    name: AllahName,
    isArabic: Boolean
) {
    val colors = SakinahThemeExt.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 32.dp)
            .testTag("home_daily_name_card"),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = stringResource(R.string.home_daily_name_title),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = name.arabic,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("home_daily_name_arabic")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = name.transliteration,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isArabic) name.meaning_ar else name.meaning_en,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("home_daily_name_meaning")
            )
        }
    }
}

private fun PrayerName.labelRes(): Int = when (this) {
    PrayerName.FAJR -> R.string.prayer_fajr
    PrayerName.SUNRISE -> R.string.prayer_sunrise
    PrayerName.DHUHR -> R.string.prayer_dhuhr
    PrayerName.ASR -> R.string.prayer_asr
    PrayerName.MAGHRIB -> R.string.prayer_maghrib
    PrayerName.ISHA -> R.string.prayer_isha
}

private fun formatCountdown(duration: Duration): String {
    val totalSeconds = duration.seconds.coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
