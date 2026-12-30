package com.logicart.sakinah.feature.hadith

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.hadith.HadithLoader
import com.logicart.sakinah.core.hadith.RiyadChapter
import com.logicart.sakinah.core.hadith.RiyadFile
import com.logicart.sakinah.core.hadith.RiyadHadith
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ui.PackDownloadCard
import com.logicart.sakinah.core.packs.ui.rememberPackManager
import com.logicart.sakinah.core.packs.ui.rememberSettingsRepository
import com.logicart.sakinah.core.packs.ui.triggerPackDownload
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import com.logicart.sakinah.core.ui.isArabicLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiyadChaptersScreen(
    onBack: () -> Unit,
    onOpenChapter: (Int) -> Unit,
    onOpenHadith: (Int) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val isArabic = isArabicLocale()
    val accent = tokens.accentGold

    var query by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val packManager = rememberPackManager()
    val settingsRepo = rememberSettingsRepository()
    val packStates = packManager?.states?.collectAsState()?.value ?: emptyMap()
    val packState = packStates[PackIds.HADITH_RIYAD] ?: PackState.NotInstalled
    val packTick = packManager?.packChangedTick?.collectAsState()?.value ?: 0L

    var isLoading by remember { mutableStateOf(true) }
    var riyadData by remember { mutableStateOf<RiyadFile?>(null) }

    LaunchedEffect(context, packTick, packState is PackState.Installed) {
        isLoading = true
        riyadData = withContext(Dispatchers.IO) { HadithLoader.loadRiyad(context) }
        isLoading = false
    }

    val chapterCounts = remember(riyadData) {
        riyadData?.hadiths?.groupingBy { it.chapterId }?.eachCount().orEmpty()
    }
    val chapterMap = remember(riyadData) {
        riyadData?.chapters?.associateBy { it.id }.orEmpty()
    }

    val searchResults by produceState<List<RiyadHadith>>(
        initialValue = emptyList(),
        key1 = query,
        key2 = riyadData
    ) {
        val data = riyadData
        val q = query.trim()
        value = if (data == null || q.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) {
                HadithLoader.searchRiyad(context, q)
            }
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.hadith_riyad_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("riyad_chapters_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background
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
            val data = riyadData
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
            } else if (data == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PackDownloadCard(
                        packId = PackIds.HADITH_RIYAD,
                        packState = packState,
                        packMeta = packManager?.resolveMeta(PackIds.HADITH_RIYAD),
                        titleOverride = stringResource(
                            R.string.pack_hadith_missing_title,
                            stringResource(R.string.hadith_riyad_title)
                        ),
                        bodyOverride = stringResource(R.string.pack_hadith_missing_body),
                        onDownload = {
                            coroutineScope.launch {
                                triggerPackDownload(packManager, settingsRepo, PackIds.HADITH_RIYAD)
                            }
                        },
                        onCancel = { packManager?.cancelDownload(PackIds.HADITH_RIYAD) },
                        onRetry = {
                            coroutineScope.launch {
                                triggerPackDownload(packManager, settingsRepo, PackIds.HADITH_RIYAD)
                            }
                        }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                ) {
                    // Search bar
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.hadith_riyad_search_hint),
                                color = tokens.textSecondary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = accent
                            )
                        },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.testTag("riyad_search_clear_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Clear,
                                        contentDescription = stringResource(R.string.dialog_close),
                                        tint = accent
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = tokens.surfaceVariant,
                            unfocusedContainerColor = tokens.surfaceVariant,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = accent.copy(alpha = 0.28f),
                            cursorColor = accent,
                            focusedTextColor = tokens.textPrimary,
                            unfocusedTextColor = tokens.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .heightIn(min = 56.dp)
                            .testTag("riyad_search_input")
                    )

                    if (query.isBlank()) {
                        // Chapter List (20 Books of Riyad as-Salihin)
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("riyad_chapters_list"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(data.chapters, key = { _, it -> it.id }) { index, chapter ->
                                StaggeredFadeIn(index = index.coerceAtMost(8)) {
                                    RiyadChapterCard(
                                        chapter = chapter,
                                        count = chapterCounts[chapter.id] ?: 0,
                                        isArabic = isArabic,
                                        onClick = { onOpenChapter(chapter.id) }
                                    )
                                }
                            }
                            item(key = "bottom_space") {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    } else {
                        // Search Results
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("riyad_search_results_list"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (searchResults.isEmpty()) {
                                item(key = "no_results") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SearchOff,
                                            contentDescription = null,
                                            tint = accent.copy(alpha = 0.5f),
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.hadith_riyad_no_results),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            } else {
                                items(searchResults, key = { it.number }) { hadith ->
                                    val chapter = chapterMap[hadith.chapterId]
                                    val chTitle = chapter?.let {
                                        if (isArabic) it.titleAr else it.titleEn.ifBlank { it.titleAr }
                                    }.orEmpty()
                                    SakinahCard(
                                        accentBorderColor = accent.copy(alpha = 0.25f),
                                        onClick = { onOpenHadith(hadith.number) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("riyad_search_result_${hadith.number}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = accent.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.hadith_number_label, hadith.number),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accent,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.weight(1f))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = accent.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Text(
                                                text = if (isArabic) hadith.arabic else hadith.translationEn.ifBlank { hadith.arabic },
                                                fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (chTitle.isNotBlank()) {
                                                Text(
                                                    text = chTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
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
}

@Composable
private fun RiyadChapterCard(
    chapter: RiyadChapter,
    count: Int,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val tokens = LocalSakinahColors2.current
    val accent = tokens.accentGold
    SakinahCard(
        accentBorderColor = accent.copy(alpha = if (tokens.isArtMode) 0.28f else 0.2f),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("riyad_chapter_card_${chapter.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (chapter.id + 1).toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) chapter.titleAr else chapter.titleEn.ifBlank { chapter.titleAr },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.hadith_riyad_chapter_hadiths_count, count),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = accent.copy(alpha = 0.75f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
