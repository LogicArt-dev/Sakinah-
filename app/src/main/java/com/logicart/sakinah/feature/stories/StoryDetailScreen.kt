package com.logicart.sakinah.feature.stories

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.design.PlusJakartaSansFamily
import com.logicart.sakinah.core.stories.StoryLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.isArabicLocale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryDetailScreen(
    storyId: String,
    onBack: () -> Unit,
    onReadInQuran: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val isArabic = isArabicLocale()
    val allStories = remember(context) { StoryLoader.loadAll(context) }
    val storyIndex = remember(allStories, storyId) {
        allStories.indexOfFirst { it.id == storyId }.coerceAtLeast(0)
    }
    val story = remember(allStories, storyId) {
        allStories.firstOrNull { it.id == storyId }
    }
    val accent = storyAccent(storyIndex, tokens)
    var bodyFontSize by remember { mutableFloatStateOf(if (isArabic) 18f else 16f) }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = story?.let { if (isArabic) it.titleAr else it.titleEn }
                            ?: stringResource(R.string.stories_title),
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
                        modifier = Modifier.testTag("story_detail_back_button")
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
                        onClick = { bodyFontSize = (bodyFontSize - 2f).coerceAtLeast(14f) },
                        modifier = Modifier.testTag("story_font_decrease_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TextDecrease,
                            contentDescription = stringResource(R.string.quran_font_size_decrease),
                            tint = tokens.textPrimary
                        )
                    }
                    IconButton(
                        onClick = { bodyFontSize = (bodyFontSize + 2f).coerceAtMost(26f) },
                        modifier = Modifier.testTag("story_font_increase_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TextIncrease,
                            contentDescription = stringResource(R.string.quran_font_size_increase),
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
            if (story == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.story_not_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.textSecondary
                    )
                }
            } else {
                val title = if (isArabic) story.titleAr else story.titleEn
                val subtitle = if (isArabic) story.subtitleAr else story.subtitleEn
                val source = if (isArabic) story.sourceAr else story.sourceEn
                val body = if (isArabic) story.bodyAr else story.bodyEn.ifBlank { story.bodyAr }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("story_detail_column"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Card
                    item(key = "header") {
                        SakinahCard(
                            showPattern = true,
                            patternColor = accent,
                            patternAlpha = if (tokens.isArtMode) 0.085f else 0.045f,
                            accentBorderColor = accent.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    SakinahIconBadge(
                                        icon = storyIcon(story.id),
                                        tint = accent,
                                        size = 54.dp,
                                        iconSize = 26.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.textPrimary
                                        )
                                        if (subtitle.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = accent
                                            )
                                        }
                                    }
                                }
                                if (source.isNotBlank()) {
                                    SakinahSectionDivider(color = accent, alpha = 0.35f)
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                            contentDescription = stringResource(R.string.story_source_label),
                                            tint = accent,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(16.dp)
                                        )
                                        Text(
                                            text = "${stringResource(R.string.story_source_label)}: $source",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Divider
                    item(key = "divider_top") {
                        SakinahSectionDivider(color = accent, alpha = 0.5f)
                    }

                    // Story Body Text
                    item(key = "body") {
                        SakinahCard(
                            accentBorderColor = accent.copy(alpha = if (tokens.isArtMode) 0.22f else 0.16f)
                        ) {
                            Text(
                                text = body,
                                fontFamily = if (isArabic) CairoFamily else PlusJakartaSansFamily,
                                fontSize = bodyFontSize.sp,
                                lineHeight = (bodyFontSize * if (isArabic) 1.78f else 1.65f).sp,
                                color = tokens.textPrimary,
                                textAlign = if (isArabic) TextAlign.Justify else TextAlign.Start,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            )
                        }
                    }

                    // Source Footer + Read in Quran CTA
                    item(key = "footer") {
                        SakinahCard(
                            showPattern = true,
                            patternColor = accent,
                            patternAlpha = if (tokens.isArtMode) 0.055f else 0.03f,
                            accentBorderColor = accent.copy(alpha = 0.32f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (source.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(16.dp)
                                        )
                                        Text(
                                            text = source,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                                Button(
                                    onClick = onReadInQuran,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = tokens.background
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("story_read_in_quran_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.story_read_in_quran),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item(key = "bottom_space") {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}
