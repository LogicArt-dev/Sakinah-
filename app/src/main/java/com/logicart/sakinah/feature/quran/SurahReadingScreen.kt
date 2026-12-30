package com.logicart.sakinah.feature.quran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.knowledge.Waqfa
import com.logicart.sakinah.core.quran.MemorizationProgressLogic
import com.logicart.sakinah.core.quran.NightModeHelper
import com.logicart.sakinah.core.quran.PageMetadataLoader
import com.logicart.sakinah.core.quran.QuranAyah
import com.logicart.sakinah.core.quran.QuranFontChoice
import com.logicart.sakinah.core.quran.QuranReadingMode
import com.logicart.sakinah.core.quran.QuranSurah
import com.logicart.sakinah.core.quran.WordSpacing
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.utils.ArabicNumerals
import com.logicart.sakinah.core.utils.WordSpacingHelper
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahReadingScreen(
    onBack: () -> Unit,
    onNavigateToShareImage: (Int, Int) -> Unit,
    onSwitchToPageView: (Int) -> Unit = {},
    onOpenSurahAyah: (Int, Int) -> Unit = { _, _ -> },
    onOpenTadabbur: (String) -> Unit = {},
    viewModel: SurahReadingViewModel = hiltViewModel()
) {
    val contentState by viewModel.contentState.collectAsStateWithLifecycle()
    val fontSize by viewModel.fontSize.collectAsStateWithLifecycle()
    val wordSpacing by viewModel.wordSpacing.collectAsStateWithLifecycle()
    val fontFamilyChoice by viewModel.fontFamily.collectAsStateWithLifecycle()
    val readingPrefs by viewModel.readingPrefs.collectAsStateWithLifecycle()
    val bookmarksList by viewModel.bookmarksList.collectAsStateWithLifecycle()
    val bookmarkedAyahs by viewModel.bookmarkedAyahs.collectAsStateWithLifecycle()
    val tafseerState by viewModel.tafseerState.collectAsStateWithLifecycle()
    val colors = SakinahThemeExt.colors
    val tokens = SakinahThemeExt.tokens
    val context = LocalContext.current

    var isFullscreen by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showReadingModeSheet by remember { mutableStateOf(false) }
    var showWirdTargetDialog by remember { mutableStateOf(false) }
    var assistantInitialAyah by remember { mutableStateOf<Int?>(null) }
    var jumpRequest by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var currentVisibleAyah by remember(viewModel.surahNumber, viewModel.initialAyah) {
        mutableIntStateOf(viewModel.initialAyah)
    }
    var memoCurrentRepeat by remember { mutableIntStateOf(0) }
    var memoHideText by remember { mutableStateOf(false) }
    var revealedAyahs by remember { mutableStateOf(emptySet<Int>()) }
    var reviewBookmarkIdx by remember { mutableIntStateOf(0) }

    KeepScreenOnEffect(enabled = readingPrefs.keepScreenOn)

    val loadedSurah = (contentState as? SurahReadingContentState.Success)?.surah
    val decreaseDesc = stringResource(R.string.quran_font_size_decrease)
    val increaseDesc = stringResource(R.string.quran_font_size_increase)
    val resolvedFontFamily = if (fontFamilyChoice == QuranFontChoice.AMIRI) {
        QuranFontFamily
    } else {
        FontFamily.Default
    }
    val effectiveFontSize = if (readingPrefs.readingMode == QuranReadingMode.ROAD) {
        maxOf(fontSize, 28f)
    } else {
        fontSize
    }
    val isNightOverlayActive = NightModeHelper.isNightOverlayActive(
        mode = readingPrefs.readingMode,
        autoAtNight = readingPrefs.nightAutoAtNight,
        hourOfDay = LocalTime.now().hour
    )
    val safeReviewIndex = if (bookmarksList.isNotEmpty()) {
        reviewBookmarkIdx.coerceIn(0, bookmarksList.lastIndex)
    } else {
        0
    }
    val activeReviewBookmark = if (readingPrefs.readingMode == QuranReadingMode.REVIEW) {
        bookmarksList.getOrNull(safeReviewIndex)
    } else {
        null
    }
    val highlightedReviewAyah = if (activeReviewBookmark?.surahNumber == viewModel.surahNumber) {
        activeReviewBookmark.ayahNumber
    } else {
        null
    }
    val memorizedAyahsInSurah = remember(readingPrefs.memorizedAyahKeys, viewModel.surahNumber) {
        MemorizationProgressLogic.memorizedAyahsInSurah(
            keys = readingPrefs.memorizedAyahKeys,
            surahNumber = viewModel.surahNumber
        )
    }
    val surahTadabburs = remember(context, viewModel.surahNumber) {
        KnowledgeLoader.tadabbursForSurah(context, viewModel.surahNumber)
    }
    val surahEndWaqfa = remember(context, viewModel.surahNumber) {
        KnowledgeLoader.waqfaForSurah(context, viewModel.surahNumber)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            AnimatedVisibility(
                visible = !isFullscreen,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) {
                TopAppBar(
                    title = {
                        if (loadedSurah != null) {
                            Column {
                                Text(
                                    text = loadedSurah.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (readingPrefs.readingMode != QuranReadingMode.ROAD) {
                                    Text(
                                        text = "${loadedSurah.nameLatin} · ${
                                            stringResource(R.string.quran_verses_count, loadedSurah.ayahCount)
                                        }",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.quran_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("quran_reading_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.decreaseFontSize() },
                            enabled = fontSize > SettingsRepository.MIN_QURAN_FONT_SIZE,
                            modifier = Modifier
                                .testTag("quran_font_decrease_button")
                                .semantics { contentDescription = decreaseDesc }
                        ) {
                            Text(
                                text = "A−",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (fontSize > SettingsRepository.MIN_QURAN_FONT_SIZE) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    colors.muted.copy(alpha = 0.4f)
                                }
                            )
                        }
                        IconButton(
                            onClick = { viewModel.increaseFontSize() },
                            enabled = fontSize < SettingsRepository.MAX_QURAN_FONT_SIZE,
                            modifier = Modifier
                                .testTag("quran_font_increase_button")
                                .semantics { contentDescription = increaseDesc }
                        ) {
                            Text(
                                text = "A+",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (fontSize < SettingsRepository.MAX_QURAN_FONT_SIZE) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    colors.muted.copy(alpha = 0.4f)
                                }
                            )
                        }
                        if (loadedSurah != null) {
                            IconButton(
                                onClick = { assistantInitialAyah = currentVisibleAyah },
                                modifier = Modifier.testTag("quran_recitation_review_topbar_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = stringResource(R.string.quran_recitation_review_title),
                                    tint = tokens.accentCyan
                                )
                            }
                        }
                        IconButton(
                            onClick = { showReadingModeSheet = true },
                            modifier = Modifier.testTag("quran_reading_mode_button")
                        ) {
                            Icon(
                                imageVector = readingModeIcon(readingPrefs.readingMode),
                                contentDescription = stringResource(R.string.quran_reading_mode_title),
                                tint = if (readingPrefs.readingMode == QuranReadingMode.NORMAL) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    tokens.accentCyan
                                }
                            )
                        }
                        IconButton(
                            onClick = {
                                val targetPage = PageMetadataLoader.getPageForAyah(
                                    context = context,
                                    surahNumber = viewModel.surahNumber,
                                    ayahNumber = currentVisibleAyah
                                ) ?: PageMetadataLoader.getStartPageOfSurah(
                                    context = context,
                                    surahNumber = viewModel.surahNumber
                                ) ?: 1
                                viewModel.switchToPageMode(targetPage)
                                onSwitchToPageView(targetPage)
                            },
                            modifier = Modifier.testTag("quran_switch_to_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = stringResource(R.string.quran_switch_to_page),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = { showOptionsSheet = true },
                            modifier = Modifier.testTag("quran_reading_options_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.quran_menu),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = contentState) {
                is SurahReadingContentState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is SurahReadingContentState.NotFound -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.quran_surah_not_found),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.muted
                        )
                    }
                }

                is SurahReadingContentState.Error -> {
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
                            onClick = { viewModel.loadSurah() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quran_reading_retry_button")
                        ) {
                            Text(text = stringResource(R.string.quran_retry))
                        }
                    }
                }

                is SurahReadingContentState.Success -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (!isFullscreen) {
                            when (readingPrefs.readingMode) {
                                QuranReadingMode.MEMORIZATION -> {
                                    MemorizationModeBar(
                                        repeatTarget = readingPrefs.memoRepeatTarget,
                                        currentRepeat = memoCurrentRepeat,
                                        hideText = memoHideText,
                                        repeatPageLock = null,
                                        memorizedCountLabel = stringResource(
                                            R.string.quran_memo_progress_summary,
                                            memorizedAyahsInSurah.size,
                                            state.surah.ayahCount
                                        ),
                                        isCurrentMemorized = currentVisibleAyah in memorizedAyahsInSurah,
                                        onStepRepeat = {
                                            memoCurrentRepeat = if (memoCurrentRepeat >= readingPrefs.memoRepeatTarget) 1
                                            else memoCurrentRepeat + 1
                                        },
                                        onResetRepeat = { memoCurrentRepeat = 0 },
                                        onSelectRepeatTarget = { target ->
                                            viewModel.setMemoRepeatTarget(target)
                                            memoCurrentRepeat = 0
                                        },
                                        onToggleHideText = {
                                            memoHideText = !memoHideText
                                            revealedAyahs = emptySet()
                                        },
                                        onToggleMarkMemorized = {
                                            viewModel.toggleAyahMemorized(currentVisibleAyah)
                                        },
                                        onOpenRecitationReview = {
                                            assistantInitialAyah = currentVisibleAyah
                                        }
                                    )
                                }
                                QuranReadingMode.REVIEW -> {
                                    val bm = activeReviewBookmark
                                    val label = if (bm != null) {
                                        stringResource(R.string.quran_bookmark_label, bm.surahNumber, bm.ayahNumber)
                                    } else {
                                        stringResource(
                                            R.string.quran_surah_ayah_format,
                                            state.surah.name,
                                            currentVisibleAyah
                                        )
                                    }
                                    ReviewModeBar(
                                        bookmarkCount = bookmarksList.size,
                                        currentIndex = safeReviewIndex,
                                        label = label,
                                        onPrevBookmark = {
                                            if (bookmarksList.isNotEmpty()) {
                                                val nextIdx = (safeReviewIndex - 1 + bookmarksList.size) % bookmarksList.size
                                                reviewBookmarkIdx = nextIdx
                                                val target = bookmarksList[nextIdx]
                                                if (target.surahNumber == state.surah.number) {
                                                    jumpRequest = target.ayahNumber to System.nanoTime()
                                                } else {
                                                    onOpenSurahAyah(target.surahNumber, target.ayahNumber)
                                                }
                                            }
                                        },
                                        onNextBookmark = {
                                            if (bookmarksList.isNotEmpty()) {
                                                val nextIdx = (safeReviewIndex + 1) % bookmarksList.size
                                                reviewBookmarkIdx = nextIdx
                                                val target = bookmarksList[nextIdx]
                                                if (target.surahNumber == state.surah.number) {
                                                    jumpRequest = target.ayahNumber to System.nanoTime()
                                                } else {
                                                    onOpenSurahAyah(target.surahNumber, target.ayahNumber)
                                                }
                                            }
                                        }
                                    )
                                }
                                QuranReadingMode.DAILY_WIRD -> {
                                    DailyWirdBar(
                                        prefs = readingPrefs,
                                        onConfigureTarget = { showWirdTargetDialog = true }
                                    )
                                }
                                else -> Unit
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            SurahReadingContent(
                                surah = state.surah,
                                initialAyah = viewModel.initialAyah,
                                fontSize = effectiveFontSize,
                                fontFamily = resolvedFontFamily,
                                wordSpacing = wordSpacing,
                                bookmarkedAyahs = bookmarkedAyahs,
                                memorizedAyahs = memorizedAyahsInSurah,
                                hideTextForMemo = readingPrefs.readingMode == QuranReadingMode.MEMORIZATION && memoHideText,
                                revealedAyahs = revealedAyahs,
                                highlightedReviewAyah = highlightedReviewAyah,
                                jumpRequest = jumpRequest,
                                endWaqfa = surahEndWaqfa,
                                linkedTadabburId = surahTadabburs.firstOrNull()?.id,
                                onOpenTadabbur = onOpenTadabbur,
                                onToggleFullscreen = { isFullscreen = !isFullscreen },
                                onToggleRevealAyah = { ayahNum ->
                                    revealedAyahs = if (ayahNum in revealedAyahs) {
                                        revealedAyahs - ayahNum
                                    } else {
                                        revealedAyahs + ayahNum
                                    }
                                },
                                onToggleMemorized = { ayahNum -> viewModel.toggleAyahMemorized(ayahNum) },
                                onRecitationReview = { ayah -> assistantInitialAyah = ayah.number },
                                onCopyAyah = { ayah -> copyAyahToClipboard(context, ayah.text) },
                                onViewTafseer = { ayah -> viewModel.openTafseer(ayah) },
                                onShareAyah = { ayah -> shareAyahText(context, state.surah, ayah) },
                                onShareAyahImage = { ayah -> onNavigateToShareImage(state.surah.number, ayah.number) },
                                onToggleBookmark = { ayahNumber -> viewModel.toggleBookmark(ayahNumber) },
                                onSaveLastRead = { ayahNumber ->
                                    currentVisibleAyah = ayahNumber
                                    viewModel.saveLastRead(ayahNumber)
                                }
                            )
                        }
                    }
                }
            }

            NightReadingOverlay(visible = isNightOverlayActive)
        }
    }

    if (showOptionsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showOptionsSheet = false },
            sheetState = sheetState,
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)
                    .testTag("quran_reading_options_sheet")
            ) {
                Text(
                    text = stringResource(R.string.quran_display_settings),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                QuranDisplaySettingsSection(
                    fontFamily = fontFamilyChoice,
                    wordSpacing = wordSpacing,
                    onSelectFontFamily = { viewModel.setFontFamily(it) },
                    onSelectWordSpacing = { viewModel.setWordSpacing(it) }
                )
                if (loadedSurah != null) {
                    Spacer(modifier = Modifier.height(20.dp))
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = {
                            showOptionsSheet = false
                            showJumpDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("quran_jump_to_ayah_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.quran_jump_to_ayah))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            showOptionsSheet = false
                            assistantInitialAyah = currentVisibleAyah
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("quran_recitation_review_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.quran_recitation_review_title))
                    }
                    val firstTadabbur = surahTadabburs.firstOrNull()
                    if (firstTadabbur != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                showOptionsSheet = false
                                onOpenTadabbur(firstTadabbur.id)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quran_surah_tadabbur_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.quran_surah_tadabbur_action))
                        }
                    }
                }
            }
        }
    }

    if (showJumpDialog && loadedSurah != null) {
        JumpToAyahDialog(
            maxAyah = loadedSurah.ayahCount,
            onDismiss = { showJumpDialog = false },
            onJump = { targetAyah ->
                if (viewModel.jumpToAyah(targetAyah)) {
                    showJumpDialog = false
                    jumpRequest = targetAyah to System.nanoTime()
                    true
                } else {
                    false
                }
            }
        )
    }

    if (tafseerState.surahNumber != null) {
        TafseerBottomSheet(
            state = tafseerState,
            surahNameAr = loadedSurah?.name ?: "",
            onDismiss = { viewModel.closeTafseer() },
            onReloadTafseer = { _, ayahNum ->
                loadedSurah?.ayahs?.firstOrNull { it.number == ayahNum }?.let { ayah ->
                    viewModel.openTafseer(ayah)
                }
            },
            onSelectSource = { source ->
                viewModel.selectTafseerSource(source)
            }
        )
    }

    if (showReadingModeSheet) {
        ReadingModeBottomSheet(
            prefs = readingPrefs,
            showPageReaderControls = false,
            onSelectMode = { viewModel.setReadingMode(it) },
            onSelectDirection = { viewModel.setPageTurnDirection(it) },
            onToggleAllowRotation = {},
            onToggleAutoTurn = {},
            onSelectAutoTurnSpeed = {},
            onToggleKeepScreenOn = { viewModel.setKeepScreenOn(it) },
            onToggleNightAuto = { viewModel.setNightAutoAtNight(it) },
            onOpenWirdTargetDialog = { showWirdTargetDialog = true },
            onDismiss = { showReadingModeSheet = false }
        )
    }

    if (showWirdTargetDialog) {
        DailyWirdTargetDialog(
            currentUnit = readingPrefs.wirdUnit,
            currentTarget = readingPrefs.wirdTarget,
            onConfirm = { unit, target -> viewModel.setDailyWirdTarget(unit, target) },
            onDismiss = { showWirdTargetDialog = false }
        )
    }

    val assistantAyah = assistantInitialAyah
    if (assistantAyah != null && loadedSurah != null) {
        MemorizationAssistantSheet(
            surah = loadedSurah,
            initialAyahNumber = assistantAyah,
            onDismiss = { assistantInitialAyah = null }
        )
    }
}

@Composable
private fun SurahReadingContent(
    surah: QuranSurah,
    initialAyah: Int,
    fontSize: Float,
    fontFamily: FontFamily,
    wordSpacing: WordSpacing,
    bookmarkedAyahs: Set<Int>,
    memorizedAyahs: Set<Int>,
    hideTextForMemo: Boolean,
    revealedAyahs: Set<Int>,
    highlightedReviewAyah: Int?,
    jumpRequest: Pair<Int, Long>?,
    endWaqfa: Waqfa? = null,
    linkedTadabburId: String? = null,
    onOpenTadabbur: (String) -> Unit = {},
    onToggleFullscreen: () -> Unit,
    onToggleRevealAyah: (Int) -> Unit,
    onToggleMemorized: (Int) -> Unit,
    onRecitationReview: (QuranAyah) -> Unit,
    onCopyAyah: (QuranAyah) -> Unit,
    onViewTafseer: (QuranAyah) -> Unit,
    onShareAyah: (QuranAyah) -> Unit,
    onShareAyahImage: (QuranAyah) -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onSaveLastRead: (Int) -> Unit
) {
    val colors = SakinahThemeExt.colors
    // Surah 1 already has Bismillah as verse 1; Surah 9 (At-Tawbah) has no Bismillah
    val showBismillah = surah.number != 1 && surah.number != 9
    val listState = rememberLazyListState()
    var hasScrolledToInitial by remember(surah.number, initialAyah) { mutableStateOf(false) }

    val latestSurah by rememberUpdatedState(surah)
    val latestShowBismillah by rememberUpdatedState(showBismillah)
    val latestOnSave by rememberUpdatedState(onSaveLastRead)

    LaunchedEffect(surah.number, initialAyah) {
        if (initialAyah > 1) {
            onSaveLastRead(initialAyah.coerceAtMost(surah.ayahCount.coerceAtLeast(1)))
        }
        if (!hasScrolledToInitial && initialAyah > 1 && surah.ayahs.isNotEmpty()) {
            val targetIndex = ayahToListIndex(initialAyah, showBismillah, surah.ayahs.size)
            listState.scrollToItem(targetIndex)
            hasScrolledToInitial = true
        } else {
            hasScrolledToInitial = true
        }
    }

    LaunchedEffect(jumpRequest) {
        val targetAyah = jumpRequest?.first ?: return@LaunchedEffect
        if (surah.ayahs.isNotEmpty()) {
            val targetIndex = ayahToListIndex(targetAyah, showBismillah, surah.ayahs.size)
            listState.animateScrollToItem(targetIndex)
            latestOnSave(targetAyah.coerceIn(1, surah.ayahCount.coerceAtLeast(1)))
        }
    }

    LaunchedEffect(listState, surah.number, showBismillah) {
        snapshotFlow {
            resolveFirstVisibleAyah(
                firstVisibleIndex = listState.firstVisibleItemIndex,
                hasBismillah = showBismillah,
                maxAyah = surah.ayahCount
            )
        }
            .distinctUntilChanged()
            .drop(1)
            .collect { ayahNumber ->
                latestOnSave(ayahNumber)
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            val ayahNumber = resolveFirstVisibleAyah(
                firstVisibleIndex = listState.firstVisibleItemIndex,
                hasBismillah = latestShowBismillah,
                maxAyah = latestSurah.ayahCount
            )
            latestOnSave(ayahNumber)
        }
    }

    val tokens = SakinahThemeExt.tokens
    SakinahPatternBackground(
        modifier = Modifier.fillMaxSize(),
        tileSize = 76.dp,
        patternColor = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan,
        alpha = if (tokens.isArtMode) 0.04f else 0.025f
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .testTag("quran_reading_list"),
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
            ) {
                if (showBismillah) {
                    item(key = "bismillah_header") {
                        val bismillahSize = (fontSize + 2f).coerceAtMost(42f)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.quran_bismillah),
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = bismillahSize.sp,
                                    lineHeight = (bismillahSize * 1.8f * wordSpacing.multiplier).sp,
                                    textAlign = TextAlign.Center,
                                    color = tokens.accentGold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quran_bismillah_header")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                SakinahSectionDivider(
                                    color = tokens.accentGold,
                                    height = 12.dp,
                                    alpha = 0.65f,
                                    modifier = Modifier.widthIn(max = 220.dp)
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = surah.ayahs,
                    key = { _, ayah -> ayah.number }
                ) { index, ayah ->
                    val quranAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentWarm
                    val isAyahHidden = hideTextForMemo && ayah.number !in revealedAyahs
                    AyahRow(
                        ayah = ayah,
                        badgeColor = quranAccent,
                        fontSize = fontSize,
                        fontFamily = fontFamily,
                        wordSpacing = wordSpacing,
                        isBookmarked = ayah.number in bookmarkedAyahs,
                        isMemorized = ayah.number in memorizedAyahs,
                        isTextHidden = isAyahHidden,
                        isHighlightedReview = highlightedReviewAyah == ayah.number,
                        onRowTap = {
                            if (hideTextForMemo) onToggleRevealAyah(ayah.number)
                            else onToggleFullscreen()
                        },
                        onCopy = { onCopyAyah(ayah) },
                        onViewTafseer = { onViewTafseer(ayah) },
                        onShare = { onShareAyah(ayah) },
                        onShareImage = { onShareAyahImage(ayah) },
                        onToggleBookmark = { onToggleBookmark(ayah.number) },
                        onToggleMemorized = { onToggleMemorized(ayah.number) },
                        onRecitationReview = { onRecitationReview(ayah) }
                    )
                    if (index < surah.ayahs.lastIndex) {
                        HorizontalDivider(
                            color = colors.outline.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                val targetTadabburId = endWaqfa?.fullTadabburId ?: linkedTadabburId
                if (endWaqfa != null || targetTadabburId != null) {
                    item(key = "end_of_surah_waqfa") {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            SakinahCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp)
                                    .testTag("quran_end_waqfa_card"),
                                showPattern = true,
                                patternColor = tokens.accentMagenta,
                                patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f,
                                accentBorderColor = tokens.accentMagenta.copy(alpha = 0.45f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.PauseCircle,
                                            contentDescription = null,
                                            tint = tokens.accentMagenta,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.quran_end_waqfa_title),
                                            fontFamily = CairoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = tokens.accentMagenta
                                        )
                                    }
                                    if (endWaqfa != null) {
                                        Text(
                                            text = endWaqfa.shortTextAr,
                                            style = MaterialTheme.typography.bodyMedium,
                                            lineHeight = 24.sp,
                                            color = tokens.textPrimary
                                        )
                                        if (endWaqfa.refAr.isNotBlank()) {
                                            Text(
                                                text = endWaqfa.refAr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = tokens.textSecondary
                                            )
                                        }
                                    }
                                    if (!targetTadabburId.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = { onOpenTadabbur(targetTadabburId) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("quran_end_waqfa_tadabbur_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoStories,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(text = stringResource(R.string.waqfa_read_full_tadabbur))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AyahRow(
    ayah: QuranAyah,
    badgeColor: androidx.compose.ui.graphics.Color,
    fontSize: Float,
    fontFamily: FontFamily,
    wordSpacing: WordSpacing,
    isBookmarked: Boolean,
    isMemorized: Boolean,
    isTextHidden: Boolean,
    isHighlightedReview: Boolean,
    onRowTap: () -> Unit,
    onCopy: () -> Unit,
    onViewTafseer: () -> Unit,
    onShare: () -> Unit,
    onShareImage: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleMemorized: () -> Unit,
    onRecitationReview: () -> Unit
) {
    val badgeContentDesc = stringResource(R.string.quran_ayah_badge_cd, ayah.number)
    val tokens = SakinahThemeExt.tokens
    val showBadge = !ayah.text.contains('﴿')
    val displayText = remember(ayah.text, wordSpacing) {
        WordSpacingHelper.apply(ayah.text, wordSpacing)
    }

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    var showMenu by remember { mutableStateOf(false) }
    var lastTouchOffset by remember { mutableStateOf(Offset.Zero) }
    var rowHeightPx by remember { mutableIntStateOf(0) }

    Surface(
        color = if (isHighlightedReview) {
            tokens.accentMagenta.copy(alpha = 0.14f)
        } else {
            androidx.compose.ui.graphics.Color.Transparent
        },
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { rowHeightPx = it.height }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val down = event.changes.firstOrNull { it.pressed }
                        if (down != null) {
                            lastTouchOffset = down.position
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onRowTap,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    showMenu = true
                }
            )
            .testTag("quran_ayah_${ayah.number}")
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (isTextHidden) {
                    Text(
                        text = stringResource(R.string.quran_memo_tap_to_reveal),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Right,
                        color = tokens.accentCyan.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        text = displayText,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 1.8f * wordSpacing.multiplier).sp,
                        textAlign = TextAlign.Right,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (showBadge || isBookmarked || isMemorized) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        if (showBadge) {
                            Surface(
                                modifier = Modifier
                                    .size(34.dp)
                                    .semantics { contentDescription = badgeContentDesc },
                                shape = CircleShape,
                                color = badgeColor.copy(alpha = if (tokens.isArtMode) 0.18f else 0.13f),
                                border = BorderStroke(
                                    1.2.dp,
                                    badgeColor.copy(alpha = if (tokens.isArtMode) 0.55f else 0.45f)
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ArabicNumerals.toArabicIndic(ayah.number),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor
                                    )
                                }
                            }
                        }
                        if (isBookmarked) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.Bookmark,
                                contentDescription = stringResource(R.string.quran_bookmarks),
                                tint = tokens.accentMagenta,
                                modifier = Modifier
                                    .size(18.dp)
                                    .testTag("quran_ayah_bookmarked_${ayah.number}")
                            )
                        }
                        if (isMemorized) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = stringResource(R.string.quran_memo_memorized_badge),
                                tint = tokens.accentSuccess,
                                modifier = Modifier
                                    .size(18.dp)
                                    .testTag("quran_ayah_memorized_${ayah.number}")
                            )
                        }
                    }
                }
            }
        }

        val menuOffset = with(density) {
            DpOffset(
                x = lastTouchOffset.x.toDp(),
                y = (lastTouchOffset.y - rowHeightPx).toDp()
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            offset = menuOffset
        ) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.quran_copy)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.ContentCopy, contentDescription = null)
                },
                onClick = {
                    showMenu = false
                    onCopy()
                },
                modifier = Modifier.testTag("quran_context_copy_${ayah.number}")
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.quran_view_tafseer)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Article, contentDescription = null)
                },
                onClick = {
                    showMenu = false
                    onViewTafseer()
                },
                modifier = Modifier.testTag("quran_context_tafseer_${ayah.number}")
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.quran_recitation_review_title)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Mic, contentDescription = null)
                },
                onClick = {
                    showMenu = false
                    onRecitationReview()
                },
                modifier = Modifier.testTag("quran_context_recitation_${ayah.number}")
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (isMemorized) R.string.quran_memo_memorized_badge
                            else R.string.quran_memo_mark_memorized
                        )
                    )
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.CheckCircle, contentDescription = null)
                },
                onClick = {
                    showMenu = false
                    onToggleMemorized()
                },
                modifier = Modifier.testTag("quran_context_memorized_${ayah.number}")
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.quran_share)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Share, contentDescription = null)
                },
                onClick = {
                    showMenu = false
                    onShare()
                },
                modifier = Modifier.testTag("quran_context_share_${ayah.number}")
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.share_image_share_image_option)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Image, contentDescription = null)
                },
                onClick = {
                    showMenu = false
                    onShareImage()
                },
                modifier = Modifier.testTag("quran_context_share_image_${ayah.number}")
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (isBookmarked) {
                                R.string.quran_bookmark_remove
                            } else {
                                R.string.quran_bookmark_add
                            }
                        )
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isBookmarked) {
                            Icons.Outlined.BookmarkRemove
                        } else {
                            Icons.Outlined.BookmarkAdd
                        },
                        contentDescription = null
                    )
                },
                onClick = {
                    showMenu = false
                    onToggleBookmark()
                },
                modifier = Modifier.testTag("quran_context_bookmark_${ayah.number}")
            )
        }
    }
}

@Composable
private fun JumpToAyahDialog(
    maxAyah: Int,
    onDismiss: () -> Unit,
    onJump: (Int) -> Boolean
) {
    var input by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.quran_jump_to_ayah)) },
        text = {
            Column {
                OutlinedTextField(
                    value = input,
                    onValueChange = { text ->
                        if (text.all { it.isDigit() }) {
                            input = text
                            isError = false
                        }
                    },
                    label = { Text(text = stringResource(R.string.quran_jump_to_ayah_hint, maxAyah)) },
                    singleLine = true,
                    isError = isError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = if (isError) {
                        { Text(text = stringResource(R.string.quran_jump_invalid)) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_jump_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val number = input.toIntOrNull()
                    if (number != null && onJump(number)) {
                        isError = false
                    } else {
                        isError = true
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("quran_jump_confirm_button")
            ) {
                Text(text = stringResource(R.string.dialog_ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(text = stringResource(R.string.dialog_cancel))
            }
        }
    )
}

private fun ayahToListIndex(ayahNumber: Int, hasBismillah: Boolean, totalAyahs: Int): Int {
    val raw = if (hasBismillah) ayahNumber else ayahNumber - 1
    val maxIndex = if (hasBismillah) totalAyahs else (totalAyahs - 1).coerceAtLeast(0)
    return raw.coerceIn(0, maxIndex)
}

private fun resolveFirstVisibleAyah(
    firstVisibleIndex: Int,
    hasBismillah: Boolean,
    maxAyah: Int
): Int {
    val raw = if (hasBismillah) firstVisibleIndex else firstVisibleIndex + 1
    return raw.coerceIn(1, maxAyah.coerceAtLeast(1))
}

private fun copyAyahToClipboard(context: Context, originalText: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("ayah", originalText)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, context.getString(R.string.quran_copied), Toast.LENGTH_SHORT).show()
}

private fun shareAyahText(context: Context, surah: QuranSurah, ayah: QuranAyah) {
    val footer = context.getString(R.string.quran_share_footer)
    val shareText = "${ayah.text}\n\nسورة ${surah.name} - آية ${ayah.number}\n\n$footer"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooser = Intent.createChooser(intent, context.getString(R.string.quran_share_title))
    context.startActivity(chooser)
}
