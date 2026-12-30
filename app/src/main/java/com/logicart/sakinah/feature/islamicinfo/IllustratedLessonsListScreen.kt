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
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Public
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
import com.logicart.sakinah.core.design.SakinahColors
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.islamicinfo.IllustratedLesson
import com.logicart.sakinah.core.islamicinfo.IllustratedLessonsLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import com.logicart.sakinah.core.ui.isArabicLocale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IllustratedLessonsListScreen(
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val isArabic = isArabicLocale()

    val lessons by produceState<List<IllustratedLesson>>(
        initialValue = emptyList(),
        key1 = context
    ) {
        value = withContext(Dispatchers.IO) {
            IllustratedLessonsLoader.loadAll(context)
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.illustrated_lessons_title),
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
                        modifier = Modifier.testTag("illustrated_lessons_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = tokens.background)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "subtitle") {
                    Column(modifier = Modifier.padding(bottom = 4.dp)) {
                        Text(
                            text = stringResource(R.string.illustrated_lessons_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SakinahSectionDivider(color = tokens.accentGold, alpha = 0.5f)
                    }
                }

                itemsIndexed(lessons, key = { _, l -> l.id }) { index, lesson ->
                    val accent = lessonAccent(lesson.id, tokens)
                    val icon = lessonIcon(lesson.icon)
                    StaggeredFadeIn(index = index) {
                        SakinahCard(
                            showPattern = true,
                            patternColor = accent,
                            patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f,
                            accentBorderColor = accent.copy(alpha = 0.45f),
                            onClick = { onOpenLesson(lesson.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("illustrated_lesson_card_${lesson.id}")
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
                                        text = if (isArabic) lesson.titleAr else lesson.titleEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.textPrimary
                                    )
                                    val sub = if (isArabic) lesson.subtitleAr else lesson.subtitleEn
                                    if (sub.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = accent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.illustrated_lesson_step_format,
                                                1,
                                                lesson.steps.size.coerceAtLeast(1)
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
            }
        }
    }
}

internal fun lessonAccent(lessonId: String, tokens: SakinahColors): Color = when (lessonId) {
    "wudu" -> tokens.accentCyan
    "prayer" -> tokens.accentGold
    "umrah" -> tokens.accentWarm
    else -> tokens.accentPrimary
}

private fun lessonIcon(iconName: String): ImageVector = when (iconName.lowercase()) {
    "water_drop" -> Icons.Outlined.WaterDrop
    "mosque" -> Icons.Outlined.Mosque
    "public" -> Icons.Outlined.Public
    else -> Icons.AutoMirrored.Outlined.MenuBook
}
