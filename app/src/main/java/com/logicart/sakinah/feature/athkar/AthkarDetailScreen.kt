package com.logicart.sakinah.feature.athkar

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.athkar.AthkarItem
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AthkarDetailScreen(
    onBack: () -> Unit,
    viewModel: AthkarDetailViewModel = hiltViewModel()
) {
    val progressMap by viewModel.progress.collectAsStateWithLifecycle()
    val tokens = SakinahThemeExt.tokens
    val currentLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val isArabic = currentLocale.language.startsWith("ar", ignoreCase = true)

    val categoryTitle = viewModel.category?.let {
        if (isArabic) it.title_ar else it.title_en
    } ?: stringResource(R.string.athkar_title)
    val categoryAccent = tokens.accentPrimary

    val totalItems = viewModel.items.size
    val completedItems = viewModel.items.count { progressMap[it.id]?.completed == true }
    val progressFraction = if (totalItems > 0) completedItems.toFloat() / totalItems.toFloat() else 0f

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = categoryTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = categoryAccent
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("athkar_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background,
                    titleContentColor = categoryAccent
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .testTag("athkar_detail_progress_bar"),
                color = if (progressFraction >= 1f && totalItems > 0) tokens.accentSuccess else categoryAccent,
                trackColor = tokens.surfaceVariant
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .weight(1f)
                    .testTag("athkar_detail_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(viewModel.items, key = { _, it -> it.id }) { index, item ->
                    val entity = progressMap[item.id]
                    val currentCount = entity?.currentCount ?: 0
                    val isCompleted = entity?.completed == true

                    StaggeredFadeIn(index = index.coerceAtMost(6)) {
                        AthkarItemCard(
                            item = item,
                            categoryAccent = categoryAccent,
                            currentCount = currentCount,
                            isCompleted = isCompleted,
                            showEnglishTranslation = !isArabic,
                            onIncrement = { viewModel.incrementItem(item) },
                            onReset = { viewModel.resetItem(item) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AthkarItemCard(
    item: AthkarItem,
    categoryAccent: Color,
    currentCount: Int,
    isCompleted: Boolean,
    showEnglishTranslation: Boolean,
    onIncrement: () -> Unit,
    onReset: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val buttonScale = remember { Animatable(1f) }
    val checkmarkScale = remember { Animatable(if (isCompleted) 1f else 0.7f) }

    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            checkmarkScale.snapTo(0.75f)
            checkmarkScale.animateTo(1.22f, animationSpec = tween(140, easing = FastOutSlowInEasing))
            checkmarkScale.animateTo(1f, animationSpec = tween(140, easing = FastOutSlowInEasing))
        }
    }

    val borderAccent = if (isCompleted) {
        tokens.accentSuccess.copy(alpha = 0.55f)
    } else {
        categoryAccent.copy(alpha = if (tokens.isArtMode) 0.35f else 0.25f)
    }

    SakinahCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("athkar_item_card_${item.id}"),
        showPattern = isCompleted || tokens.isArtMode,
        accentBorderColor = borderAccent,
        patternColor = if (isCompleted) tokens.accentSuccess else categoryAccent,
        patternAlpha = if (isCompleted) 0.06f else 0.04f,
        containerColor = if (isCompleted && !tokens.isArtMode) {
            tokens.accentSuccess.copy(alpha = 0.08f)
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Arabic dhikr text (always RTL)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = item.arabic,
                    fontSize = 21.sp,
                    lineHeight = 34.sp,
                    textAlign = TextAlign.Right,
                    color = tokens.textPrimary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (item.transliteration.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = item.transliteration,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = tokens.textSecondary
                )
            }

            if (showEnglishTranslation && item.translation_en.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.translation_en,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                    contentDescription = null,
                    tint = categoryAccent.copy(alpha = 0.8f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = item.reference,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            SakinahSectionDivider(
                color = if (isCompleted) tokens.accentSuccess else categoryAccent,
                height = 10.dp,
                alpha = 0.35f
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (!isCompleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(
                                R.string.athkar_counter_format,
                                currentCount,
                                item.count
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = categoryAccent,
                            modifier = Modifier.testTag("athkar_counter_${item.id}")
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // 80dp circular tap-to-count button with 150ms scale pulse & CLOCK_TICK haptic
                    val buttonBgModifier = if (tokens.isArtMode) {
                        Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(categoryAccent, tokens.accentPrimary)
                            )
                        )
                    } else {
                        Modifier.background(categoryAccent)
                    }
                    val shadowModifier = if (tokens.isArtMode) {
                        Modifier.shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = categoryAccent.copy(alpha = 0.35f),
                            spotColor = categoryAccent.copy(alpha = 0.45f)
                        )
                    } else {
                        Modifier
                    }

                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = buttonScale.value
                                scaleY = buttonScale.value
                            }
                            .then(shadowModifier)
                            .size(80.dp)
                            .clip(CircleShape)
                            .then(buttonBgModifier)
                            .combinedClickable(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    scope.launch {
                                        buttonScale.snapTo(1f)
                                        buttonScale.animateTo(
                                            targetValue = 1.15f,
                                            animationSpec = tween(75, easing = FastOutSlowInEasing)
                                        )
                                        buttonScale.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(75, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    onIncrement()
                                },
                                onLongClick = { onReset() }
                            )
                            .testTag("athkar_increment_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+1",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onAccentPrimary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = stringResource(R.string.athkar_completed_indicator),
                        tint = tokens.accentSuccess,
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer {
                                scaleX = checkmarkScale.value
                                scaleY = checkmarkScale.value
                            }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.athkar_done),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentSuccess,
                        modifier = Modifier.testTag("athkar_done_${item.id}")
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    TextButton(
                        onClick = onReset,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("athkar_reset_${item.id}")
                    ) {
                        Text(
                            text = stringResource(R.string.athkar_reset),
                            color = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}
