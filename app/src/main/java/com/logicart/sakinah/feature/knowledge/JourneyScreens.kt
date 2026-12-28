package com.logicart.sakinah.feature.knowledge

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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.SakinahLimeDark
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.SignalLime
import com.logicart.sakinah.core.design.TajawalFamily
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import com.logicart.sakinah.core.utils.ArabicNumerals

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyListScreen(
    onBack: () -> Unit,
    onOpenJourney: (String) -> Unit,
    viewModel: JourneyViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val journeys = remember(context) { KnowledgeLoader.loadJourneyIndex(context) }
    val allProgress by viewModel.allProgress.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_journeys_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("journey_list_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.knowledge_back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background,
                    titleContentColor = tokens.textPrimary
                )
            )
        }
    ) { innerPadding ->
        SakinahPatternBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("journey_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (journeys.isEmpty()) {
                        item { KnowledgeMissingCard() }
                    } else {
                        items(journeys, key = { it.id }) { entry ->
                            val completedCount = allProgress[entry.id]?.size ?: 0
                            val totalDays = entry.daysCount.coerceAtLeast(1)
                            val progress = (completedCount.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
                            val completeTint = if (tokens.isArtMode) SignalLime else SakinahLimeDark

                            SakinahCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("journey_item_${entry.id}"),
                                accentBorderColor = tokens.accentViolet.copy(alpha = 0.45f),
                                onClick = { onOpenJourney(entry.id) }
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            SakinahIconBadge(
                                                icon = Icons.Outlined.Explore,
                                                tint = tokens.accentViolet,
                                                size = 46.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.title,
                                                    fontFamily = CairoFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp,
                                                    color = tokens.textPrimary
                                                )
                                                if (entry.subtitle.isNotBlank()) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = entry.subtitle,
                                                        fontFamily = TajawalFamily,
                                                        fontSize = 13.sp,
                                                        color = tokens.textSecondary
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = tokens.textSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            color = if (completedCount >= totalDays) completeTint else tokens.accentViolet,
                                            trackColor = tokens.surfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.journey_progress_format,
                                                completedCount,
                                                totalDays
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyDetailScreen(
    id: String,
    onBack: () -> Unit,
    onOpenDay: (String, Int) -> Unit,
    viewModel: JourneyViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val journey = remember(id, context) { KnowledgeLoader.loadJourney(context, id) }
    val allProgress by viewModel.allProgress.collectAsStateWithLifecycle()
    val completedDays = allProgress[id].orEmpty()
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_journeys_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("journey_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.knowledge_back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                actions = {
                    if (journey != null && completedDays.isNotEmpty()) {
                        IconButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier.testTag("journey_reset_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = stringResource(R.string.journey_reset_progress),
                                tint = tokens.accentWarm
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background,
                    titleContentColor = tokens.textPrimary
                )
            )
        }
    ) { innerPadding ->
        SakinahPatternBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (journey == null) {
                KnowledgeMissingCard()
                return@SakinahPatternBackground
            }

            val totalDays = journey.daysCount.coerceAtLeast(journey.days.size).coerceAtLeast(1)
            val progress = (completedDays.size.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
            val completeTint = if (tokens.isArtMode) SignalLime else SakinahLimeDark

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("journey_detail_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            SakinahCard(
                                showPattern = true,
                                accentBorderColor = tokens.accentViolet.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        text = journey.title,
                                        fontFamily = CairoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = tokens.textPrimary
                                    )
                                    if (journey.subtitle.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = journey.subtitle,
                                            fontFamily = TajawalFamily,
                                            fontSize = 14.sp,
                                            lineHeight = 22.sp,
                                            color = tokens.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = if (completedDays.size >= totalDays) completeTint else tokens.accentViolet,
                                        trackColor = tokens.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(9.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.journey_progress_format,
                                                completedDays.size,
                                                totalDays
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = tokens.textPrimary
                                        )
                                        if (completedDays.isNotEmpty()) {
                                            TextButton(
                                                onClick = { showResetDialog = true },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("journey_reset_button")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.journey_reset_progress),
                                                    color = tokens.accentWarm
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(journey.days, key = { it.day }) { day ->
                        val isCompleted = day.day in completedDays
                        val cardTint = if (isCompleted) completeTint else tokens.accentViolet

                        SakinahCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journey_day_card_${day.day}"),
                            accentBorderColor = cardTint.copy(alpha = if (isCompleted) 0.6f else 0.35f),
                            onClick = { onOpenDay(journey.id, day.day) }
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = cardTint.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = ArabicNumerals.toArabicIndic(day.day),
                                            fontFamily = CairoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = cardTint,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.journey_day_short, day.day),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cardTint
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = day.title,
                                            fontFamily = CairoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = tokens.textPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (isCompleted) {
                                            Icons.Outlined.CheckCircle
                                        } else {
                                            Icons.Outlined.RadioButtonUnchecked
                                        },
                                        contentDescription = if (isCompleted) {
                                            stringResource(R.string.journey_day_completed)
                                        } else null,
                                        tint = if (isCompleted) completeTint else tokens.textSecondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(text = stringResource(R.string.journey_reset_dialog_title)) },
            text = { Text(text = stringResource(R.string.journey_reset_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetProgress(id)
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("journey_reset_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.journey_reset_confirm),
                        color = tokens.accentWarm
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(text = stringResource(R.string.journey_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyDayScreen(
    journeyId: String,
    dayNumber: Int,
    onBack: () -> Unit,
    onOpenNextDay: (String, Int) -> Unit,
    onOpenTadabbur: (String) -> Unit,
    viewModel: JourneyViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val journey = remember(journeyId, context) { KnowledgeLoader.loadJourney(context, journeyId) }
    val day = journey?.days?.firstOrNull { it.day == dayNumber }
    val totalDays = journey?.daysCount?.coerceAtLeast(journey.days.size) ?: 0
    val allProgress by viewModel.allProgress.collectAsStateWithLifecycle()
    val isCompleted = dayNumber in allProgress[journeyId].orEmpty()
    val completeTint = if (tokens.isArtMode) SignalLime else SakinahLimeDark

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (totalDays > 0) {
                            stringResource(R.string.journey_day_header, dayNumber, totalDays)
                        } else {
                            stringResource(R.string.journey_day_short, dayNumber)
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("journey_day_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.knowledge_back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background,
                    titleContentColor = tokens.textPrimary
                )
            )
        }
    ) { innerPadding ->
        SakinahPatternBackground(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (journey == null || day == null) {
                KnowledgeMissingCard()
                return@SakinahPatternBackground
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("journey_day_content"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            SakinahCard(
                                showPattern = true,
                                accentBorderColor = tokens.accentViolet.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        text = day.title,
                                        fontFamily = CairoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        lineHeight = 30.sp,
                                        color = tokens.textPrimary
                                    )
                                    if (day.content.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = day.content,
                                            fontFamily = TajawalFamily,
                                            fontSize = 16.sp,
                                            lineHeight = 28.sp,
                                            color = tokens.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(day.verses) { verse ->
                        KnowledgeVerseCard(
                            textAr = verse.textAr,
                            surahName = verse.surahName,
                            surahNumber = verse.surah,
                            ayahNumber = verse.ayah
                        )
                    }

                    if (day.reflectionQuestion.isNotBlank()) {
                        item {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                SakinahCard(
                                    accentBorderColor = tokens.accentMagenta.copy(alpha = 0.6f),
                                    containerColor = tokens.accentMagenta.copy(alpha = if (tokens.isArtMode) 0.12f else 0.08f)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.Psychology,
                                                contentDescription = null,
                                                tint = tokens.accentMagenta,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.journey_reflection_label),
                                                fontFamily = CairoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = tokens.accentMagenta
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = day.reflectionQuestion,
                                            fontFamily = TajawalFamily,
                                            fontSize = 15.sp,
                                            lineHeight = 25.sp,
                                            color = tokens.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (day.dua.isNotBlank()) {
                        item {
                            KnowledgeDuaCard(
                                title = stringResource(R.string.journey_dua_label),
                                duaText = day.dua
                            )
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.markDayComplete(journeyId, dayNumber)
                                    val nextDay = journey.days.firstOrNull { it.day > dayNumber }?.day
                                    if (nextDay != null) {
                                        onOpenNextDay(journeyId, nextDay)
                                    } else {
                                        onBack()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("journey_mark_complete_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCompleted) completeTint else tokens.accentPrimary,
                                    contentColor = tokens.onAccentPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isCompleted) {
                                        stringResource(R.string.journey_day_completed)
                                    } else {
                                        stringResource(R.string.journey_mark_complete)
                                    }
                                )
                            }

                            if (!day.tadabburId.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { onOpenTadabbur(day.tadabburId) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("journey_read_tadabbur_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = stringResource(R.string.journey_read_full_tadabbur))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
