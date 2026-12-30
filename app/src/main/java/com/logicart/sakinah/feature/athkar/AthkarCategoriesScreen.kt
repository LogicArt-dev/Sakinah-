package com.logicart.sakinah.feature.athkar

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.athkar.AthkarCategory
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AthkarCategoriesScreen(
    onCategoryClick: (AthkarCategory) -> Unit,
    viewModel: AthkarCategoriesViewModel = hiltViewModel()
) {
    val progressByCategory by viewModel.progressByCategory.collectAsStateWithLifecycle()
    val tokens = SakinahThemeExt.tokens
    val athkarAccent = tokens.accentPrimary
    val currentLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val isArabic = currentLocale.language.startsWith("ar", ignoreCase = true)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.athkar_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = athkarAccent
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = athkarAccent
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
                    .testTag("athkar_categories_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "athkar_divider") {
                    SakinahSectionDivider(
                        color = athkarAccent,
                        height = 10.dp,
                        alpha = 0.45f,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                itemsIndexed(viewModel.categories, key = { _, it -> it.id }) { index, category ->
                    val progressPair = progressByCategory[category.id]
                    val title = if (isArabic) category.title_ar else category.title_en
                    val description = if (isArabic) category.description_ar else category.description_en

                    StaggeredFadeIn(index = index) {
                        SakinahCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 76.dp)
                                .testTag("athkar_category_${category.id}"),
                            showPattern = true,
                            accentBorderColor = tokens.cardBorder,
                            patternColor = athkarAccent,
                            patternAlpha = if (tokens.isArtMode) 0.06f else 0.03f,
                            onClick = { onCategoryClick(category) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = category.icon.toAthkarIcon(),
                                    tint = athkarAccent,
                                    containerColor = athkarAccent.copy(alpha = 0.12f),
                                    contentDescription = title,
                                    size = 50.dp,
                                    iconSize = 24.dp
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textTertiary
                                    )
                                }
                                if (progressPair != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = athkarAccent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%d/%d",
                                                progressPair.first,
                                                progressPair.second
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = athkarAccent,
                                            modifier = Modifier
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                .testTag("athkar_category_progress_${category.id}")
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = tokens.textTertiary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun String.toAthkarIcon(): ImageVector = when (this) {
    "wb_sunny" -> Icons.Outlined.WbSunny
    "nights_stay" -> Icons.Outlined.NightsStay
    "bedtime" -> Icons.Outlined.Bedtime
    "wb_twilight" -> Icons.Outlined.WbTwilight
    "mosque" -> Icons.Outlined.Mosque
    "flight" -> Icons.Outlined.Flight
    "healing" -> Icons.Outlined.Healing
    "auto_awesome" -> Icons.Outlined.AutoAwesome
    "favorite_border" -> Icons.Outlined.FavoriteBorder
    else -> Icons.Outlined.Star
}
