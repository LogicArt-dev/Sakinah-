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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SukunListScreen(
    onBack: () -> Unit,
    onOpenSukun: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val allEntries = remember(context) { SukunLoader.loadIndex(context) }
    val categories = remember(allEntries) {
        allEntries.map { it.categoryAr }.filter { it.isNotBlank() }.distinct()
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val filtered = remember(searchQuery, selectedCategory, context, allEntries) {
        val base = if (searchQuery.isBlank()) allEntries else SukunLoader.search(context, searchQuery)
        if (selectedCategory == null) base else base.filter { it.categoryAr == selectedCategory }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_sukun_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("sukun_list_back")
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
                        .testTag("sukun_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        KnowledgeSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = stringResource(R.string.sukun_search_hint),
                            tag = "sukun_search_input"
                        )
                    }

                    if (categories.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text(text = stringResource(R.string.sukun_filter_all)) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                categories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = {
                                            selectedCategory = if (selectedCategory == cat) null else cat
                                        },
                                        label = { Text(text = cat) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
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
                            SakinahCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sukun_item_${entry.id}"),
                                accentBorderColor = tokens.accentLime.copy(alpha = 0.42f),
                                onClick = { onOpenSukun(entry.id) }
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        SakinahIconBadge(
                                            icon = Icons.Outlined.SelfImprovement,
                                            tint = tokens.accentLime,
                                            size = 46.dp
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.titleAr,
                                                fontFamily = CairoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = tokens.textPrimary
                                            )
                                            if (entry.excerptAr.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = entry.excerptAr,
                                                    fontFamily = TajawalFamily,
                                                    fontSize = 13.sp,
                                                    lineHeight = 20.sp,
                                                    color = tokens.textSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = tokens.accentLime.copy(alpha = 0.16f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Schedule,
                                                            contentDescription = null,
                                                            tint = tokens.accentLime,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = stringResource(
                                                                R.string.knowledge_reading_time_min,
                                                                entry.readingTimeMinutes
                                                            ),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = tokens.accentLime
                                                        )
                                                    }
                                                }
                                                if (entry.categoryAr.isNotBlank()) {
                                                    Text(
                                                        text = entry.categoryAr,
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
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SukunDetailScreen(
    id: String,
    onBack: () -> Unit,
    onShareCard: (String) -> Unit,
    onOpenRelated: (KnowledgeSearchItem) -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val entry = remember(id, context) { SukunLoader.loadEntry(context, id) }
    val related = remember(entry, context) {
        entry?.let { KnowledgeLoader.relatedForSukun(context, it) }.orEmpty()
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_sukun_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("sukun_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.knowledge_back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                actions = {
                    if (entry != null) {
                        IconButton(
                            onClick = { onShareCard(entry.id) },
                            modifier = Modifier.testTag("sukun_detail_share_icon")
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
            if (entry == null) {
                KnowledgeMissingCard()
                return@SakinahPatternBackground
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("sukun_detail_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            SakinahCard(
                                showPattern = true,
                                accentBorderColor = tokens.accentLime.copy(alpha = 0.55f)
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (entry.categoryAr.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = tokens.accentLime.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = entry.categoryAr,
                                                    fontFamily = CairoFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    color = tokens.accentLime,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = stringResource(
                                                R.string.knowledge_reading_time_min,
                                                entry.readingTimeMinutes
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = entry.titleAr,
                                        fontFamily = CairoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 21.sp,
                                        lineHeight = 32.sp,
                                        color = tokens.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (entry.introAr.isNotBlank()) {
                        item {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = entry.introAr,
                                    fontFamily = TajawalFamily,
                                    fontSize = 16.sp,
                                    lineHeight = 28.sp,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }

                    items(entry.blocks) { block ->
                        TadabburBlockRenderer(block = block)
                    }

                    if (entry.sourceListAr.isNotEmpty()) {
                        item {
                            KnowledgeSourcesCard(
                                sources = entry.sourceListAr,
                                labelRes = R.string.sukun_sources_label
                            )
                        }
                    }

                    if (related.isNotEmpty()) {
                        item {
                            RelatedKnowledgeSection(
                                items = related,
                                onOpenItem = onOpenRelated
                            )
                        }
                    }

                    item {
                        Button(
                            onClick = { onShareCard(entry.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("sukun_share_card_button"),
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

                    if (entry.hashtags.isNotEmpty()) {
                        item {
                            KnowledgeTagChips(tags = entry.hashtags)
                        }
                    }
                }
            }
        }
    }
}
