package com.logicart.sakinah.feature.islamicinfo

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
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WaterDrop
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
import com.logicart.sakinah.core.islamicinfo.IslamicInfoCategory
import com.logicart.sakinah.core.islamicinfo.IslamicInfoLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import com.logicart.sakinah.core.ui.isArabicLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicInfoCategoriesScreen(
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenIllustratedLessons: () -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val isArabic = isArabicLocale()

    val categories by produceState<List<IslamicInfoCategory>>(
        initialValue = emptyList(),
        key1 = context
    ) {
        value = withContext(Dispatchers.IO) {
            IslamicInfoLoader.loadAll(context)
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.islamic_info_title),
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
                        modifier = Modifier.testTag("islamic_info_back_button")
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
                    .testTag("islamic_info_categories_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") {
                    Column(modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)) {
                        Text(
                            text = stringResource(R.string.islamic_info_categories_header),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentCyan
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SakinahSectionDivider(color = tokens.accentCyan, alpha = 0.5f)
                    }
                }

                item(key = "illustrated_guides_banner") {
                    SakinahCard(
                        showPattern = true,
                        patternColor = tokens.accentGold,
                        patternAlpha = if (tokens.isArtMode) 0.09f else 0.05f,
                        accentBorderColor = tokens.accentGold.copy(alpha = 0.5f),
                        onClick = onOpenIllustratedLessons,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("islamic_info_illustrated_lessons_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SakinahIconBadge(
                                icon = Icons.Outlined.PhotoLibrary,
                                tint = tokens.accentGold,
                                size = 50.dp,
                                iconSize = 24.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.illustrated_lessons_card_cta),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentGold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = stringResource(R.string.illustrated_lessons_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = tokens.accentGold.copy(alpha = 0.85f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                itemsIndexed(categories, key = { _, cat -> cat.id }) { index, category ->
                    val accent = islamicInfoCategoryAccent(category.id, tokens)
                    val icon = islamicInfoCategoryIcon(category.id, category.icon)
                    StaggeredFadeIn(index = index.coerceAtMost(8)) {
                        SakinahCard(
                            showPattern = true,
                            patternColor = accent,
                            patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f,
                            accentBorderColor = accent.copy(alpha = 0.45f),
                            onClick = { onOpenCategory(category.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("islamic_info_category_${category.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = icon,
                                    tint = accent,
                                    size = 50.dp,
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
                                                R.string.islamic_info_article_count,
                                                category.articles.size
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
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

internal fun islamicInfoCategoryAccent(categoryId: String, tokens: SakinahColors): Color =
    when (categoryId) {
        "pillars_islam" -> tokens.accentGold
        "pillars_faith" -> tokens.accentViolet
        "purification_wudu" -> tokens.accentCyan
        "prayer_info" -> tokens.accentLime
        "zakat_info" -> tokens.accentSuccess
        "fasting_info" -> tokens.accentMagenta
        "hajj_umrah" -> tokens.accentWarm
        "muslim_character" -> tokens.accentGold
        "quran_info" -> tokens.accentCyan
        "prophet_info" -> tokens.accentViolet
        "food_drink" -> tokens.accentWarm
        "family_marriage" -> tokens.accentMagenta
        "adhkar_info" -> tokens.accentCyan
        "tajweed_basics" -> tokens.accentGold
        else -> tokens.accentPrimary
    }

internal fun islamicInfoCategoryIcon(categoryId: String, iconName: String = ""): ImageVector =
    when (iconName.trim().lowercase()) {
        "restaurant" -> Icons.Outlined.Restaurant
        "family" -> Icons.Outlined.FamilyRestroom
        "auto_awesome" -> Icons.Outlined.AutoAwesome
        "mic" -> Icons.Outlined.Mic
        else -> when (categoryId) {
            "pillars_islam" -> Icons.Outlined.AccountBalance
            "pillars_faith" -> Icons.Outlined.AutoAwesome
            "purification_wudu" -> Icons.Outlined.WaterDrop
            "prayer_info" -> Icons.Outlined.Schedule
            "zakat_info" -> Icons.Outlined.VolunteerActivism
            "fasting_info" -> Icons.Outlined.NightsStay
            "hajj_umrah" -> Icons.Outlined.Public
            "muslim_character" -> Icons.Outlined.FavoriteBorder
            "quran_info" -> Icons.AutoMirrored.Outlined.MenuBook
            "prophet_info" -> Icons.Outlined.Verified
            "food_drink" -> Icons.Outlined.Restaurant
            "family_marriage" -> Icons.Outlined.FamilyRestroom
            "adhkar_info" -> Icons.Outlined.AutoAwesome
            "tajweed_basics" -> Icons.Outlined.Mic
            else -> Icons.Outlined.Info
        }
    }
