package com.logicart.sakinah.feature.quran

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.quran.AutoPageTurnLogic
import com.logicart.sakinah.core.quran.JuzData
import com.logicart.sakinah.core.quran.MemorizationProgressLogic
import com.logicart.sakinah.core.quran.Mushaf15LineLoader
import com.logicart.sakinah.core.quran.Mushaf15LinePage
import com.logicart.sakinah.core.quran.MushafPage
import com.logicart.sakinah.core.quran.MushafPageFitLogic
import com.logicart.sakinah.core.quran.NightModeHelper
import com.logicart.sakinah.core.quran.PageMetadataLoader
import com.logicart.sakinah.core.quran.PageTurnDirection
import com.logicart.sakinah.core.quran.QuranReadingMode
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.core.utils.ArabicNumerals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranPageScreen(
    initialPage: Int,
    onBack: () -> Unit,
    onSwitchToAyahView: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onShareAyah: (surahNumber: Int, ayahNumber: Int) -> Unit = { _, _ -> },
    viewModel: QuranPageViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val colors = SakinahThemeExt.colors
    val coroutineScope = rememberCoroutineScope()
    val fontSize by viewModel.fontSize.collectAsStateWithLifecycle()
    val readingPrefs by viewModel.readingPrefs.collectAsStateWithLifecycle()
    val bookmarksList by viewModel.bookmarksList.collectAsStateWithLifecycle()
    val bookmarkedKeys by viewModel.bookmarkedKeys.collectAsStateWithLifecycle()
    val tafseerState by viewModel.tafseerState.collectAsStateWithLifecycle()
    val tafseerSurahNameAr by viewModel.tafseerSurahNameAr.collectAsStateWithLifecycle()

    var isFullscreen by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showReadingModeSheet by remember { mutableStateOf(false) }
    var showWirdTargetDialog by remember { mutableStateOf(false) }
    var memoCurrentRepeat by remember { mutableIntStateOf(0) }
    var memoHideText by remember { mutableStateOf(false) }
    var memoRepeatPageLock by remember { mutableStateOf(false) }
    var reviewBookmarkIdx by remember { mutableIntStateOf(0) }
    var isAutoTurnUserPaused by remember { mutableStateOf(false) }
    var lastInteractionMs by remember { mutableLongStateOf(0L) }

    KeepScreenOnEffect(enabled = readingPrefs.keepScreenOn)
    MushafOrientationEffect(allowRotation = readingPrefs.allowRotation)

    val pagesBundleState by produceState<Pair<List<MushafPage>, Map<Int, Mushaf15LinePage>>?>(
        initialValue = null,
        context
    ) {
        value = withContext(Dispatchers.IO) {
            val meta = PageMetadataLoader.getPages(context)
            val lines = Mushaf15LineLoader.ensureLoaded(context)
            meta to lines
        }
    }

    val pages = pagesBundleState?.first
    val linePagesMap = pagesBundleState?.second.orEmpty()
    val clampedInitial = initialPage.coerceIn(1, PageMetadataLoader.getTotalPages())

    LaunchedEffect(clampedInitial) {
        viewModel.markPageModeActive(clampedInitial)
    }

    if (pages == null) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.quran_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.background,
                        titleContentColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }

    if (pages.isEmpty()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.quran_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.background,
                        titleContentColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.quran_error),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.muted
                )
            }
        }
        return
    }

    val initialIndex = (clampedInitial - 1).coerceIn(0, pages.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { pages.size }
    )
    val lazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialIndex
    )
    val isVerticalMode = readingPrefs.pageTurnDirection == PageTurnDirection.VERTICAL

    val currentPageIndex by remember(isVerticalMode) {
        derivedStateOf {
            if (isVerticalMode) {
                lazyListState.firstVisibleItemIndex.coerceIn(0, pages.lastIndex)
            } else {
                pagerState.currentPage.coerceIn(0, pages.lastIndex)
            }
        }
    }

    LaunchedEffect(isVerticalMode) {
        if (isVerticalMode) {
            val target = pagerState.currentPage.coerceIn(0, pages.lastIndex)
            if (lazyListState.firstVisibleItemIndex != target) {
                lazyListState.scrollToItem(target)
            }
        } else {
            val target = lazyListState.firstVisibleItemIndex.coerceIn(0, pages.lastIndex)
            if (pagerState.currentPage != target) {
                pagerState.scrollToPage(target)
            }
        }
    }

    val currentPageObj = pages.getOrNull(currentPageIndex) ?: pages.first()
    val isCurrentBookmarked = "${currentPageObj.startSurah}:${currentPageObj.startAyah}" in bookmarkedKeys
    val effectiveFontSize = if (readingPrefs.readingMode == QuranReadingMode.ROAD) {
        maxOf(fontSize, 26f)
    } else {
        fontSize
    }
    val isCompactChrome = readingPrefs.readingMode == QuranReadingMode.ROAD
    val isAutoTurnEffective = AutoPageTurnLogic.isAutoTurnEnabled(
        mode = readingPrefs.readingMode,
        autoTurnSettingEnabled = readingPrefs.autoPageTurnEnabled
    )
    val autoTurnSpeedSec = AutoPageTurnLogic.effectiveSpeedSeconds(
        mode = readingPrefs.readingMode,
        configuredSeconds = readingPrefs.autoPageTurnSeconds
    )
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
    val highlightedReviewKey = activeReviewBookmark?.let { "${it.surahNumber}:${it.ayahNumber}" }

    LaunchedEffect(currentPageIndex) {
        viewModel.saveCurrentPage(currentPageObj.pageNumber)
        memoCurrentRepeat = 0
    }

    LaunchedEffect(
        isAutoTurnEffective,
        autoTurnSpeedSec,
        isAutoTurnUserPaused,
        memoRepeatPageLock,
        currentPageIndex,
        isVerticalMode,
        lastInteractionMs
    ) {
        val cooldown = AutoPageTurnLogic.interactionCooldownRemainingMs(
            lastInteractionMs = lastInteractionMs,
            nowMs = System.currentTimeMillis()
        )
        if (cooldown > 0L) delay(cooldown)
        if (AutoPageTurnLogic.shouldAdvanceTick(
                autoTurnActive = isAutoTurnEffective,
                repeatPageLock = readingPrefs.readingMode == QuranReadingMode.MEMORIZATION && memoRepeatPageLock,
                isUserPaused = isAutoTurnUserPaused,
                currentPageIndex = currentPageIndex,
                lastPageIndex = pages.lastIndex
            )
        ) {
            delay(autoTurnSpeedSec * 1000L)
            val isScrolling = if (isVerticalMode) {
                lazyListState.isScrollInProgress
            } else {
                pagerState.isScrollInProgress
            }
            if (!isScrolling) {
                val targetIndex = AutoPageTurnLogic.nextPageIndex(
                    currentIndex = currentPageIndex,
                    lastPageIndex = pages.lastIndex,
                    repeatCurrentPage = false
                )
                if (targetIndex != null && targetIndex != currentPageIndex) {
                    if (isVerticalMode) {
                        lazyListState.animateScrollToItem(targetIndex)
                    } else {
                        pagerState.animateScrollToPage(targetIndex)
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.background,
        topBar = {
            if (!isFullscreen) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.mushaf_mode_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (readingPrefs.readingMode != QuranReadingMode.NORMAL && !isCompactChrome) {
                                Text(
                                    text = stringResource(readingModeLabelRes(readingPrefs.readingMode)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.accentCyan
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("quran_page_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = tokens.textPrimary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showReadingModeSheet = true },
                            modifier = Modifier.testTag("quran_reading_mode_button")
                        ) {
                            Icon(
                                imageVector = readingModeIcon(readingPrefs.readingMode),
                                contentDescription = stringResource(R.string.quran_reading_mode_title),
                                tint = if (readingPrefs.readingMode == QuranReadingMode.NORMAL) {
                                    tokens.textPrimary
                                } else {
                                    tokens.accentCyan
                                }
                            )
                        }
                        IconButton(
                            onClick = {
                                viewModel.switchToAyahMode(
                                    surahNumber = currentPageObj.startSurah,
                                    ayahNumber = currentPageObj.startAyah
                                )
                                onSwitchToAyahView(
                                    currentPageObj.startSurah,
                                    currentPageObj.startAyah
                                )
                            },
                            modifier = Modifier.testTag("quran_switch_to_ayah_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = stringResource(R.string.quran_switch_to_ayah),
                                tint = tokens.textPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = tokens.background
                    )
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!isFullscreen) {
                    when (readingPrefs.readingMode) {
                        QuranReadingMode.MEMORIZATION -> {
                            val currentKey = MemorizationProgressLogic.keyFor(
                                currentPageObj.startSurah,
                                currentPageObj.startAyah
                            )
                            val memorizedInPageSurah = MemorizationProgressLogic.countMemorizedInSurah(
                                readingPrefs.memorizedAyahKeys,
                                currentPageObj.startSurah
                            )
                            MemorizationModeBar(
                                repeatTarget = readingPrefs.memoRepeatTarget,
                                currentRepeat = memoCurrentRepeat,
                                hideText = memoHideText,
                                repeatPageLock = memoRepeatPageLock,
                                memorizedCountLabel = stringResource(
                                    R.string.quran_memo_progress_summary,
                                    memorizedInPageSurah,
                                    readingPrefs.memorizedAyahKeys.size.coerceAtLeast(memorizedInPageSurah)
                                ),
                                isCurrentMemorized = currentKey in readingPrefs.memorizedAyahKeys,
                                onStepRepeat = {
                                    memoCurrentRepeat = if (memoCurrentRepeat >= readingPrefs.memoRepeatTarget) 1
                                    else memoCurrentRepeat + 1
                                },
                                onResetRepeat = { memoCurrentRepeat = 0 },
                                onSelectRepeatTarget = { target ->
                                    viewModel.setMemoRepeatTarget(target)
                                    memoCurrentRepeat = 0
                                },
                                onToggleHideText = { memoHideText = !memoHideText },
                                onToggleRepeatPageLock = { memoRepeatPageLock = !memoRepeatPageLock },
                                onToggleMarkMemorized = {
                                    viewModel.toggleAyahMemorized(
                                        currentPageObj.startSurah,
                                        currentPageObj.startAyah
                                    )
                                }
                            )
                        }
                        QuranReadingMode.REVIEW -> {
                            val bm = activeReviewBookmark
                            val label = if (bm != null) {
                                stringResource(R.string.quran_bookmark_label, bm.surahNumber, bm.ayahNumber)
                            } else {
                                stringResource(R.string.quran_page_of, currentPageObj.pageNumber, pages.size)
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
                                        val page = PageMetadataLoader.getPageForAyah(
                                            context,
                                            target.surahNumber,
                                            target.ayahNumber
                                        ) ?: 1
                                        val targetIdx = (page - 1).coerceIn(0, pages.lastIndex)
                                        coroutineScope.launch {
                                            if (isVerticalMode) {
                                                lazyListState.animateScrollToItem(targetIdx)
                                            } else {
                                                pagerState.animateScrollToPage(targetIdx)
                                            }
                                        }
                                    }
                                },
                                onNextBookmark = {
                                    if (bookmarksList.isNotEmpty()) {
                                        val nextIdx = (safeReviewIndex + 1) % bookmarksList.size
                                        reviewBookmarkIdx = nextIdx
                                        val target = bookmarksList[nextIdx]
                                        val page = PageMetadataLoader.getPageForAyah(
                                            context,
                                            target.surahNumber,
                                            target.ayahNumber
                                        ) ?: 1
                                        val targetIdx = (page - 1).coerceIn(0, pages.lastIndex)
                                        coroutineScope.launch {
                                            if (isVerticalMode) {
                                                lazyListState.animateScrollToItem(targetIdx)
                                            } else {
                                                pagerState.animateScrollToPage(targetIdx)
                                            }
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

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.any { it.pressed }) {
                                        lastInteractionMs = System.currentTimeMillis()
                                    }
                                }
                            }
                        }
                ) {
                    if (isVerticalMode) {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val pageHeightDp = MushafPageFitLogic
                                .computeVerticalPageHeightDp(maxWidth.value)
                                .dp
                            LazyColumn(
                                state = lazyListState,
                                verticalArrangement = Arrangement.spacedBy(0.dp),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("mushaf_vertical_pager")
                            ) {
                                items(
                                    count = pages.size,
                                    key = { idx -> pages[idx].pageNumber }
                                ) { pageIndex ->
                                    val page = pages[pageIndex]
                                    val juzInfo = remember(page.pageNumber, pages) {
                                        JuzData.computeJuzHizbRub(page, pages)
                                    }
                                    MushafPageView(
                                        page = page,
                                        juzInfo = juzInfo,
                                        fontSize = effectiveFontSize,
                                        isFullscreen = isFullscreen,
                                        linePage = linePagesMap[page.pageNumber],
                                        hideTextForMemo = readingPrefs.readingMode == QuranReadingMode.MEMORIZATION && memoHideText,
                                        highlightedAyahKey = highlightedReviewKey,
                                        isCompactChrome = isCompactChrome,
                                        isContinuousVertical = true,
                                        onRevealPageText = { memoHideText = false },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = pageHeightDp)
                                    )
                                }
                            }
                        }
                    } else {
                        // RTL-aware pager: in RTL, swiping LEFT advances to the next page (index + 1)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                pageSpacing = 8.dp,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("mushaf_horizontal_pager")
                            ) { pageIndex ->
                                val page = pages[pageIndex]
                                val juzInfo = remember(page.pageNumber, pages) {
                                    JuzData.computeJuzHizbRub(page, pages)
                                }
                                MushafPageView(
                                    page = page,
                                    juzInfo = juzInfo,
                                    fontSize = effectiveFontSize,
                                    isFullscreen = isFullscreen,
                                    linePage = linePagesMap[page.pageNumber],
                                    hideTextForMemo = readingPrefs.readingMode == QuranReadingMode.MEMORIZATION && memoHideText,
                                    highlightedAyahKey = highlightedReviewKey,
                                    isCompactChrome = isCompactChrome,
                                    isContinuousVertical = false,
                                    onRevealPageText = { memoHideText = false },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    if (isAutoTurnEffective) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 12.dp, start = 14.dp)
                        ) {
                            AutoPageTurnPill(
                                speedSeconds = autoTurnSpeedSec,
                                isPaused = isAutoTurnUserPaused,
                                isRoadMode = readingPrefs.readingMode == QuranReadingMode.ROAD,
                                onTogglePause = { isAutoTurnUserPaused = !isAutoTurnUserPaused }
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !isFullscreen,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    val barAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = tokens.surfaceVariant.copy(alpha = 0.96f),
                            border = BorderStroke(1.dp, barAccent.copy(alpha = 0.42f)),
                            tonalElevation = 4.dp,
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .testTag("mushaf_bottom_toolbar")
                        ) {
                            val clampedToolbarFont = fontSize.coerceIn(
                                QuranPageViewModel.MIN_PAGE_FONT_SIZE,
                                QuranPageViewModel.MAX_PAGE_FONT_SIZE
                            )
                            val canDecreaseFont = clampedToolbarFont > QuranPageViewModel.MIN_PAGE_FONT_SIZE
                            val canIncreaseFont = clampedToolbarFont < QuranPageViewModel.MAX_PAGE_FONT_SIZE
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                // 1. Bookmark page
                                IconButton(
                                    onClick = {
                                        viewModel.toggleBookmark(
                                            surahNumber = currentPageObj.startSurah,
                                            ayahNumber = currentPageObj.startAyah
                                        )
                                    },
                                    modifier = Modifier.testTag("mushaf_bookmark_button")
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = stringResource(R.string.mushaf_bookmark_page),
                                        tint = if (isCurrentBookmarked) barAccent else tokens.textPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                // 2. Tafseer
                                IconButton(
                                    onClick = {
                                        viewModel.openTafseerForPage(
                                            surahNumber = currentPageObj.startSurah,
                                            ayahNumber = currentPageObj.startAyah
                                        )
                                    },
                                    modifier = Modifier.testTag("mushaf_tafseer_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Article,
                                        contentDescription = stringResource(R.string.tafseer_title),
                                        tint = tokens.textPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                // 3. Fullscreen / Focus Reading
                                IconButton(
                                    onClick = { isFullscreen = true },
                                    modifier = Modifier.testTag("mushaf_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Fullscreen,
                                        contentDescription = stringResource(R.string.mushaf_fullscreen),
                                        tint = tokens.textPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                // 4. Font Size A- / A+
                                IconButton(
                                    onClick = { viewModel.decreaseFontSize() },
                                    enabled = canDecreaseFont,
                                    modifier = Modifier.testTag("mushaf_font_decrease_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.TextDecrease,
                                        contentDescription = stringResource(R.string.quran_font_size_decrease),
                                        tint = if (canDecreaseFont) {
                                            tokens.textPrimary
                                        } else {
                                            tokens.textSecondary.copy(alpha = 0.38f)
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.increaseFontSize() },
                                    enabled = canIncreaseFont,
                                    modifier = Modifier.testTag("mushaf_font_increase_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.TextIncrease,
                                        contentDescription = stringResource(R.string.quran_font_size_increase),
                                        tint = if (canIncreaseFont) {
                                            tokens.textPrimary
                                        } else {
                                            tokens.textSecondary.copy(alpha = 0.38f)
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // 5. Share as Image
                                IconButton(
                                    onClick = {
                                        onShareAyah(
                                            currentPageObj.startSurah,
                                            currentPageObj.startAyah
                                        )
                                    },
                                    modifier = Modifier.testTag("mushaf_share_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = stringResource(R.string.mushaf_share_page),
                                        tint = tokens.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // 6. Page / Juz Jump
                                IconButton(
                                    onClick = { showJumpDialog = true },
                                    modifier = Modifier.testTag("mushaf_jump_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tag,
                                        contentDescription = stringResource(R.string.mushaf_jump_title),
                                        tint = barAccent,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                // 7. Reader Mode & Settings
                                IconButton(
                                    onClick = { showReadingModeSheet = true },
                                    modifier = Modifier.testTag("mushaf_mode_toolbar_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = stringResource(R.string.quran_reading_mode_title),
                                        tint = tokens.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isFullscreen) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = tokens.surfaceVariant.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 14.dp)
                ) {
                    IconButton(
                        onClick = { isFullscreen = false },
                        modifier = Modifier.testTag("mushaf_exit_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FullscreenExit,
                            contentDescription = stringResource(R.string.mushaf_exit_fullscreen),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            NightReadingOverlay(visible = isNightOverlayActive)
        }
    }

    if (tafseerState.surahNumber != null && tafseerState.ayahNumber != null) {
        TafseerBottomSheet(
            state = tafseerState,
            surahNameAr = tafseerSurahNameAr,
            onDismiss = { viewModel.closeTafseer() },
            onReloadTafseer = { surahNum, ayahNum ->
                viewModel.openTafseerForPage(surahNum, ayahNum)
            },
            onSelectSource = { source ->
                viewModel.selectTafseerSource(source)
            }
        )
    }

    if (showJumpDialog) {
        MushafPageJumpDialog(
            currentPage = currentPageObj.pageNumber,
            totalPages = pages.size,
            onJumpToPage = { targetPage ->
                val targetIndex = (targetPage - 1).coerceIn(0, pages.lastIndex)
                showJumpDialog = false
                coroutineScope.launch {
                    if (isVerticalMode) {
                        lazyListState.scrollToItem(targetIndex)
                    } else {
                        pagerState.scrollToPage(targetIndex)
                    }
                }
            },
            onJumpToJuz = { juz ->
                val pageNum = PageMetadataLoader.getPageForAyah(context, juz.startSurah, juz.startAyah)
                    ?: ((juz.number - 1) * 20 + 1)
                val targetIndex = (pageNum - 1).coerceIn(0, pages.lastIndex)
                showJumpDialog = false
                coroutineScope.launch {
                    if (isVerticalMode) {
                        lazyListState.scrollToItem(targetIndex)
                    } else {
                        pagerState.scrollToPage(targetIndex)
                    }
                }
            },
            onDismiss = { showJumpDialog = false }
        )
    }

    if (showReadingModeSheet) {
        ReadingModeBottomSheet(
            prefs = readingPrefs,
            showPageReaderControls = true,
            onSelectMode = { viewModel.setReadingMode(it) },
            onSelectDirection = { viewModel.setPageTurnDirection(it) },
            onToggleAllowRotation = { viewModel.setAllowRotation(it) },
            onToggleAutoTurn = { viewModel.setAutoPageTurnEnabled(it) },
            onSelectAutoTurnSpeed = { viewModel.setAutoPageTurnSeconds(it) },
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
}

@Composable
private fun MushafPageJumpDialog(
    currentPage: Int,
    totalPages: Int,
    onJumpToPage: (Int) -> Unit,
    onJumpToJuz: (com.logicart.sakinah.core.quran.JuzBoundary) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val isArabic = isArabicLocale()
    var pageInput by remember(currentPage) { mutableStateOf(currentPage.toString()) }
    val parsedPage = pageInput.toIntOrNull()?.takeIf { it in 1..totalPages }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surfaceVariant,
        titleContentColor = tokens.textPrimary,
        title = {
            Text(
                text = stringResource(R.string.mushaf_jump_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { raw ->
                            if (raw.all { it.isDigit() } && raw.length <= 3) {
                                pageInput = raw
                            }
                        },
                        label = { Text(stringResource(R.string.mushaf_jump_page_hint, totalPages)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mushaf_jump_page_input")
                    )
                    Button(
                        onClick = { parsedPage?.let(onJumpToPage) },
                        enabled = parsedPage != null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mushaf_jump_go_button")
                    ) {
                        Text(stringResource(R.string.mushaf_jump_go))
                    }
                }

                HorizontalDivider(color = tokens.cardBorder)
                Text(
                    text = stringResource(R.string.mushaf_jump_by_juz),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    items(JuzData.all, key = { it.number }) { juz ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onJumpToJuz(juz) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("mushaf_jump_juz_${juz.number}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isArabic) {
                                    JuzData.arabicTitle(juz.number)
                                } else {
                                    stringResource(R.string.quran_juz_n, juz.number)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (isArabic) ArabicNumerals.toArabicIndic(juz.number) else juz.number.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.dialog_close))
            }
        }
    )
}
