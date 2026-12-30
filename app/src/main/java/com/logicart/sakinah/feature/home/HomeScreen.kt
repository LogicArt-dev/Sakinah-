package com.logicart.sakinah.feature.home

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.TajawalFamily
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.knowledge.SukunLoader
import com.logicart.sakinah.core.occasions.Occasion
import com.logicart.sakinah.core.packs.ui.PackProgressBanner
import com.logicart.sakinah.core.packs.ui.PackWelcomeSheet
import com.logicart.sakinah.core.prayer.NextPrayerData
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.utils.ArabicNumerals
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import com.logicart.sakinah.core.ui.rememberBreathingAlpha
import com.logicart.sakinah.core.ui.rememberPulseScale
import com.logicart.sakinah.core.utils.AllahName
import com.logicart.sakinah.core.utils.IslamicDateHelper
import com.logicart.sakinah.navigation.ROUTE_CONTENT_MANAGEMENT
import com.logicart.sakinah.navigation.ROUTE_KNOWLEDGE_HUB
import com.logicart.sakinah.navigation.ROUTE_RUQYAH
import com.logicart.sakinah.navigation.ROUTE_TASBIH
import com.logicart.sakinah.navigation.SakinahDestination
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BarTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

private data class HomeShortcut(
    val id: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    navController: NavHostController,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val packStates by viewModel.packStates.collectAsStateWithLifecycle()
    val shouldShowWelcomeSheet by viewModel.shouldShowWelcomeSheet.collectAsStateWithLifecycle()
    val tokens = SakinahThemeExt.tokens
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val currentLocale = configuration.locales[0] ?: Locale.getDefault()
    val isArabic = currentLocale.language.startsWith("ar", ignoreCase = true)
    val totalKnowledgeCount = remember(context) { KnowledgeLoader.totalKnowledgeCount(context) }
    val dayOfYear = state.now.toLocalDate().dayOfYear
    val dailySukun = remember(context, dayOfYear) { SukunLoader.dailyEntry(context, dayOfYear) }

    val shortcuts = remember(navController, tokens) {
        val navigateTab: (String) -> Unit = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        listOf(
            HomeShortcut(
                id = "quran",
                labelRes = R.string.shortcut_quran,
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                tint = if (tokens.isArtMode) tokens.accentMagenta else tokens.accentCyan
            ) { navigateTab(SakinahDestination.QURAN.route) },
            HomeShortcut(
                id = "athkar",
                labelRes = R.string.shortcut_athkar,
                icon = Icons.Outlined.Spa,
                tint = tokens.accentLime
            ) { navigateTab(SakinahDestination.ATHKAR.route) },
            HomeShortcut(
                id = "qibla",
                labelRes = R.string.shortcut_qibla,
                icon = Icons.Outlined.Explore,
                tint = tokens.accentWarm
            ) { navController.navigate("qibla") },
            HomeShortcut(
                id = "stories",
                labelRes = R.string.shortcut_stories,
                icon = Icons.Outlined.AutoStories,
                tint = tokens.accentViolet
            ) { navController.navigate("stories_list") },
            HomeShortcut(
                id = "hadith",
                labelRes = R.string.shortcut_hadith,
                icon = Icons.Outlined.FormatQuote,
                tint = tokens.accentSuccess
            ) { navController.navigate("hadith_list") },
            HomeShortcut(
                id = "islamic_info",
                labelRes = R.string.shortcut_islamic_info,
                icon = Icons.Outlined.Info,
                tint = tokens.accentCyan
            ) { navController.navigate("islamic_info") },
            HomeShortcut(
                id = "history",
                labelRes = R.string.shortcut_history,
                icon = Icons.Outlined.History,
                tint = tokens.accentGold
            ) { navController.navigate("history") },
            HomeShortcut(
                id = "duas",
                labelRes = R.string.shortcut_duas,
                icon = Icons.Outlined.FavoriteBorder,
                tint = tokens.accentMagenta
            ) { navController.navigate("duas") },
            HomeShortcut(
                id = "tasbih",
                labelRes = R.string.shortcut_tasbih,
                icon = Icons.Outlined.BrightnessLow,
                tint = tokens.accentGold
            ) { navController.navigate(ROUTE_TASBIH) },
            HomeShortcut(
                id = "ruqyah",
                labelRes = R.string.shortcut_ruqyah,
                icon = Icons.Outlined.GraphicEq,
                tint = tokens.accentViolet
            ) { navController.navigate(ROUTE_RUQYAH) }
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
            // ═══ SECTION 1: NEXT PRAYER HERO ═══
            item {
                state.nextPrayer?.let { next ->
                    StaggeredFadeIn(index = 0) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            NextPrayerHero(
                                nextPrayer = next,
                                locationName = state.locationName,
                                locale = currentLocale
                            )
                            SeasonalHeroOverlay(
                                occasionState = state.occasionState,
                                animationsEnabled = state.seasonalAnimationsEnabled,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                    }
                }
            }

            // ═══ SECTION 1A: SEASONAL GREETING BANNER ═══
            if (state.occasionState.primaryOccasion != Occasion.NONE) {
                item {
                    StaggeredFadeIn(index = 1) {
                        SeasonalGreetingBanner(
                            occasionState = state.occasionState,
                            hijriYear = state.hijriYear,
                            isArabic = isArabic
                        )
                    }
                }
            }

            // ═══ SECTION 1B: HIJRI & GREGORIAN CALENDAR STRIP ═══
            if (state.showCalendarOnHome) {
                item {
                    StaggeredFadeIn(index = 1) {
                        HomeCalendarStrip(
                            today = state.now.toLocalDate(),
                            hijriOffset = state.hijriDayOffset,
                            isArabic = isArabic,
                            onClick = if (state.isRamadanActive) {
                                { navController.navigate("ramadan_imsakiyya") }
                            } else {
                                null
                            }
                        )
                    }
                }
            }

            // ═══ SECTION 1C: RAMADAN BANNER ═══
            if (state.isRamadanActive) {
                item {
                    StaggeredFadeIn(index = 1) {
                        RamadanHomeBanner(
                            state = state,
                            isArabic = isArabic,
                            locale = currentLocale,
                            onOpenImsakiyya = { navController.navigate("ramadan_imsakiyya") }
                        )
                    }
                }
            }

            // ═══ SECTION 1D: PACK DOWNLOAD PROGRESS BANNER ═══
            item {
                PackProgressBanner(
                    packStates = packStates,
                    onOpenDetails = { navController.navigate(ROUTE_CONTENT_MANAGEMENT) },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
                )
            }

            // ═══ SECTION 2: 5 PRAYER TIMES BAR & SHURUQ / DUHA ═══
            item {
                state.times?.let { times ->
                    StaggeredFadeIn(index = 2) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            PrayerTimesBar(
                                times = times,
                                nextPrayer = state.nextPrayer
                            )
                            AdditionalTimesStrip(times = times)
                        }
                    }
                }
            }

            // ═══ SECTION 3: QUICK SHORTCUTS ═══
            item {
                StaggeredFadeIn(index = 2) {
                    QuickShortcutsSection(shortcuts = shortcuts)
                }
            }

            // ═══ SECTION 3A: KNOWLEDGE HUB CARD ═══
            item {
                StaggeredFadeIn(index = 3) {
                    HomeKnowledgeHubCard(
                        itemCount = totalKnowledgeCount,
                        onOpenHub = { navController.navigate(ROUTE_KNOWLEDGE_HUB) }
                    )
                }
            }

            // ═══ SECTION 3B: DAILY SUKUN CARD ═══
            dailySukun?.let { sukun ->
                item {
                    StaggeredFadeIn(index = 3) {
                        HomeSukunDailyCard(
                            titleAr = sukun.titleAr,
                            excerptAr = sukun.excerptAr,
                            categoryAr = sukun.categoryAr,
                            onClick = { navController.navigate("sukun_detail/${Uri.encode(sukun.id)}") }
                        )
                    }
                }
            }

            // ═══ SECTION 4: DAILY NAME OF ALLAH ═══
            item {
                state.todayName?.let { name ->
                    StaggeredFadeIn(index = 3) {
                        DailyNameCard(
                            name = name,
                            isArabic = isArabic
                        )
                    }
                }
            }
        }
    }

    if (shouldShowWelcomeSheet) {
        PackWelcomeSheet(
            essentialTotalBytes = viewModel.essentialTotalBytes,
            onDownloadNow = { viewModel.onWelcomeDownloadEssential() },
            onLater = { viewModel.onWelcomeLater() }
        )
    }
}

@Composable
private fun NextPrayerHero(
    nextPrayer: NextPrayerData,
    locationName: String,
    locale: Locale,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    val heroTimeFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("h:mm a", locale)
    }
    // Breathing pulse strictly in Art Mode; steady crisp readout in Logic Mode
    val countdownAlpha = rememberBreathingAlpha(
        enabled = tokens.isArtMode,
        minAlpha = 0.85f,
        maxAlpha = 1f,
        durationMillis = 1800,
        label = "hero_countdown_breath"
    )
    val heroShape = RoundedCornerShape(
        bottomStart = tokens.heroCornerRadius,
        bottomEnd = tokens.heroCornerRadius
    )
    val prayerAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentPrimary
    val countdownColor = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 296.dp)
            .clip(heroShape)
            .background(tokens.heroGradient)
            .testTag("home_next_prayer_hero")
    ) {
        SakinahPatternBackground(
            modifier = Modifier.fillMaxSize(),
            tileSize = 68.dp,
            patternColor = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan,
            alpha = if (tokens.isArtMode) 0.085f else 0.055f
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = prayerAccent.copy(alpha = if (tokens.isArtMode) 0.16f else 0.18f)
                ) {
                    Text(
                        text = stringResource(R.string.home_next_prayer_label).uppercase(locale),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tokens.isArtMode) tokens.accentGold else tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val heroPrayerLabelRes = if (nextPrayer.prayer == PrayerName.DHUHR &&
                    IslamicDateHelper.isFriday(nextPrayer.time.toLocalDate())
                ) {
                    R.string.prayer_jumuah
                } else {
                    nextPrayer.prayer.labelRes()
                }
                Text(
                    text = stringResource(heroPrayerLabelRes),
                    fontSize = 44.sp,
                    lineHeight = 50.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tokens.isArtMode) tokens.textPrimary else tokens.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("home_next_prayer_name")
                )

                Spacer(modifier = Modifier.height(6.dp))

                SakinahSectionDivider(
                    color = prayerAccent,
                    height = 10.dp,
                    alpha = if (tokens.isArtMode) 0.7f else 0.5f,
                    modifier = Modifier.widthIn(max = 180.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val countdownSize = if (maxWidth < 330.dp) 48.sp else 58.sp
                    Text(
                        text = formatCountdown(nextPrayer.remaining),
                        fontSize = countdownSize,
                        lineHeight = countdownSize * 1.12f,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = countdownColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .graphicsLayer { alpha = countdownAlpha }
                            .testTag("home_next_prayer_countdown")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = nextPrayer.prayer.icon(),
                        contentDescription = null,
                        tint = tokens.accentWarm,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = nextPrayer.time.format(heroTimeFormatter),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = tokens.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("home_next_prayer_time")
                    )
                }

                if (locationName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = tokens.textSecondary.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = locationName,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("home_location_label")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerTimesBar(
    times: PrayerTimesData,
    nextPrayer: NextPrayerData?
) {
    val tokens = SakinahThemeExt.tokens
    val prayers = listOf(
        PrayerName.FAJR to times.fajr,
        PrayerName.DHUHR to times.dhuhr,
        PrayerName.ASR to times.asr,
        PrayerName.MAGHRIB to times.maghrib,
        PrayerName.ISHA to times.isha
    )
    val now = remember(nextPrayer) { LocalDateTime.now() }

    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp)
            .testTag("home_prayer_times_bar"),
        showPattern = true,
        patternColor = if (tokens.isArtMode) tokens.accentMagenta else tokens.accentCyan,
        patternAlpha = if (tokens.isArtMode) 0.06f else 0.03f,
        accentBorderColor = if (tokens.isArtMode) {
            tokens.accentViolet.copy(alpha = 0.4f)
        } else {
            tokens.cardBorder
        }
    ) {
        val isFridayToday = IslamicDateHelper.isFriday(times.date)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            prayers.forEach { (prayer, time) ->
                val isHighlighted = nextPrayer != null &&
                    !nextPrayer.isTomorrow &&
                    nextPrayer.prayer == prayer
                val isPast = !isHighlighted && time.isBefore(now)
                val labelRes = if (prayer == PrayerName.DHUHR && isFridayToday) {
                    R.string.prayer_jumuah
                } else {
                    prayer.labelRes()
                }
                PrayerBarItem(
                    prayer = prayer,
                    name = stringResource(labelRes),
                    time = time,
                    isHighlighted = isHighlighted,
                    isPast = isPast,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AdditionalTimesStrip(times: PrayerTimesData) {
    val tokens = SakinahThemeExt.tokens
    val shuruqTime = times.sunrise.format(BarTimeFormatter)
    val duhaWindow = "${times.duhaStart.format(BarTimeFormatter)} - ${times.duhaEnd.format(BarTimeFormatter)}"

    SakinahCard(
        showPattern = false,
        accentBorderColor = tokens.accentWarm.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp)
            .testTag("home_additional_times_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_shuruq_time"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.WbTwilight,
                    contentDescription = null,
                    tint = tokens.accentWarm,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.prayer_sunrise),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = shuruqTime,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary
                    )
                }
            }

            VerticalDivider(
                modifier = Modifier.height(28.dp),
                color = tokens.cardBorder
            )

            Row(
                modifier = Modifier
                    .weight(1.35f)
                    .testTag("home_duha_window"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.WbSunny,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.prayer_duha),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                    Text(
                        text = duhaWindow,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeCalendarStrip(
    today: LocalDate,
    hijriOffset: Int,
    isArabic: Boolean,
    onClick: (() -> Unit)? = null
) {
    val tokens = SakinahThemeExt.tokens
    val accent = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan
    val isFriday = IslamicDateHelper.isFriday(today)
    val hijriText = IslamicDateHelper.formatHijri(today, hijriOffset, isArabic)
    val gregText = IslamicDateHelper.formatGregorian(today, isArabic)

    SakinahCard(
        showPattern = false,
        accentBorderColor = accent.copy(alpha = 0.38f),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp)
            .testTag("home_calendar_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SakinahIconBadge(
                icon = Icons.Outlined.CalendarMonth,
                tint = accent,
                size = 38.dp,
                iconSize = 20.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hijriText,
                    fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = gregText,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isFriday) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.accentGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = stringResource(R.string.home_jumuah_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("home_jumuah_badge")
                    )
                }
            }
        }
    }
}

@Composable
private fun RamadanHomeBanner(
    state: HomeViewModel.UiState,
    isArabic: Boolean,
    locale: Locale,
    onOpenImsakiyya: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val gold = tokens.accentGold
    val timeFormatter = remember(locale) { DateTimeFormatter.ofPattern("h:mm a", locale) }
    val dayDisplay = if (isArabic) ArabicNumerals.toArabicIndic(state.ramadanDayNumber) else state.ramadanDayNumber.toString()

    SakinahCard(
        showPattern = true,
        patternColor = gold,
        patternAlpha = if (tokens.isArtMode) 0.10f else 0.05f,
        accentBorderColor = gold.copy(alpha = 0.65f),
        onClick = onOpenImsakiyya,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp)
            .testTag("home_ramadan_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SakinahIconBadge(
                    icon = Icons.Outlined.NightsStay,
                    tint = gold,
                    size = 40.dp,
                    iconSize = 22.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ramadan_banner_title),
                        fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = gold
                    )
                    Text(
                        text = stringResource(R.string.ramadan_day_label, dayDisplay),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                TextButton(
                    onClick = onOpenImsakiyya,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_ramadan_imsakiyya_button")
                ) {
                    Text(
                        text = stringResource(R.string.ramadan_imsakiyya_cta),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = gold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.isFastingNow) gold.copy(alpha = 0.16f) else tokens.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (state.isFastingNow) 1.dp else 0.75.dp,
                        color = if (state.isFastingNow) gold.copy(alpha = 0.6f) else tokens.cardBorder
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.ramadan_iftar_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = gold
                        )
                        Text(
                            text = state.iftarRemaining?.let(::formatCountdown) ?: "--:--:--",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = state.iftarTime?.format(timeFormatter).orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!state.isFastingNow) tokens.accentCyan.copy(alpha = 0.16f) else tokens.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (!state.isFastingNow) 1.dp else 0.75.dp,
                        color = if (!state.isFastingNow) tokens.accentCyan.copy(alpha = 0.6f) else tokens.cardBorder
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.ramadan_imsak_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentCyan
                        )
                        Text(
                            text = state.imsakRemaining?.let(::formatCountdown) ?: "--:--:--",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary
                        )
                        Text(
                            text = state.imsakTime?.format(timeFormatter).orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerBarItem(
    prayer: PrayerName,
    name: String,
    time: LocalDateTime,
    isHighlighted: Boolean,
    isPast: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    val dotScale = rememberPulseScale(
        enabled = isHighlighted,
        minScale = 1f,
        maxScale = 1.35f,
        durationMillis = 2000,
        label = "prayer_dot_${prayer.name}"
    )
    val activeAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan
    val iconColor = when {
        isHighlighted -> activeAccent
        isPast -> tokens.textSecondary.copy(alpha = 0.45f)
        else -> when (prayer) {
            PrayerName.FAJR -> tokens.accentViolet
            PrayerName.DHUHR -> tokens.accentGold
            PrayerName.ASR -> tokens.accentWarm
            PrayerName.MAGHRIB -> tokens.accentMagenta
            PrayerName.ISHA -> tokens.accentCyan
            PrayerName.SUNRISE -> tokens.accentWarm
        }
    }
    val textColor = when {
        isHighlighted -> activeAccent
        isPast -> tokens.textSecondary.copy(alpha = 0.55f)
        else -> tokens.textPrimary
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isHighlighted) activeAccent.copy(alpha = if (tokens.isArtMode) 0.14f else 0.12f)
                else Color.Transparent
            )
            .padding(horizontal = 2.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = prayer.icon(),
            contentDescription = name,
            tint = iconColor,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = name,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = time.format(BarTimeFormatter),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
            color = if (isHighlighted) activeAccent else tokens.textSecondary.copy(
                alpha = if (isPast) 0.5f else 1f
            ),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Box(
            modifier = Modifier.height(8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isHighlighted) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .graphicsLayer {
                            scaleX = dotScale
                            scaleY = dotScale
                        }
                        .background(activeAccent, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun QuickShortcutsSection(shortcuts: List<HomeShortcut>) {
    val tokens = SakinahThemeExt.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = stringResource(R.string.home_shortcuts_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            SakinahSectionDivider(
                color = if (tokens.isArtMode) tokens.accentMagenta else tokens.accentCyan,
                height = 10.dp,
                alpha = 0.45f
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_shortcuts_row")
        ) {
            items(shortcuts, key = { it.id }) { shortcut ->
                Column(
                    modifier = Modifier
                        .width(88.dp)
                        .heightIn(min = 92.dp)
                        .clip(RoundedCornerShape(tokens.cardCornerRadius))
                        .clickable(onClick = shortcut.onClick)
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("shortcut_${shortcut.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    SakinahIconBadge(
                        icon = shortcut.icon,
                        tint = shortcut.tint,
                        contentDescription = stringResource(shortcut.labelRes),
                        size = 56.dp,
                        iconSize = 26.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(shortcut.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = tokens.textPrimary,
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
private fun HomeKnowledgeHubCard(
    itemCount: Int,
    onOpenHub: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp)
            .testTag("home_knowledge_hub_card"),
        showPattern = true,
        patternColor = tokens.accentViolet,
        patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f,
        accentBorderColor = tokens.accentViolet.copy(alpha = 0.45f),
        onClick = onOpenHub
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SakinahIconBadge(
                icon = Icons.Outlined.AutoStories,
                tint = tokens.accentViolet,
                size = 46.dp,
                iconSize = 22.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.knowledge_hub_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    if (itemCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.accentViolet.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = stringResource(R.string.knowledge_count_items, itemCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentViolet,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.knowledge_hub_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tokens.accentPrimary.copy(alpha = 0.15f)
            ) {
                Text(
                    text = stringResource(R.string.home_knowledge_hub_cta),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeSukunDailyCard(
    titleAr: String,
    excerptAr: String,
    categoryAr: String,
    onClick: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .testTag("home_sukun_daily_card"),
        showPattern = false,
        accentBorderColor = tokens.accentLime.copy(alpha = 0.48f),
        onClick = onClick
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SakinahIconBadge(
                    icon = Icons.Outlined.SelfImprovement,
                    tint = tokens.accentLime,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.sukun_daily_title),
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = tokens.accentLime
                        )
                        if (categoryAr.isNotBlank()) {
                            Text(
                                text = categoryAr,
                                fontFamily = TajawalFamily,
                                fontSize = 11.sp,
                                color = tokens.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = titleAr,
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = tokens.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (excerptAr.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = excerptAr,
                            fontFamily = TajawalFamily,
                            fontSize = 13.sp,
                            color = tokens.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.sukun_read_cta),
                    tint = tokens.accentLime
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyNameCard(
    name: AllahName,
    isArabic: Boolean
) {
    val tokens = SakinahThemeExt.tokens
    val accent = tokens.accentGold
    var showDetailSheet by remember { mutableStateOf(false) }

    val meaningText = if (isArabic) name.meaning_ar else name.meaning_en
    val descriptionText = if (isArabic) {
        name.descriptionAr.ifBlank { name.meaning_ar }
    } else {
        name.descriptionEn.ifBlank { name.meaning_en }
    }
    val numberBadge = if (isArabic) {
        ArabicNumerals.toArabicIndic(name.number)
    } else {
        name.number.toString()
    }

    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp)
            .testTag("home_daily_name_card"),
        showPattern = true,
        patternColor = accent,
        patternAlpha = if (tokens.isArtMode) 0.09f else 0.055f,
        accentBorderColor = accent.copy(alpha = if (tokens.isArtMode) 0.55f else 0.4f),
        onClick = { showDetailSheet = true }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SakinahIconBadge(
                    icon = Icons.Outlined.AutoAwesome,
                    tint = accent,
                    size = 42.dp,
                    iconSize = 21.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_daily_name_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                    Text(
                        text = name.transliteration,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = stringResource(R.string.home_daily_name_number_format, numberBadge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            SakinahSectionDivider(
                color = accent,
                height = 10.dp,
                alpha = 0.42f
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = name.arabic,
                fontFamily = CairoFamily,
                fontSize = 36.sp,
                lineHeight = 48.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_name_arabic")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = meaningText,
                fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_name_meaning")
            )

            if (descriptionText.isNotBlank() && descriptionText != meaningText) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = descriptionText,
                    fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.bodySmall.fontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 20.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_daily_name_description_preview")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.home_daily_name_read_more),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDetailSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDetailSheet = false },
            sheetState = sheetState,
            containerColor = tokens.surface,
            contentColor = tokens.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = stringResource(R.string.home_daily_name_number_format, numberBadge),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = name.arabic,
                    fontFamily = CairoFamily,
                    fontSize = 42.sp,
                    lineHeight = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("daily_name_sheet_arabic")
                )
                Text(
                    text = name.transliteration,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.textSecondary,
                    textAlign = TextAlign.Center
                )
                SakinahSectionDivider(
                    color = accent,
                    height = 10.dp,
                    alpha = 0.4f
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_daily_name_meaning_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = meaningText,
                        fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.bodyLarge.fontFamily,
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textPrimary
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_daily_name_reflection_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = descriptionText,
                        fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        lineHeight = 24.sp
                    )
                }
            }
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

private fun PrayerName.icon(): ImageVector = when (this) {
    PrayerName.FAJR -> Icons.Outlined.WbTwilight
    PrayerName.SUNRISE -> Icons.Outlined.WbTwilight
    PrayerName.DHUHR -> Icons.Outlined.WbSunny
    PrayerName.ASR -> Icons.Outlined.LightMode
    PrayerName.MAGHRIB -> Icons.Outlined.WbTwilight
    PrayerName.ISHA -> Icons.Outlined.NightsStay
}

private fun formatCountdown(duration: Duration): String {
    val totalSeconds = duration.seconds.coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
