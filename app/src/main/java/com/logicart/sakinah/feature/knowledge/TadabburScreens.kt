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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.TajawalFamily
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.knowledge.KnowledgeSearchItem
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import com.logicart.sakinah.core.ui.SakinahSectionDivider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TadabburListScreen(
    onBack: () -> Unit,
    onOpenTadabbur: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val allEntries = remember(context) { KnowledgeLoader.loadTadabburIndex(context) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(searchQuery, allEntries) {
        val needle = searchQuery.trim().lowercase()
        if (needle.isBlank()) allEntries
        else allEntries.filter { entry ->
            entry.title.lowercase().contains(needle) ||
                entry.subtitle.lowercase().contains(needle) ||
                entry.category.lowercase().contains(needle) ||
                entry.tags.any { it.lowercase().contains(needle) }
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_tadabbur_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tadabbur_list_back")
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
                        .testTag("tadabbur_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        KnowledgeSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = stringResource(R.string.tadabbur_search_hint),
                            tag = "tadabbur_search_input"
                        )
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
                                    .testTag("tadabbur_item_${entry.id}"),
                                accentBorderColor = tokens.accentGold.copy(alpha = 0.4f),
                                onClick = { onOpenTadabbur(entry.id) }
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        SakinahIconBadge(
                                            icon = Icons.Outlined.MenuBook,
                                            tint = tokens.accentGold,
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
                                            if (entry.subtitle.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = entry.subtitle,
                                                    fontFamily = TajawalFamily,
                                                    fontSize = 13.sp,
                                                    lineHeight = 20.sp,
                                                    color = tokens.textSecondary
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = tokens.accentGold.copy(alpha = 0.16f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Schedule,
                                                            contentDescription = null,
                                                            tint = tokens.accentGold,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = stringResource(
                                                                R.string.knowledge_reading_time_min,
                                                                entry.readingTimeMin
                                                            ),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = tokens.accentGold
                                                        )
                                                    }
                                                }
                                                if (entry.category.isNotBlank()) {
                                                    Text(
                                                        text = entry.category,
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
fun TadabburDetailScreen(
    id: String,
    onBack: () -> Unit,
    onShareCard: (String) -> Unit,
    onReadInQuran: (Int) -> Unit,
    onOpenRelated: (KnowledgeSearchItem) -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val tadabbur = remember(id, context) { KnowledgeLoader.loadTadabbur(context, id) }
    val related = remember(tadabbur, context) {
        tadabbur?.let { KnowledgeLoader.relatedForTadabbur(context, it) }.orEmpty()
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_tadabbur_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tadabbur_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.knowledge_back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                actions = {
                    if (tadabbur != null) {
                        IconButton(
                            onClick = { onShareCard(tadabbur.id) },
                            modifier = Modifier.testTag("tadabbur_detail_share_icon")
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
            if (tadabbur == null) {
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
                        .testTag("tadabbur_detail_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Card
                    item {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            SakinahCard(
                                showPattern = true,
                                accentBorderColor = tokens.accentGold.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (tadabbur.category.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = tokens.accentGold.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = tadabbur.category,
                                                    fontFamily = CairoFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    color = tokens.accentGold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = stringResource(
                                                R.string.knowledge_reading_time_min,
                                                tadabbur.readingTimeMin
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = tadabbur.title,
                                        fontFamily = CairoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 21.sp,
                                        lineHeight = 32.sp,
                                        color = tokens.textPrimary
                                    )
                                    if (tadabbur.subtitle.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = tadabbur.subtitle,
                                            fontFamily = TajawalFamily,
                                            fontSize = 15.sp,
                                            lineHeight = 24.sp,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sections
                    items(tadabbur.sections) { section ->
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (section.title.isNotBlank()) {
                                    Text(
                                        text = section.title,
                                        fontFamily = CairoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = if (section.type == "hook") tokens.accentMagenta else tokens.accentPrimary
                                    )
                                }
                                section.blocks.forEach { block ->
                                    TadabburBlockRenderer(block = block)
                                }
                                SakinahSectionDivider(
                                    color = tokens.accentGold,
                                    alpha = 0.35f
                                )
                            }
                        }
                    }

                    // Closing Dua
                    if (tadabbur.closingDua.isNotBlank()) {
                        item {
                            KnowledgeDuaCard(
                                title = stringResource(R.string.tadabbur_closing_dua),
                                duaText = tadabbur.closingDua
                            )
                        }
                    }

                    // Sources
                    if (tadabbur.sourceListAr.isNotEmpty()) {
                        item {
                            KnowledgeSourcesCard(sources = tadabbur.sourceListAr)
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

                    // Actions Row: Share Card + Read Surah in Quran
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onShareCard(tadabbur.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("tadabbur_share_card_button"),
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

                            if (tadabbur.surahRefs.size == 1) {
                                val surahNum = tadabbur.surahRefs.first()
                                OutlinedButton(
                                    onClick = { onReadInQuran(surahNum) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("tadabbur_read_surah_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoStories,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = stringResource(R.string.tadabbur_read_in_quran))
                                }
                            }
                        }
                    }

                    // Hashtags
                    if (tadabbur.hashtags.isNotEmpty()) {
                        item {
                            KnowledgeTagChips(tags = tadabbur.hashtags)
                        }
                    }
                }
            }
        }
    }
}
