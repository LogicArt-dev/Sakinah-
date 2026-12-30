package com.logicart.sakinah.feature.hadith

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.design.PlusJakartaSansFamily
import com.logicart.sakinah.core.hadith.HadithLoader
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ui.PackDownloadCard
import com.logicart.sakinah.core.packs.ui.rememberPackManager
import com.logicart.sakinah.core.packs.ui.rememberSettingsRepository
import com.logicart.sakinah.core.packs.ui.triggerPackDownload
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.isArabicLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class HadithDetailData(
    val number: Int,
    val collection: String,
    val reference: String,
    val narrator: String = "",
    val chapterTitle: String = "",
    val arabicText: String,
    val englishText: String,
    val grade: String = "",
    val gradeSource: String = "",
    val isSunan: Boolean = false
)

private sealed interface HadithDetailUiState {
    data object Loading : HadithDetailUiState
    data class PackMissing(val packId: String) : HadithDetailUiState
    data object NotFound : HadithDetailUiState
    data class Loaded(val data: HadithDetailData) : HadithDetailUiState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithDetailScreen(
    source: String,
    hadithId: Int,
    onBack: () -> Unit,
    onShareAsImage: () -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val isArabic = isArabicLocale()
    var arabicFontSize by remember { mutableFloatStateOf(20f) }
    val coroutineScope = rememberCoroutineScope()
    val packManager = rememberPackManager()
    val settingsRepo = rememberSettingsRepository()
    val requiredPackId = HadithLoader.packIdForSource(source)
    val packStates = packManager?.states?.collectAsState()?.value ?: emptyMap()
    val requiredPackState = requiredPackId?.let { packStates[it] } ?: PackState.NotInstalled
    val packTick = packManager?.packChangedTick?.collectAsState()?.value ?: 0L

    var uiState by remember { mutableStateOf<HadithDetailUiState>(HadithDetailUiState.Loading) }

    LaunchedEffect(source, hadithId, isArabic, packTick, requiredPackState is PackState.Installed) {
        uiState = HadithDetailUiState.Loading
        uiState = withContext(Dispatchers.IO) {
            var missingPack = false
            val loaded = when (source) {
                "nawawi" -> HadithLoader.loadNawawi(context)
                    .firstOrNull { it.number == hadithId }
                    ?.let { h ->
                        HadithDetailData(
                            number = h.number,
                            collection = context.getString(R.string.hadith_source_nawawi),
                            reference = if (isArabic) {
                                h.referenceAr.ifBlank { "الأربعون النووية - الحديث رقم ${h.number}" }
                            } else {
                                "40 Nawawi - Hadith #${h.number}"
                            },
                            narrator = if (isArabic) h.narratorAr else h.narratorEn,
                            arabicText = h.arabic,
                            englishText = h.translationEn
                        )
                    }
                "qudsi" -> HadithLoader.loadQudsi(context)
                    .firstOrNull { it.number == hadithId }
                    ?.let { h ->
                        HadithDetailData(
                            number = h.number,
                            collection = context.getString(R.string.hadith_source_qudsi),
                            reference = if (isArabic) {
                                h.referenceAr.ifBlank { "الأربعون القدسية - الحديث رقم ${h.number}" }
                            } else {
                                "40 Qudsi - Hadith #${h.number}"
                            },
                            arabicText = h.arabic,
                            englishText = h.translationEn
                        )
                    }
                "riyad" -> {
                    val file = HadithLoader.loadRiyad(context)
                    if (file == null) {
                        missingPack = true
                        null
                    } else {
                        file.hadiths.firstOrNull { it.number == hadithId }?.let { h ->
                            val chapter = file.chapters.firstOrNull { it.id == h.chapterId }
                            val chTitle = chapter?.let {
                                if (isArabic) it.titleAr else it.titleEn.ifBlank { it.titleAr }
                            }.orEmpty()
                            HadithDetailData(
                                number = h.number,
                                collection = context.getString(R.string.hadith_source_riyad),
                                reference = if (isArabic) {
                                    h.referenceAr.ifBlank { "رياض الصالحين - حديث ${h.number}" }
                                } else {
                                    "Riyad as-Salihin - Hadith #${h.number}"
                                },
                                chapterTitle = chTitle,
                                arabicText = h.arabic,
                                englishText = h.translationEn
                            )
                        }
                    }
                }
                "bukhari" -> {
                    val file = HadithLoader.loadBukhari(context)
                    if (file == null) {
                        missingPack = true
                        null
                    } else {
                        val found = file.hadiths.firstOrNull { it.id == hadithId }
                            ?: file.hadiths.firstOrNull { it.number == hadithId }
                        found?.let { h ->
                            val chapter = file.chapters.firstOrNull { it.id == h.book }
                            HadithDetailData(
                                number = h.number,
                                collection = context.getString(R.string.hadith_source_bukhari),
                                reference = if (isArabic) {
                                    "صحيح البخاري - حديث ${h.number}"
                                } else {
                                    "Sahih al-Bukhari - Hadith #${h.number}"
                                },
                                chapterTitle = chapter?.titleEn.orEmpty(),
                                arabicText = h.arabic,
                                englishText = ""
                            )
                        }
                    }
                }
                "muslim" -> {
                    val file = HadithLoader.loadMuslim(context)
                    if (file == null) {
                        missingPack = true
                        null
                    } else {
                        val found = file.hadiths.firstOrNull { it.id == hadithId }
                            ?: file.hadiths.firstOrNull { it.number == hadithId }
                        found?.let { h ->
                            val chapter = file.chapters.firstOrNull { it.id == h.book }
                            HadithDetailData(
                                number = h.number,
                                collection = context.getString(R.string.hadith_source_muslim),
                                reference = if (isArabic) {
                                    "صحيح مسلم - حديث ${h.number}"
                                } else {
                                    "Sahih Muslim - Hadith #${h.number}"
                                },
                                chapterTitle = chapter?.titleEn.orEmpty(),
                                arabicText = h.arabic,
                                englishText = ""
                            )
                        }
                    }
                }
                "abudawud", "tirmidhi", "nasai", "ibnmajah" -> {
                    val file = when (source) {
                        "abudawud" -> HadithLoader.loadAbuDawud(context)
                        "tirmidhi" -> HadithLoader.loadTirmidhi(context)
                        "nasai" -> HadithLoader.loadNasai(context)
                        else -> HadithLoader.loadIbnMajah(context)
                    }
                    if (file == null) {
                        missingPack = true
                        null
                    } else {
                        val sourceStringRes = when (source) {
                            "abudawud" -> R.string.hadith_source_abudawud
                            "tirmidhi" -> R.string.hadith_source_tirmidhi
                            "nasai" -> R.string.hadith_source_nasai
                            else -> R.string.hadith_source_ibnmajah
                        }
                        val collectionLabel = context.getString(sourceStringRes)
                        val found = file.hadiths.firstOrNull { it.id == hadithId }
                            ?: file.hadiths.firstOrNull { it.number == hadithId }
                        found?.let { h ->
                            val chapter = file.chapters.firstOrNull { it.id == h.book }
                            HadithDetailData(
                                number = h.number,
                                collection = collectionLabel,
                                reference = if (isArabic) {
                                    "$collectionLabel - حديث ${h.number}"
                                } else {
                                    "$collectionLabel - Hadith #${h.number}"
                                },
                                chapterTitle = chapter?.titleEn.orEmpty(),
                                arabicText = h.arabic,
                                englishText = "",
                                grade = h.grade,
                                gradeSource = h.gradeSource,
                                isSunan = true
                            )
                        }
                    }
                }
                else -> null
            }
            when {
                loaded != null -> HadithDetailUiState.Loaded(loaded)
                missingPack && requiredPackId != null -> HadithDetailUiState.PackMissing(requiredPackId)
                else -> HadithDetailUiState.NotFound
            }
        }
    }

    val accent = when (source) {
        "nawawi" -> tokens.accentMagenta
        "qudsi" -> tokens.accentCyan
        "bukhari" -> tokens.accentLime
        "muslim" -> tokens.accentViolet
        else -> tokens.accentGold
    }

    val displayNumber = (uiState as? HadithDetailUiState.Loaded)?.data?.number ?: hadithId

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.hadith_number_label, displayNumber),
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
                        modifier = Modifier.testTag("hadith_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                actions = {
                    if (uiState is HadithDetailUiState.Loaded) {
                        IconButton(
                            onClick = onShareAsImage,
                            modifier = Modifier.testTag("hadith_share_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = stringResource(R.string.share_image_hadith_action),
                                tint = tokens.textPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = { arabicFontSize = (arabicFontSize - 2f).coerceAtLeast(16f) },
                        modifier = Modifier.testTag("hadith_font_decrease_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TextDecrease,
                            contentDescription = stringResource(R.string.quran_font_size_decrease),
                            tint = tokens.textPrimary
                        )
                    }
                    IconButton(
                        onClick = { arabicFontSize = (arabicFontSize + 2f).coerceAtMost(30f) },
                        modifier = Modifier.testTag("hadith_font_increase_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TextIncrease,
                            contentDescription = stringResource(R.string.quran_font_size_increase),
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
            when (val current = uiState) {
                HadithDetailUiState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
                is HadithDetailUiState.PackMissing -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PackDownloadCard(
                        packId = current.packId,
                        packState = requiredPackState,
                        packMeta = packManager?.resolveMeta(current.packId),
                        onDownload = {
                            coroutineScope.launch {
                                triggerPackDownload(packManager, settingsRepo, current.packId)
                            }
                        },
                        onCancel = { packManager?.cancelDownload(current.packId) },
                        onRetry = {
                            coroutineScope.launch {
                                triggerPackDownload(packManager, settingsRepo, current.packId)
                            }
                        }
                    )
                }
                HadithDetailUiState.NotFound -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.hadith_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textSecondary
                    )
                }
                is HadithDetailUiState.Loaded -> {
                    val detail = current.data
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .testTag("hadith_detail_column"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Header card
                        item(key = "header") {
                            SakinahCard(
                                showPattern = true,
                                patternColor = accent,
                                patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f,
                                accentBorderColor = accent.copy(alpha = 0.45f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = detail.collection,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = stringResource(R.string.hadith_reference, detail.reference),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textPrimary
                                    )
                                    if (detail.narrator.isNotBlank()) {
                                        Text(
                                            text = stringResource(R.string.hadith_narrator, detail.narrator),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    if (detail.chapterTitle.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = accent.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.hadith_chapter_label, detail.chapterTitle),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    if (detail.grade.isNotBlank()) {
                                        val gLow = detail.grade.lowercase()
                                        val gradeColor = when {
                                            "mawdu" in gLow || "fabricated" in gLow || "batil" in gLow ->
                                                MaterialTheme.colorScheme.error
                                            "daif" in gLow || "weak" in gLow ->
                                                tokens.accentWarm
                                            "sahih" in gLow || "hasan" in gLow ->
                                                tokens.accentSuccess
                                            else -> tokens.textSecondary
                                        }
                                        val gradeText = if (detail.gradeSource.isNotBlank()) {
                                            stringResource(
                                                R.string.hadith_grade_with_source,
                                                detail.grade,
                                                detail.gradeSource
                                            )
                                        } else {
                                            stringResource(R.string.hadith_grade_label, detail.grade)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = gradeColor.copy(alpha = 0.16f),
                                            modifier = Modifier.testTag("hadith_grade_chip")
                                        ) {
                                            Text(
                                                text = gradeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = gradeColor,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    } else if (detail.isSunan) {
                                        Text(
                                            text = stringResource(R.string.hadith_grade_unverified),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary,
                                            modifier = Modifier.testTag("hadith_grade_unverified_note")
                                        )
                                    }
                                }
                            }
                        }

                        // Arabic Text
                        item(key = "arabic_text") {
                            SakinahCard(
                                accentBorderColor = accent.copy(alpha = if (tokens.isArtMode) 0.25f else 0.18f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hadith_arabic_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = detail.arabicText,
                                            fontFamily = CairoFamily,
                                            fontSize = arabicFontSize.sp,
                                            lineHeight = (arabicFontSize * 1.75f).sp,
                                            color = tokens.textPrimary,
                                            textAlign = TextAlign.Justify,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        if (detail.englishText.isNotBlank()) {
                            item(key = "divider") {
                                SakinahSectionDivider(color = accent, alpha = 0.5f)
                            }
                            item(key = "english_text") {
                                SakinahCard(accentBorderColor = tokens.cardBorder) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.hadith_english_label),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.accentCyan
                                        )
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = detail.englishText,
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = (arabicFontSize - 4f).coerceAtLeast(14f).sp,
                                                lineHeight = ((arabicFontSize - 4f).coerceAtLeast(14f) * 1.65f).sp,
                                                color = tokens.textPrimary,
                                                textAlign = TextAlign.Start,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "bottom_space") {
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
            }
        }
    }
}
