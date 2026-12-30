package com.logicart.sakinah.feature.hadith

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.hadith.HadithLoader
import com.logicart.sakinah.core.hadith.SahihCollectionFile
import com.logicart.sakinah.core.hadith.SahihHadith
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ui.PackDownloadCard
import com.logicart.sakinah.core.packs.ui.rememberPackManager
import com.logicart.sakinah.core.packs.ui.rememberSettingsRepository
import com.logicart.sakinah.core.packs.ui.triggerPackDownload
import com.logicart.sakinah.core.ui.SakinahCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SahihCollectionScreen(
    source: String,
    onBack: () -> Unit,
    onOpenHadith: (Int) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val accent = when (source) {
        "bukhari" -> tokens.accentLime
        "muslim" -> tokens.accentViolet
        "abudawud" -> tokens.accentCyan
        "tirmidhi" -> tokens.accentWarm
        "nasai" -> tokens.accentMagenta
        else -> tokens.accentGold
    }
    val titleRes = when (source) {
        "bukhari" -> R.string.hadith_bukhari_title
        "muslim" -> R.string.hadith_muslim_title
        "abudawud" -> R.string.hadith_abudawud_title
        "tirmidhi" -> R.string.hadith_tirmidhi_title
        "nasai" -> R.string.hadith_nasai_title
        "ibnmajah" -> R.string.hadith_ibnmajah_title
        else -> R.string.hadith_muslim_title
    }
    val isSunan = source in setOf("abudawud", "tirmidhi", "nasai", "ibnmajah")

    var query by remember { mutableStateOf("") }
    var selectedBookId by remember { mutableStateOf<Int?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val packManager = rememberPackManager()
    val settingsRepo = rememberSettingsRepository()
    val packId = HadithLoader.packIdForSource(source)
    val packStates = packManager?.states?.collectAsState()?.value ?: emptyMap()
    val packState = packId?.let { packStates[it] } ?: PackState.NotInstalled
    val packTick = packManager?.packChangedTick?.collectAsState()?.value ?: 0L

    var isLoading by remember { mutableStateOf(true) }
    var collectionData by remember { mutableStateOf<SahihCollectionFile?>(null) }

    LaunchedEffect(source, context, packTick, packState is PackState.Installed) {
        isLoading = true
        collectionData = withContext(Dispatchers.IO) {
            when (source) {
                "bukhari" -> HadithLoader.loadBukhari(context)
                "abudawud" -> HadithLoader.loadAbuDawud(context)
                "tirmidhi" -> HadithLoader.loadTirmidhi(context)
                "nasai" -> HadithLoader.loadNasai(context)
                "ibnmajah" -> HadithLoader.loadIbnMajah(context)
                else -> HadithLoader.loadMuslim(context)
            }
        }
        isLoading = false
    }

    val chapterMap = remember(collectionData) {
        collectionData?.chapters?.associateBy { it.id }.orEmpty()
    }
    val selectableChapters = remember(collectionData) {
        collectionData?.chapters?.filter { it.titleEn.isNotBlank() }.orEmpty()
    }

    val filteredHadiths by produceState<List<SahihHadith>>(
        initialValue = emptyList(),
        key1 = collectionData,
        key2 = query,
        key3 = selectedBookId
    ) {
        val data = collectionData
        value = if (data == null) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) {
                HadithLoader.searchSahih(data, query, selectedBookId)
            }
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(titleRes),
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
                        modifier = Modifier.testTag("sahih_${source}_back_button")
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
            val loaded = collectionData
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
            } else if (loaded == null && packId != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PackDownloadCard(
                        packId = packId,
                        packState = packState,
                        packMeta = packManager?.resolveMeta(packId),
                        titleOverride = stringResource(
                            R.string.pack_hadith_missing_title,
                            stringResource(titleRes)
                        ),
                        bodyOverride = stringResource(R.string.pack_hadith_missing_body),
                        onDownload = {
                            coroutineScope.launch {
                                triggerPackDownload(packManager, settingsRepo, packId)
                            }
                        },
                        onCancel = { packManager?.cancelDownload(packId) },
                        onRetry = {
                            coroutineScope.launch {
                                triggerPackDownload(packManager, settingsRepo, packId)
                            }
                        }
                    )
                }
            } else if (loaded != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.hadith_sahih_search_hint),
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
                                    modifier = Modifier.testTag("sahih_search_clear_button")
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
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .heightIn(min = 56.dp)
                            .testTag("sahih_search_input")
                    )

                    if (selectableChapters.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sahih_book_filter_row")
                        ) {
                            item(key = "all_books") {
                                FilterChip(
                                    selected = selectedBookId == null,
                                    onClick = { selectedBookId = null },
                                    label = { Text(stringResource(R.string.hadith_sahih_all_books)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent.copy(alpha = 0.22f),
                                        selectedLabelColor = accent
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sahih_book_chip_all")
                                )
                            }
                            items(selectableChapters, key = { it.id }) { chapter ->
                                val isSelected = selectedBookId == chapter.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedBookId = if (isSelected) null else chapter.id
                                    },
                                    label = {
                                        Text(
                                            text = "${chapter.id}. ${chapter.titleEn}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent.copy(alpha = 0.22f),
                                        selectedLabelColor = accent
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sahih_book_chip_${chapter.id}")
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sahih_hadith_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isSunan) {
                            item(key = "sunan_disclaimer") {
                                SakinahCard(
                                    accentBorderColor = tokens.accentWarm.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sunan_disclaimer_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = tokens.accentWarm,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.hadith_sunan_disclaimer,
                                                stringResource(titleRes)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                        if (filteredHadiths.isEmpty()) {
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
                            items(filteredHadiths, key = { it.id }) { hadith ->
                                val bookTitle = chapterMap[hadith.book]?.titleEn.orEmpty()
                                SakinahCard(
                                    accentBorderColor = accent.copy(alpha = 0.26f),
                                    onClick = { onOpenHadith(hadith.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sahih_hadith_card_${hadith.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                            if (bookTitle.isNotBlank()) {
                                                Text(
                                                    text = bookTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = tokens.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                            if (hadith.grade.isNotBlank()) {
                                                val gLow = hadith.grade.lowercase()
                                                val gColor = when {
                                                    "mawdu" in gLow || "fabricated" in gLow || "batil" in gLow ->
                                                        MaterialTheme.colorScheme.error
                                                    "daif" in gLow || "weak" in gLow ->
                                                        tokens.accentWarm
                                                    "sahih" in gLow || "hasan" in gLow ->
                                                        tokens.accentSuccess
                                                    else -> tokens.textSecondary
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = gColor.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = hadith.grade,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = gColor,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = accent.copy(alpha = 0.7f),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = hadith.arabic,
                                                fontFamily = CairoFamily,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = tokens.textPrimary,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "bottom_space") {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}
