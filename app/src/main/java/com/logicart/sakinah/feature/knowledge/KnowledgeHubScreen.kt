package com.logicart.sakinah.feature.knowledge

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.SelfImprovement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.TajawalFamily
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.knowledge.KnowledgeSearchItem
import com.logicart.sakinah.core.knowledge.SukunLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KnowledgeHubScreen(
    onBack: () -> Unit,
    onOpenTadabburList: () -> Unit,
    onOpenTadabburDetail: (String) -> Unit,
    onOpenTahqiqList: () -> Unit,
    onOpenTahqiqDetail: (String) -> Unit,
    onOpenJourneyList: () -> Unit,
    onOpenJourneyDetail: (String) -> Unit = {},
    onOpenSukunList: () -> Unit = {},
    onOpenSukunDetail: (String) -> Unit = {},
    onOpenWaqfa: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens

    val tadabburList = remember(context) { KnowledgeLoader.loadTadabburIndex(context) }
    val tahqiqList = remember(context) { KnowledgeLoader.loadTahqiqIndex(context) }
    val sukunList = remember(context) { SukunLoader.loadIndex(context) }
    val journeyList = remember(context) { KnowledgeLoader.loadJourneyIndex(context) }
    val waqfaList = remember(context) { KnowledgeLoader.loadWaqfaIndex(context) }

    var rawQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(rawQuery) {
        if (rawQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(275L)
            debouncedQuery = rawQuery
        }
    }

    val searchResults = remember(debouncedQuery, context) {
        if (debouncedQuery.isBlank()) emptyList()
        else KnowledgeLoader.searchAll(context, debouncedQuery)
    }

    val tadabburMatches = remember(searchResults) {
        searchResults.filterIsInstance<KnowledgeSearchItem.TadabburMatch>()
    }
    val tahqiqMatches = remember(searchResults) {
        searchResults.filterIsInstance<KnowledgeSearchItem.TahqiqMatch>()
    }
    val sukunMatches = remember(searchResults) {
        searchResults.filterIsInstance<KnowledgeSearchItem.SukunMatch>()
    }
    val journeyMatches = remember(searchResults) {
        searchResults.filterIsInstance<KnowledgeSearchItem.JourneyMatch>()
    }
    val waqfaMatches = remember(searchResults) {
        searchResults.filterIsInstance<KnowledgeSearchItem.WaqfaMatch>()
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_hub_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("knowledge_hub_back")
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
                        .testTag("knowledge_hub_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SakinahCard(
                            showPattern = true,
                            accentBorderColor = tokens.accentViolet.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.AutoAwesome,
                                    tint = tokens.accentGold,
                                    size = 48.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.knowledge_hub_intro_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.knowledge_hub_intro_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        KnowledgeSearchBar(
                            query = rawQuery,
                            onQueryChange = { rawQuery = it },
                            placeholder = stringResource(R.string.knowledge_search_hint),
                            tag = "knowledge_hub_search"
                        )
                    }

                    if (debouncedQuery.isNotBlank()) {
                        item {
                            Text(
                                text = stringResource(R.string.knowledge_search_results_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.accentPrimary
                            )
                        }
                        if (searchResults.isEmpty()) {
                            item {
                                KnowledgeMissingCard(
                                    message = stringResource(R.string.knowledge_empty_search)
                                )
                            }
                        } else {
                            if (tadabburMatches.isNotEmpty()) {
                                item {
                                    KnowledgeGroupHeader(
                                        title = stringResource(R.string.knowledge_group_tadabbur),
                                        accent = tokens.accentGold
                                    )
                                }
                                items(tadabburMatches, key = { "tb_${it.entry.id}" }) { match ->
                                    SakinahCard(
                                        onClick = { onOpenTadabburDetail(match.entry.id) }
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                SakinahIconBadge(
                                                    icon = Icons.Outlined.MenuBook,
                                                    tint = tokens.accentGold,
                                                    size = 40.dp
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = match.entry.title,
                                                        fontFamily = CairoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp,
                                                        color = tokens.textPrimary
                                                    )
                                                    if (match.entry.subtitle.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = match.entry.subtitle,
                                                            fontFamily = TajawalFamily,
                                                            fontSize = 13.sp,
                                                            color = tokens.textSecondary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (tahqiqMatches.isNotEmpty()) {
                                item {
                                    KnowledgeGroupHeader(
                                        title = stringResource(R.string.knowledge_group_tahqiq),
                                        accent = tokens.accentCyan
                                    )
                                }
                                items(tahqiqMatches, key = { "tq_${it.entry.id}" }) { match ->
                                    SakinahCard(
                                        onClick = { onOpenTahqiqDetail(match.entry.id) }
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                SakinahIconBadge(
                                                    icon = Icons.Outlined.FactCheck,
                                                    tint = tokens.accentCyan,
                                                    size = 40.dp
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = match.entry.title,
                                                        fontFamily = CairoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp,
                                                        color = tokens.textPrimary
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    VerdictBadge(verdict = match.entry.verdict, compact = true)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (sukunMatches.isNotEmpty()) {
                                item {
                                    KnowledgeGroupHeader(
                                        title = stringResource(R.string.knowledge_group_sukun),
                                        accent = tokens.accentLime
                                    )
                                }
                                items(sukunMatches, key = { "sk_${it.entry.id}" }) { match ->
                                    SakinahCard(
                                        onClick = { onOpenSukunDetail(match.entry.id) }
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
                                                    size = 40.dp
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = match.entry.titleAr,
                                                        fontFamily = CairoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp,
                                                        color = tokens.textPrimary
                                                    )
                                                    if (match.entry.excerptAr.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = match.entry.excerptAr,
                                                            fontFamily = TajawalFamily,
                                                            fontSize = 13.sp,
                                                            color = tokens.textSecondary,
                                                            maxLines = 2
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (journeyMatches.isNotEmpty()) {
                                item {
                                    KnowledgeGroupHeader(
                                        title = stringResource(R.string.knowledge_group_journey),
                                        accent = tokens.accentViolet
                                    )
                                }
                                items(journeyMatches, key = { "jr_${it.entry.id}" }) { match ->
                                    SakinahCard(
                                        onClick = { onOpenJourneyDetail(match.entry.id) }
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                SakinahIconBadge(
                                                    icon = Icons.Outlined.Explore,
                                                    tint = tokens.accentViolet,
                                                    size = 40.dp
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = match.entry.title,
                                                        fontFamily = CairoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp,
                                                        color = tokens.textPrimary
                                                    )
                                                    if (match.entry.subtitle.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = match.entry.subtitle,
                                                            fontFamily = TajawalFamily,
                                                            fontSize = 13.sp,
                                                            color = tokens.textSecondary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (waqfaMatches.isNotEmpty()) {
                                item {
                                    KnowledgeGroupHeader(
                                        title = stringResource(R.string.knowledge_group_waqfa),
                                        accent = tokens.accentMagenta
                                    )
                                }
                                items(waqfaMatches, key = { "wq_${it.entry.id}" }) { match ->
                                    SakinahCard(
                                        onClick = { onOpenWaqfa(match.entry.id) }
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                SakinahIconBadge(
                                                    icon = Icons.Outlined.PauseCircle,
                                                    tint = tokens.accentMagenta,
                                                    size = 40.dp
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = match.entry.shortTextAr,
                                                        fontFamily = CairoFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = tokens.textPrimary,
                                                        maxLines = 2
                                                    )
                                                    if (match.entry.refAr.isNotBlank()) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = match.entry.refAr,
                                                            fontFamily = TajawalFamily,
                                                            fontSize = 12.sp,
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
                    } else {
                        item {
                            KnowledgeCategoryCard(
                                icon = Icons.Outlined.MenuBook,
                                tint = tokens.accentGold,
                                title = stringResource(R.string.knowledge_tadabbur_title),
                                description = stringResource(R.string.knowledge_tadabbur_desc),
                                badgeText = stringResource(R.string.knowledge_count_items, tadabburList.size),
                                tag = "knowledge_card_tadabbur",
                                onClick = onOpenTadabburList
                            )
                        }
                        item {
                            KnowledgeCategoryCard(
                                icon = Icons.Outlined.FactCheck,
                                tint = tokens.accentCyan,
                                title = stringResource(R.string.knowledge_tahqiq_title),
                                description = stringResource(R.string.knowledge_tahqiq_desc),
                                badgeText = stringResource(R.string.knowledge_count_items, tahqiqList.size),
                                tag = "knowledge_card_tahqiq",
                                onClick = onOpenTahqiqList
                            )
                        }
                        item {
                            KnowledgeCategoryCard(
                                icon = Icons.Outlined.SelfImprovement,
                                tint = tokens.accentLime,
                                title = stringResource(R.string.knowledge_sukun_title),
                                description = stringResource(R.string.knowledge_sukun_desc),
                                badgeText = stringResource(R.string.knowledge_count_items, sukunList.size),
                                tag = "knowledge_card_sukun",
                                onClick = onOpenSukunList
                            )
                        }
                        item {
                            KnowledgeCategoryCard(
                                icon = Icons.Outlined.Explore,
                                tint = tokens.accentViolet,
                                title = stringResource(R.string.knowledge_journeys_title),
                                description = stringResource(R.string.knowledge_journeys_desc),
                                badgeText = stringResource(R.string.knowledge_count_items, journeyList.size),
                                tag = "knowledge_card_journeys",
                                onClick = onOpenJourneyList
                            )
                        }
                        item {
                            KnowledgeCategoryCard(
                                icon = Icons.Outlined.PauseCircle,
                                tint = tokens.accentMagenta,
                                title = stringResource(R.string.knowledge_waqfa_daily_title),
                                description = stringResource(R.string.knowledge_waqfa_daily_desc),
                                badgeText = stringResource(R.string.knowledge_count_items, waqfaList.size),
                                tag = "knowledge_card_waqfa",
                                onClick = {
                                    val randomWaqfa = waqfaList.randomOrNull()
                                    if (randomWaqfa != null) {
                                        onOpenWaqfa(randomWaqfa.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KnowledgeCategoryCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    description: String,
    badgeText: String,
    tag: String,
    onClick: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        accentBorderColor = tint.copy(alpha = 0.42f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SakinahIconBadge(
                icon = icon,
                tint = tint,
                size = 50.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tint.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = tokens.textSecondary
            )
        }
    }
}
