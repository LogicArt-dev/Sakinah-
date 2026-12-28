package com.logicart.sakinah.feature.duas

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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.design.SakinahColors
import com.logicart.sakinah.core.duas.Dua
import com.logicart.sakinah.core.duas.DuaCategory
import com.logicart.sakinah.core.duas.DuaLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import com.logicart.sakinah.core.ui.isArabicLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuasCategoriesScreen(
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenDua: (String, String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val isArabic = isArabicLocale()
    var query by remember { mutableStateOf("") }

    val categories by produceState<List<DuaCategory>>(
        initialValue = emptyList(),
        key1 = context
    ) {
        value = withContext(Dispatchers.IO) {
            DuaLoader.loadAll(context)
        }
    }

    val searchResults by produceState<List<Pair<DuaCategory, Dua>>>(
        initialValue = emptyList(),
        key1 = query,
        key2 = categories
    ) {
        value = if (query.isBlank()) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) {
                DuaLoader.searchAllWithCategory(context, query)
            }
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.duas_title),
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
                        modifier = Modifier.testTag("duas_back_button")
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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.duas_search_hint),
                            color = tokens.textSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = tokens.accentMagenta
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.testTag("duas_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.dialog_close),
                                    tint = tokens.textSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tokens.accentMagenta,
                        unfocusedBorderColor = tokens.cardBorder,
                        focusedContainerColor = tokens.surface,
                        unfocusedContainerColor = tokens.surface,
                        focusedTextColor = tokens.textPrimary,
                        unfocusedTextColor = tokens.textPrimary,
                        cursorColor = tokens.accentMagenta
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("duas_search_input")
                )

                if (query.isBlank()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("duas_categories_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "header") {
                            Column(modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)) {
                                Text(
                                    text = stringResource(R.string.duas_categories_header),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentMagenta
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                SakinahSectionDivider(color = tokens.accentMagenta, alpha = 0.5f)
                            }
                        }

                        itemsIndexed(categories, key = { _, cat -> cat.id }) { index, category ->
                            val accent = duaCategoryAccent(category.id, tokens)
                            val icon = duaCategoryIcon(category.id)
                            StaggeredFadeIn(index = index.coerceAtMost(8)) {
                                SakinahCard(
                                    showPattern = true,
                                    patternColor = accent,
                                    patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f,
                                    accentBorderColor = accent.copy(alpha = 0.45f),
                                    onClick = { onOpenCategory(category.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("duas_category_${category.id}")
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
                                                        R.string.duas_count_label,
                                                        category.duas.size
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
                } else {
                    if (searchResults.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.duas_no_results),
                                style = MaterialTheme.typography.bodyLarge,
                                color = tokens.textSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("duas_search_results_list"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(
                                searchResults,
                                key = { _, pair -> "${pair.first.id}_${pair.second.id}" }
                            ) { _, (category, dua) ->
                                val accent = duaCategoryAccent(category.id, tokens)
                                SakinahCard(
                                    showPattern = false,
                                    accentBorderColor = accent.copy(alpha = 0.4f),
                                    onClick = { onOpenDua(category.id, dua.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dua_search_result_${dua.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = accent.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = if (isArabic) category.titleAr else category.titleEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent,
                                                    modifier = Modifier.padding(
                                                        horizontal = 10.dp,
                                                        vertical = 3.dp
                                                    )
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        val duaTitle = if (isArabic) dua.titleAr else dua.titleEn
                                        if (duaTitle.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = duaTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.textPrimary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides LayoutDirection.Rtl
                                        ) {
                                            Text(
                                                text = dua.arabic,
                                                fontFamily = CairoFamily,
                                                fontSize = 16.sp,
                                                lineHeight = 28.sp,
                                                color = tokens.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "search_bottom_space") {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun duaCategoryAccent(categoryId: String, tokens: SakinahColors): Color =
    when (categoryId) {
        "quranic_duas" -> tokens.accentGold
        "quran_duas_by_juz" -> tokens.accentCyan
        "prophets_duas" -> tokens.accentGold
        "morning_evening" -> tokens.accentWarm
        "sleep_wakeup" -> tokens.accentViolet
        "istikhara" -> tokens.accentCyan
        "travel" -> tokens.accentLime
        "anxiety_grief" -> tokens.accentMagenta
        "healing_illness" -> tokens.accentSuccess
        "provision_blessing" -> tokens.accentGold
        "forgiveness_repentance" -> tokens.accentCyan
        "various_duas" -> tokens.accentMagenta
        "mosque_duas" -> tokens.accentCyan
        "food_drink_duas" -> tokens.accentWarm
        "gathering_protection_duas" -> tokens.accentViolet
        "prayer_duas" -> tokens.accentGold
        else -> tokens.accentPrimary
    }

internal fun duaCategoryIcon(categoryId: String): ImageVector =
    when (categoryId) {
        "quranic_duas" -> Icons.AutoMirrored.Outlined.MenuBook
        "quran_duas_by_juz" -> Icons.AutoMirrored.Outlined.MenuBook
        "prophets_duas" -> Icons.AutoMirrored.Outlined.MenuBook
        "morning_evening" -> Icons.Outlined.WbTwilight
        "sleep_wakeup" -> Icons.Outlined.Bedtime
        "istikhara" -> Icons.AutoMirrored.Outlined.HelpOutline
        "travel" -> Icons.Outlined.Flight
        "anxiety_grief" -> Icons.Outlined.Spa
        "healing_illness" -> Icons.Outlined.Healing
        "provision_blessing" -> Icons.Outlined.Savings
        "forgiveness_repentance" -> Icons.Outlined.AutoAwesome
        "various_duas" -> Icons.Outlined.FavoriteBorder
        "mosque_duas" -> Icons.Outlined.Mosque
        "food_drink_duas" -> Icons.Outlined.Restaurant
        "gathering_protection_duas" -> Icons.Outlined.Shield
        "prayer_duas" -> Icons.AutoMirrored.Outlined.MenuBook
        else -> Icons.Outlined.FavoriteBorder
    }
