package com.logicart.sakinah.feature.athkar

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AthkarCategoriesScreen(
    onCategoryClick: (AthkarCategory) -> Unit,
    viewModel: AthkarCategoriesViewModel = hiltViewModel()
) {
    val progressByCategory by viewModel.progressByCategory.collectAsStateWithLifecycle()
    val colors = SakinahThemeExt.colors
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
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.primary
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(viewModel.categories, key = { it.id }) { category ->
                    val progressPair = progressByCategory[category.id]
                    val title = if (isArabic) category.title_ar else category.title_en
                    val description = if (isArabic) category.description_ar else category.description_en

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 72.dp)
                            .clickable { onCategoryClick(category) }
                            .testTag("athkar_category_${category.id}"),
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = category.icon.toAthkarIcon(),
                                contentDescription = title,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                            }
                            if (progressPair != null) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%d/%d",
                                        progressPair.first,
                                        progressPair.second
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (progressPair.first >= progressPair.second && progressPair.second > 0) {
                                        colors.success
                                    } else {
                                        colors.muted
                                    },
                                    modifier = Modifier.testTag("athkar_category_progress_${category.id}")
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.muted,
                                modifier = Modifier.size(24.dp)
                            )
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
    else -> Icons.Outlined.Star
}
