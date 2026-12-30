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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.logicart.sakinah.core.hadith.RiyadHadith
import com.logicart.sakinah.core.packs.PackIds
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ui.PackDownloadCard
import com.logicart.sakinah.core.packs.ui.rememberPackManager
import com.logicart.sakinah.core.packs.ui.rememberSettingsRepository
import com.logicart.sakinah.core.packs.ui.triggerPackDownload
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.isArabicLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ChapterHadithsState(
    val title: String,
    val hadiths: List<RiyadHadith>,
    val packAvailable: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiyadChapterHadithsScreen(
    chapterId: Int,
    onBack: () -> Unit,
    onOpenHadith: (Int) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val isArabic = isArabicLocale()
    val accent = tokens.accentGold

    val coroutineScope = rememberCoroutineScope()
    val packManager = rememberPackManager()
    val settingsRepo = rememberSettingsRepository()
    val packStates = packManager?.states?.collectAsState()?.value ?: emptyMap()
    val packState = packStates[PackIds.HADITH_RIYAD] ?: PackState.NotInstalled
    val packTick = packManager?.packChangedTick?.collectAsState()?.value ?: 0L

    var state by remember { mutableStateOf<ChapterHadithsState?>(null) }

    LaunchedEffect(chapterId, isArabic, packTick, packState is PackState.Installed) {
        state = withContext(Dispatchers.IO) {
            val file = HadithLoader.loadRiyad(context)
            if (file == null) {
                ChapterHadithsState(title = "", hadiths = emptyList(), packAvailable = false)
            } else {
                ChapterHadithsState(
                    title = HadithLoader.riyadChapterTitle(context, chapterId, isArabic),
                    hadiths = HadithLoader.riyadHadithsByChapter(context, chapterId),
                    packAvailable = true
                )
            }
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state?.title?.ifBlank { stringResource(R.string.hadith_riyad_title) }
                            ?: stringResource(R.string.hadith_riyad_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("riyad_chapter_hadiths_back_button")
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
            val loaded = state
            if (loaded == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
            } else if (!loaded.packAvailable) {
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("riyad_chapter_hadiths_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(loaded.hadiths, key = { _, it -> it.number }) { _, hadith ->
                        SakinahCard(
                            accentBorderColor = accent.copy(alpha = if (tokens.isArtMode) 0.25f else 0.18f),
                            onClick = { onOpenHadith(hadith.number) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("riyad_hadith_card_${hadith.number}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = hadith.number.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.hadith_number_label, hadith.number),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = accent.copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (isArabic) {
                                        hadith.arabic.take(150)
                                    } else {
                                        hadith.translationEn.ifBlank { hadith.arabic }.take(150)
                                    },
                                    fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.hadith_tap_for_details),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
