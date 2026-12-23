package com.logicart.sakinah.feature.quran

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.quran.PageMetadataLoader
import com.logicart.sakinah.core.quran.QuranSurah
import com.logicart.sakinah.core.quran.QuranViewMode
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.utils.ArabicNumerals
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahListScreen(
    onOpenSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenPage: (pageNumber: Int) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenJuzList: () -> Unit,
    viewModel: SurahListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val bookmarksCount by viewModel.bookmarksCount.collectAsStateWithLifecycle()
    val fontFamily by viewModel.fontFamily.collectAsStateWithLifecycle()
    val wordSpacing by viewModel.wordSpacing.collectAsStateWithLifecycle()
    val tokens = SakinahThemeExt.tokens
    val currentLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val isArabic = currentLocale.language.startsWith("ar", ignoreCase = true)

    var showMenuSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.quran_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = tokens.accentCyan
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showMenuSheet = true },
                        modifier = Modifier.testTag("quran_list_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.quran_menu),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = tokens.accentCyan
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val content = uiState.contentState) {
                is SurahListContentState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.quran_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }

                is SurahListContentState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.quran_error),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.loadSurahs() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quran_list_retry_button")
                        ) {
                            Text(text = stringResource(R.string.quran_retry))
                        }
                    }
                }

                is SurahListContentState.Success -> {
                    val surahs = content.surahs
                    val lastPosition = uiState.lastPosition?.takeIf { it.surah in 1..114 }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .testTag("quran_surah_list"),
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        )
                    ) {
                        val showContinueCard = (uiState.viewMode == QuranViewMode.PAGE) || (lastPosition != null)
                        if (showContinueCard) {
                            item(key = "continue_reading_card") {
                                val subtitle = if (uiState.viewMode == QuranViewMode.PAGE) {
                                    stringResource(
                                        R.string.quran_page_of,
                                        uiState.lastPage,
                                        PageMetadataLoader.getTotalPages()
                                    )
                                } else {
                                    val pos = lastPosition!!
                                    val lastSurah = surahs.firstOrNull { it.number == pos.surah }
                                    val surahDisplayName = when {
                                        lastSurah == null -> pos.surah.toString()
                                        isArabic -> lastSurah.name
                                        else -> lastSurah.nameLatin
                                    }
                                    stringResource(
                                        R.string.quran_surah_ayah_format,
                                        surahDisplayName,
                                        pos.ayah
                                    )
                                }
                                ContinueReadingCard(
                                    subtitle = subtitle,
                                    onClick = {
                                        if (uiState.viewMode == QuranViewMode.PAGE) {
                                            onOpenPage(uiState.lastPage)
                                        } else {
                                            val pos = lastPosition ?: return@ContinueReadingCard
                                            onOpenSurah(pos.surah, pos.ayah)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                            }
                        }

                        item(key = "surahs_header") {
                            val quranAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentWarm
                            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                                Text(
                                    text = stringResource(R.string.quran_surahs_section),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                SakinahSectionDivider(
                                    color = quranAccent,
                                    height = 10.dp,
                                    alpha = 0.55f
                                )
                            }
                        }

                        itemsIndexed(
                            items = surahs,
                            key = { _, surah -> surah.number }
                        ) { index, surah ->
                            SurahRow(
                                surah = surah,
                                isArabic = isArabic,
                                onClick = { onOpenSurah(surah.number, 1) }
                            )
                            if (index < surahs.lastIndex) {
                                HorizontalDivider(
                                    color = tokens.cardBorder.copy(alpha = 0.55f),
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMenuSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMenuSheet = false },
            sheetState = sheetState,
            containerColor = tokens.surface
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quran_list_menu_sheet"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp)
            ) {
                item(key = "bookmarks_section") {
                    Text(
                        text = stringResource(R.string.quran_bookmarks),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accentMagenta,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable {
                                showMenuSheet = false
                                onOpenBookmarks()
                            }
                            .testTag("quran_menu_bookmarks_item"),
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SakinahIconBadge(
                                icon = Icons.Outlined.BookmarkBorder,
                                tint = tokens.accentMagenta,
                                size = 38.dp,
                                iconSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.quran_bookmarks_view, bookmarksCount),
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Badge(
                                containerColor = tokens.accentMagenta,
                                contentColor = tokens.surface
                            ) {
                                Text(text = bookmarksCount.toString())
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tokens.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                item(key = "juzs_section") {
                    Text(
                        text = stringResource(R.string.quran_juzs),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accentGold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable {
                                showMenuSheet = false
                                onOpenJuzList()
                            }
                            .testTag("quran_menu_juzs_item"),
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SakinahIconBadge(
                                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                tint = tokens.accentGold,
                                size = 38.dp,
                                iconSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.quran_juzs_30),
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tokens.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }

                item(key = "display_settings_section") {
                    SakinahSectionDivider(color = tokens.accentCyan, height = 10.dp, alpha = 0.4f)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.quran_display_settings),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accentCyan,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    QuranDisplaySettingsSection(
                        fontFamily = fontFamily,
                        wordSpacing = wordSpacing,
                        onSelectFontFamily = { viewModel.setFontFamily(it) },
                        onSelectWordSpacing = { viewModel.setWordSpacing(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueReadingCard(
    subtitle: String,
    onClick: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val cardAccent = tokens.accentPrimary
    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 82.dp)
            .testTag("quran_continue_reading_card"),
        showPattern = true,
        containerBrush = tokens.heroGradient,
        accentBorderColor = cardAccent.copy(alpha = if (tokens.isArtMode) 0.45f else 0.35f),
        patternColor = cardAccent,
        patternAlpha = if (tokens.isArtMode) 0.08f else 0.045f,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SakinahIconBadge(
                icon = Icons.Outlined.AutoStories,
                tint = cardAccent,
                contentDescription = stringResource(R.string.quran_continue_reading),
                size = 50.dp,
                iconSize = 24.dp
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.quran_continue_reading),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = cardAccent.copy(alpha = 0.18f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = cardAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SurahRow(
    surah: QuranSurah,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val quranAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentWarm
    val numberText = if (isArabic) {
        ArabicNumerals.toArabicIndic(surah.number)
    } else {
        surah.number.toString()
    }
    val revelationLabel = when (surah.type.lowercase(Locale.ROOT)) {
        "meccan" -> stringResource(R.string.quran_revelation_meccan)
        "medinan" -> stringResource(R.string.quran_revelation_medinan)
        else -> null
    }
    val versesLabel = stringResource(R.string.quran_verses_count, surah.ayahCount)
    val metadataLine = if (revelationLabel != null) {
        "$revelationLabel · $versesLabel"
    } else {
        versesLabel
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 12.dp)
            .testTag("quran_surah_row_${surah.number}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(42.dp),
            shape = CircleShape,
            color = quranAccent.copy(alpha = 0.15f),
            border = BorderStroke(1.dp, quranAccent.copy(alpha = 0.4f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = numberText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = quranAccent
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            if (isArabic) {
                Text(
                    text = surah.name,
                    fontFamily = CairoFamily,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${surah.nameLatin} · $metadataLine",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = surah.nameLatin,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = metadataLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!isArabic) {
            Spacer(modifier = Modifier.width(12.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = surah.name,
                    fontFamily = CairoFamily,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = tokens.textTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}
