package com.logicart.sakinah.feature.athkar

import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AthkarDetailScreen(
    onBack: () -> Unit,
    viewModel: AthkarDetailViewModel = hiltViewModel()
) {
    val progressMap by viewModel.progress.collectAsStateWithLifecycle()
    val colors = SakinahThemeExt.colors
    val currentLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val isArabic = currentLocale.language.startsWith("ar", ignoreCase = true)

    val categoryTitle = viewModel.category?.let {
        if (isArabic) it.title_ar else it.title_en
    } ?: stringResource(R.string.athkar_title)

    val totalItems = viewModel.items.size
    val completedItems = viewModel.items.count { progressMap[it.id]?.completed == true }
    val progressFraction = if (totalItems > 0) completedItems.toFloat() / totalItems.toFloat() else 0f

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = categoryTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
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
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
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
                    .height(2.dp)
                    .testTag("athkar_detail_progress_bar"),
                color = MaterialTheme.colorScheme.primary,
                trackColor = colors.surfaceVariant
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .weight(1f)
                    .testTag("athkar_detail_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(viewModel.items, key = { it.id }) { item ->
                    val entity = progressMap[item.id]
                    val currentCount = entity?.currentCount ?: 0
                    val isCompleted = entity?.completed == true

                    AthkarItemCard(
                        item = item,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AthkarItemCard(
    item: AthkarItem,
    currentCount: Int,
    isCompleted: Boolean,
    showEnglishTranslation: Boolean,
    onIncrement: () -> Unit,
    onReset: () -> Unit
) {
    val colors = SakinahThemeExt.colors
    val view = LocalView.current
    val cardContainer = if (isCompleted) {
        colors.success.copy(alpha = 0.10f)
    } else {
        colors.surfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("athkar_item_card_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = cardContainer),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Arabic dhikr text (always RTL)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = item.arabic,
                    fontSize = 20.sp,
                    lineHeight = 32.sp,
                    textAlign = TextAlign.Right,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (item.transliteration.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.transliteration,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = colors.muted
                )
            }

            if (showEnglishTranslation && item.translation_en.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.translation_en,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "— ${item.reference}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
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
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("athkar_counter_${item.id}")
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // 64dp circular tap-to-count button with CLOCK_TICK haptic & long-press reset
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .combinedClickable(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onIncrement()
                                },
                                onLongClick = { onReset() }
                            )
                            .testTag("athkar_increment_${item.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+1",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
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
                        tint = colors.success,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.athkar_done),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.success,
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
                            color = colors.muted
                        )
                    }
                }
            }
        }
    }
}
