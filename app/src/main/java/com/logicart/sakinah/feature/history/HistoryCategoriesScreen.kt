package com.logicart.sakinah.feature.history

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Castle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stars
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.design.SakinahColors
import com.logicart.sakinah.core.history.HistoryCategory
import com.logicart.sakinah.core.history.HistoryLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import com.logicart.sakinah.core.ui.isArabicLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryCategoriesScreen(
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val isArabic = isArabicLocale()

    val categories by produceState<List<HistoryCategory>>(
        initialValue = emptyList(),
        key1 = context
    ) {
        value = withContext(Dispatchers.IO) {
            HistoryLoader.loadAll(context)
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.history_title),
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
                        modifier = Modifier.testTag("history_back_button")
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .testTag("history_categories_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "intro_card") {
                    StaggeredFadeIn(index = 0) {
                        SakinahCard(
                            showPattern = true,
                            patternColor = tokens.accentMagenta,
                            patternAlpha = if (tokens.isArtMode) 0.1f else 0.05f,
                            accentBorderColor = tokens.accentMagenta.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.History,
                                    tint = tokens.accentMagenta,
                                    size = 54.dp,
                                    iconSize = 26.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.history_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.history_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "divider") {
                    SakinahSectionDivider(
                        color = tokens.accentGold,
                        alpha = 0.45f
                    )
                }

                itemsIndexed(categories, key = { _, cat -> cat.id }) { index, category ->
                    val accent = historyCategoryAccent(category.id, tokens)
                    val icon = historyCategoryIcon(category.icon)
                    StaggeredFadeIn(index = (index + 1).coerceAtMost(8)) {
                        SakinahCard(
                            showPattern = true,
                            patternColor = accent,
                            patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f,
                            accentBorderColor = accent.copy(alpha = 0.48f),
                            onClick = { onOpenCategory(category.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_category_${category.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = icon,
                                    tint = accent,
                                    size = 52.dp,
                                    iconSize = 24.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) category.titleAr else category.titleEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val desc = if (isArabic) category.descriptionAr else category.descriptionEn
                                    if (desc.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.history_articles_count,
                                                category.articles.size
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            modifier = Modifier.padding(
                                                horizontal = 10.dp,
                                                vertical = 3.dp
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = accent.copy(alpha = 0.85f),
                                    modifier = Modifier.size(22.dp)
                                )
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

internal fun historyCategoryAccent(categoryId: String, tokens: SakinahColors): Color =
    when (categoryId) {
        "rashidun" -> tokens.accentGold
        "conquests" -> tokens.accentWarm
        "umayyad_abbasid" -> tokens.accentViolet
        "defensive" -> tokens.accentMagenta
        "civilization" -> tokens.accentLime
        "national" -> tokens.accentCyan
        "heroes" -> tokens.accentGold
        "scholars" -> tokens.accentViolet
        else -> tokens.accentPrimary
    }

internal fun historyCategoryIcon(iconKey: String): ImageVector =
    when (iconKey) {
        "stars" -> Icons.Outlined.Stars
        "castle" -> Icons.Outlined.Castle
        "account_balance" -> Icons.Outlined.AccountBalance
        "shield" -> Icons.Outlined.Shield
        "biotech" -> Icons.Outlined.Biotech
        "science" -> Icons.Outlined.Science
        "flag" -> Icons.Outlined.Flag
        "military_tech" -> Icons.Outlined.MilitaryTech
        "public" -> Icons.Outlined.Public
        "school" -> Icons.Outlined.School
        else -> Icons.Outlined.History
    }
