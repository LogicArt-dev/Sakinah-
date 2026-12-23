package com.logicart.sakinah.feature.islamicinfo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import com.logicart.sakinah.core.islamicinfo.IslamicInfoArticle
import com.logicart.sakinah.core.islamicinfo.IslamicInfoCategory
import com.logicart.sakinah.core.islamicinfo.IslamicInfoLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.isArabicLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicInfoDetailScreen(
    categoryId: String,
    articleId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val isArabic = isArabicLocale()
    val accent = islamicInfoCategoryAccent(categoryId, tokens)
    var fontScale by remember { mutableFloatStateOf(1f) }

    val entry by produceState<Pair<IslamicInfoCategory, IslamicInfoArticle>?>(
        initialValue = null,
        key1 = categoryId,
        key2 = articleId
    ) {
        value = withContext(Dispatchers.IO) {
            IslamicInfoLoader.getArticle(context, categoryId, articleId)
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = entry?.second?.let { if (isArabic) it.titleAr else it.titleEn }
                            ?: stringResource(R.string.islamic_info_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("islamic_info_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { fontScale = (fontScale - 0.1f).coerceAtLeast(0.85f) },
                        modifier = Modifier.testTag("islamic_info_font_decrease")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TextDecrease,
                            contentDescription = stringResource(R.string.quran_font_size_decrease),
                            tint = tokens.textSecondary
                        )
                    }
                    IconButton(
                        onClick = { fontScale = (fontScale + 0.1f).coerceAtMost(1.45f) },
                        modifier = Modifier.testTag("islamic_info_font_increase")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TextIncrease,
                            contentDescription = stringResource(R.string.quran_font_size_increase),
                            tint = accent
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background
                )
            )
        }
    ) { padding ->
        val data = entry
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (data == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.islamic_info_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textSecondary
                    )
                }
            } else {
                val (category, article) = data
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("islamic_info_detail_content"),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Card
                    SakinahCard(
                        showPattern = true,
                        patternColor = accent,
                        patternAlpha = if (tokens.isArtMode) 0.11f else 0.05f,
                        accentBorderColor = accent.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = islamicInfoCategoryIcon(category.id),
                                    tint = accent,
                                    size = 44.dp,
                                    iconSize = 22.dp
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = accent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = if (isArabic) category.titleAr else category.titleEn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = article.titleAr,
                                fontFamily = CairoFamily,
                                fontSize = (22f * fontScale).sp,
                                lineHeight = (32f * fontScale).sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary
                            )
                            if (article.titleEn.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = article.titleEn,
                                    fontFamily = PlusJakartaSansFamily,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }

                    SakinahSectionDivider(color = accent, alpha = 0.45f)

                    // Arabic Article Body Card
                    SakinahCard(
                        showPattern = false,
                        accentBorderColor = tokens.cardBorder,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.hadith_arabic_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = article.bodyAr,
                                    fontFamily = CairoFamily,
                                    fontSize = (18f * fontScale).sp,
                                    lineHeight = (32f * fontScale).sp,
                                    fontWeight = FontWeight.Normal,
                                    color = tokens.textPrimary,
                                    textAlign = TextAlign.Justify,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // English Article Body Card
                    if (article.bodyEn.isNotBlank()) {
                        SakinahCard(
                            showPattern = false,
                            accentBorderColor = tokens.cardBorder,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.hadith_english_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = article.bodyEn,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = (16f * fontScale).sp,
                                        lineHeight = (26f * fontScale).sp,
                                        color = tokens.textPrimary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Reference Card
                    SakinahCard(
                        showPattern = false,
                        accentBorderColor = accent.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = stringResource(R.string.islamic_info_reference_label),
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.islamic_info_reference_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = article.referenceAr,
                                    fontFamily = CairoFamily,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    color = tokens.textSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}
