package com.logicart.sakinah.feature.knowledge

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.SakinahLimeDark
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.SignalLime
import com.logicart.sakinah.core.design.TajawalFamily
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.knowledge.KnowledgeSearchItem
import com.logicart.sakinah.core.knowledge.TahqiqVerdict
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import com.logicart.sakinah.core.utils.ArabicNumerals

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TahqiqListScreen(
    onBack: () -> Unit,
    onOpenTahqiq: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val allEntries = remember(context) { KnowledgeLoader.loadTahqiqIndex(context) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedVerdict by remember { mutableStateOf<TahqiqVerdict?>(null) }

    val filtered = remember(searchQuery, selectedVerdict, allEntries) {
        val needle = searchQuery.trim().lowercase()
        allEntries.filter { entry ->
            val matchesVerdict = selectedVerdict == null || entry.verdict == selectedVerdict
            val matchesQuery = needle.isBlank() ||
                entry.title.lowercase().contains(needle) ||
                entry.category.lowercase().contains(needle) ||
                entry.tags.any { it.lowercase().contains(needle) }
            matchesVerdict && matchesQuery
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_tahqiq_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tahqiq_list_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.knowledge_back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background,
                    titleContentColor = tokens.textPrimary
                )
            )
        }
    ) { innerPadding ->
        SakinahPatternBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("tahqiq_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        KnowledgeSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = stringResource(R.string.tahqiq_search_hint),
                            tag = "tahqiq_search_input"
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedVerdict == null,
                                onClick = { selectedVerdict = null },
                                label = { Text(text = stringResource(R.string.tahqiq_filter_all)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            TahqiqVerdict.entries.forEach { verdict ->
                                FilterChip(
                                    selected = selectedVerdict == verdict,
                                    onClick = {
                                        selectedVerdict = if (selectedVerdict == verdict) null else verdict
                                    },
                                    label = { Text(text = knowledgeVerdictLabel(verdict)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            KnowledgeMissingCard(
                                message = stringResource(R.string.knowledge_empty_search)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { entry ->
                            val verdictColor = knowledgeVerdictColor(entry.verdict)
                            SakinahCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tahqiq_item_${entry.id}"),
                                accentBorderColor = verdictColor.copy(alpha = 0.45f),
                                onClick = { onOpenTahqiq(entry.id) }
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        SakinahIconBadge(
                                            icon = Icons.Outlined.FactCheck,
                                            tint = verdictColor,
                                            size = 46.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.title,
                                                fontFamily = CairoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = tokens.textPrimary
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                VerdictBadge(verdict = entry.verdict, compact = true)
                                                if (entry.category.isNotBlank()) {
                                                    Text(
                                                        text = entry.category,
                                                        fontFamily = TajawalFamily,
                                                        fontSize = 12.sp,
                                                        color = tokens.textSecondary
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Schedule,
                                                    contentDescription = null,
                                                    tint = tokens.textSecondary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(
                                                        R.string.knowledge_reading_time_min,
                                                        entry.readingTimeMin
                                                    ),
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
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TahqiqDetailScreen(
    id: String,
    onBack: () -> Unit,
    onShareCard: (String) -> Unit,
    onOpenRelated: (KnowledgeSearchItem) -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val tahqiq = remember(id, context) { KnowledgeLoader.loadTahqiq(context, id) }
    val related = remember(tahqiq, context) {
        tahqiq?.let { KnowledgeLoader.relatedForTahqiq(context, it) }.orEmpty()
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_tahqiq_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tahqiq_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.knowledge_back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                actions = {
                    if (tahqiq != null) {
                        IconButton(
                            onClick = { onShareCard(tahqiq.id) },
                            modifier = Modifier.testTag("tahqiq_detail_share_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.knowledge_share_card),
                                tint = tokens.accentPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background,
                    titleContentColor = tokens.textPrimary
                )
            )
        }
    ) { innerPadding ->
        SakinahPatternBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (tahqiq == null) {
                KnowledgeMissingCard()
                return@SakinahPatternBackground
            }

            val mainVerdictColor = knowledgeVerdictColor(tahqiq.verdict)
            val keyPointColor = if (tokens.isArtMode) SignalLime else SakinahLimeDark

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("tahqiq_detail_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header + Claim + Verdict Badge
                    item {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            SakinahCard(
                                showPattern = true,
                                accentBorderColor = mainVerdictColor.copy(alpha = 0.55f)
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        VerdictBadge(verdict = tahqiq.verdict)
                                        Text(
                                            text = stringResource(
                                                R.string.knowledge_reading_time_min,
                                                tahqiq.readingTimeMin
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = tahqiq.title,
                                        fontFamily = CairoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        lineHeight = 30.sp,
                                        color = tokens.textPrimary
                                    )
                                    if (tahqiq.claim.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        SakinahCard(
                                            accentBorderColor = tokens.cardBorder,
                                            containerColor = tokens.surfaceVariant.copy(alpha = 0.7f)
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Text(
                                                    text = stringResource(R.string.tahqiq_claim_label),
                                                    fontFamily = CairoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = tokens.textSecondary
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = tahqiq.claim,
                                                    fontFamily = TajawalFamily,
                                                    fontSize = 15.sp,
                                                    lineHeight = 24.sp,
                                                    color = tokens.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Intro
                    if (tahqiq.intro.isNotBlank()) {
                        item {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = tahqiq.intro,
                                    fontFamily = TajawalFamily,
                                    fontSize = 16.sp,
                                    lineHeight = 27.sp,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }

                    // Sections with item cards
                    items(tahqiq.sections) { section ->
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = section.heading,
                                    fontFamily = CairoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = tokens.accentPrimary
                                )
                                section.items.forEach { item ->
                                    val itemVerdictColor = knowledgeVerdictColor(item.verdict)
                                    SakinahCard(
                                        accentBorderColor = itemVerdictColor.copy(alpha = 0.45f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.label,
                                                    fontFamily = CairoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp,
                                                    color = tokens.textPrimary,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                VerdictBadge(verdict = item.verdict, compact = true)
                                            }
                                            Text(
                                                text = item.value,
                                                fontFamily = CairoFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp,
                                                color = itemVerdictColor
                                            )
                                            if (item.note.isNotBlank()) {
                                                Text(
                                                    text = item.note,
                                                    fontFamily = TajawalFamily,
                                                    fontSize = 14.sp,
                                                    lineHeight = 23.sp,
                                                    color = tokens.textSecondary
                                                )
                                            }
                                            item.verse?.let { verse ->
                                                KnowledgeVerseCard(
                                                    textAr = verse.textAr,
                                                    surahName = verse.surahName,
                                                    surahNumber = verse.surah,
                                                    ayahNumber = verse.ayah
                                                )
                                            }
                                        }
                                    }
                                }
                                if (section.note.isNotBlank()) {
                                    Text(
                                        text = section.note,
                                        fontFamily = TajawalFamily,
                                        fontSize = 13.sp,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Key Points card (SignalLime accent)
                    if (tahqiq.keyPoints.isNotEmpty()) {
                        item {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                SakinahCard(
                                    accentBorderColor = keyPointColor.copy(alpha = 0.6f),
                                    containerColor = keyPointColor.copy(alpha = if (tokens.isArtMode) 0.10f else 0.08f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.tahqiq_key_points),
                                            fontFamily = CairoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = keyPointColor
                                        )
                                        tahqiq.keyPoints.forEach { point ->
                                            Row(verticalAlignment = Alignment.Top) {
                                                Text(
                                                    text = "✓",
                                                    fontFamily = CairoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = keyPointColor,
                                                    modifier = Modifier.padding(end = 8.dp, top = 2.dp)
                                                )
                                                Text(
                                                    text = point,
                                                    fontFamily = TajawalFamily,
                                                    fontSize = 15.sp,
                                                    lineHeight = 24.sp,
                                                    color = tokens.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Closing message
                    if (tahqiq.closing.isNotBlank()) {
                        item {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                SakinahCard(accentBorderColor = tokens.accentViolet.copy(alpha = 0.45f)) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = stringResource(R.string.tahqiq_closing_label),
                                            fontFamily = CairoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = tokens.accentViolet
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = tahqiq.closing,
                                            fontFamily = TajawalFamily,
                                            fontSize = 15.sp,
                                            lineHeight = 25.sp,
                                            color = tokens.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sources
                    val resolvedSources = tahqiq.resolvedSources()
                    if (resolvedSources.isNotEmpty()) {
                        item {
                            KnowledgeSourcesCard(
                                sources = resolvedSources,
                                labelRes = R.string.tahqiq_sources_label
                            )
                        }
                    }

                    // Related Content
                    if (related.isNotEmpty()) {
                        item {
                            RelatedKnowledgeSection(
                                items = related,
                                onOpenItem = onOpenRelated
                            )
                        }
                    }

                    // Share Card CTA
                    item {
                        Button(
                            onClick = { onShareCard(tahqiq.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("tahqiq_share_card_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentPrimary,
                                contentColor = tokens.onAccentPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.knowledge_share_card))
                        }
                    }

                    if (tahqiq.hashtags.isNotEmpty()) {
                        item {
                            KnowledgeTagChips(tags = tahqiq.hashtags)
                        }
                    }
                }
            }
        }
    }
}
