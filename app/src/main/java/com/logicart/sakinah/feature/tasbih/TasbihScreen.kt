package com.logicart.sakinah.feature.tasbih

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.core.utils.ArabicNumerals
import kotlinx.coroutines.launch

private val TASBIH_TARGETS = listOf(33, 100, 1000)

private val PRESET_ADHKAR = listOf(
    "سبحان الله",
    "الحمد لله",
    "الله أكبر",
    "لا إله إلا الله",
    "أستغفر الله",
    "سبحان الله وبحمده، سبحان الله العظيم",
    "لا حول ولا قوة إلا بالله",
    "حسبي الله لا إله إلا هو عليه توكلت وهو رب العرش العظيم"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihScreen(
    onBack: () -> Unit,
    viewModel: TasbihViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tokens = SakinahThemeExt.tokens
    val isArabic = isArabicLocale()
    var showDhikrPicker by remember { mutableStateOf(false) }

    val lifetimeText = if (isArabic) {
        ArabicNumerals.toArabicIndic(state.totalLifetime.toString())
    } else {
        state.totalLifetime.toString()
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.tasbih_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("tasbih_back_button")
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
                    .testTag("tasbih_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Lifetime Summary Strip
                item(key = "lifetime_summary") {
                    SakinahCard(
                        showPattern = false,
                        accentBorderColor = tokens.accentGold.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tasbih_lifetime_total")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.AutoAwesome,
                                    tint = tokens.accentGold,
                                    size = 36.dp,
                                    iconSize = 18.dp
                                )
                                Text(
                                    text = stringResource(R.string.tasbih_lifetime_total, lifetimeText),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.textPrimary
                                )
                            }
                        }
                    }
                }

                // Counter Button 1: Main Tasbih (User-selectable dhikr)
                item(key = "main_counter") {
                    TasbihCounterCard(
                        title = stringResource(R.string.tasbih_label_main),
                        dhikrText = state.textMain,
                        count = state.countMain,
                        target = state.targetMain,
                        accent = tokens.accentPrimary,
                        icon = Icons.Outlined.BrightnessLow,
                        isArabic = isArabic,
                        editableDhikr = true,
                        cardTestTag = "tasbih_main_card",
                        resetTestTag = "tasbih_main_reset",
                        selectorTestTag = "tasbih_dhikr_selector",
                        onTap = { viewModel.incrementMain() },
                        onReset = { viewModel.resetMain() },
                        onSelectTarget = { viewModel.setMainTarget(it) },
                        onEditDhikr = { showDhikrPicker = true }
                    )
                }

                // Counter Button 2: Salawat on the Prophet (fixed text)
                item(key = "salawat_counter") {
                    TasbihCounterCard(
                        title = stringResource(R.string.tasbih_label_salawat),
                        dhikrText = stringResource(R.string.tasbih_salawat_text),
                        count = state.countSalawat,
                        target = state.targetSalawat,
                        accent = tokens.accentGold,
                        icon = Icons.Outlined.FavoriteBorder,
                        isArabic = isArabic,
                        editableDhikr = false,
                        cardTestTag = "tasbih_salawat_card",
                        resetTestTag = "tasbih_salawat_reset",
                        selectorTestTag = null,
                        onTap = { viewModel.incrementSalawat() },
                        onReset = { viewModel.resetSalawat() },
                        onSelectTarget = { viewModel.setSalawatTarget(it) },
                        onEditDhikr = null
                    )
                }
            }
        }
    }

    if (showDhikrPicker) {
        DhikrPickerBottomSheet(
            currentDhikr = state.textMain,
            onSelect = { selected ->
                viewModel.setMainText(selected)
                showDhikrPicker = false
            },
            onDismiss = { showDhikrPicker = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TasbihCounterCard(
    title: String,
    dhikrText: String,
    count: Int,
    target: Int,
    accent: Color,
    icon: ImageVector,
    isArabic: Boolean,
    editableDhikr: Boolean,
    cardTestTag: String,
    resetTestTag: String,
    selectorTestTag: String?,
    onTap: () -> Unit,
    onReset: () -> Unit,
    onSelectTarget: (Int) -> Unit,
    onEditDhikr: (() -> Unit)?
) {
    val tokens = SakinahThemeExt.tokens
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val pulseScale = remember { Animatable(1f) }
    val isCompleted = count >= target
    val displayAccent = if (isCompleted) tokens.accentSuccess else accent
    val progress = (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    val countDisplay = if (isArabic) ArabicNumerals.toArabicIndic(count) else count.toString()
    val targetDisplay = if (isArabic) ArabicNumerals.toArabicIndic(target) else target.toString()

    SakinahCard(
        showPattern = true,
        patternColor = displayAccent,
        patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f,
        accentBorderColor = displayAccent.copy(alpha = if (isCompleted) 0.7f else 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SakinahIconBadge(
                        icon = icon,
                        tint = displayAccent,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = displayAccent
                        )
                        if (isCompleted) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = tokens.accentSuccess,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.tasbih_completed),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.accentSuccess
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag(resetTestTag)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.tasbih_reset),
                        tint = tokens.textSecondary
                    )
                }
            }

            SakinahSectionDivider(
                color = displayAccent,
                height = 10.dp,
                alpha = 0.4f
            )

            // Dhikr Text Area (tappable to change on counter 1)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (editableDhikr) accent.copy(alpha = 0.35f) else tokens.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (editableDhikr && onEditDhikr != null) {
                            Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onEditDhikr)
                                .then(selectorTestTag?.let { Modifier.testTag(it) } ?: Modifier)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = dhikrText,
                            fontFamily = CairoFamily,
                            fontSize = 20.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (editableDhikr) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.tasbih_pick_dhikr_title),
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Large Interactive Tap Button Surface
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = displayAccent.copy(alpha = if (tokens.isArtMode) 0.16f else 0.12f),
                border = BorderStroke(1.5.dp, displayAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 132.dp)
                    .graphicsLayer {
                        scaleX = pulseScale.value
                        scaleY = pulseScale.value
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .combinedClickable(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            scope.launch {
                                pulseScale.snapTo(1f)
                                pulseScale.animateTo(
                                    targetValue = 0.96f,
                                    animationSpec = tween(70, easing = FastOutSlowInEasing)
                                )
                                pulseScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(90, easing = FastOutSlowInEasing)
                                )
                            }
                            onTap()
                        },
                        onLongClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onReset()
                        }
                    )
                    .testTag("${cardTestTag}_tap_button")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = countDisplay,
                            fontSize = 44.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = displayAccent,
                            modifier = Modifier.testTag("${cardTestTag}_count")
                        )
                        Text(
                            text = "/ $targetDisplay",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.tasbih_tap_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = displayAccent,
                trackColor = tokens.surfaceVariant
            )

            // Target Selector Row (33 / 100 / 1000)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TASBIH_TARGETS.forEach { preset ->
                    val selected = target == preset
                    val presetText = if (isArabic) {
                        ArabicNumerals.toArabicIndic(preset)
                    } else {
                        preset.toString()
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) displayAccent.copy(alpha = 0.2f) else tokens.surfaceVariant,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) displayAccent else tokens.cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTarget(preset) }
                            .testTag("${cardTestTag}_target_$preset")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = presetText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) displayAccent else tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DhikrPickerBottomSheet(
    currentDhikr: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customText by remember(currentDhikr) { mutableStateOf(currentDhikr) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("tasbih_dhikr_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.tasbih_pick_dhikr_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = tokens.accentPrimary
            )

            PRESET_ADHKAR.forEachIndexed { index, phrase ->
                val isSelected = phrase == currentDhikr
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) tokens.accentPrimary.copy(alpha = 0.16f) else tokens.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) tokens.accentPrimary else tokens.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(phrase) }
                        .testTag("tasbih_preset_$index")
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = phrase,
                            fontFamily = CairoFamily,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedTextField(
                value = customText,
                onValueChange = { customText = it },
                label = { Text(stringResource(R.string.tasbih_custom_dhikr_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accentPrimary,
                    unfocusedBorderColor = tokens.cardBorder,
                    focusedTextColor = tokens.textPrimary,
                    unfocusedTextColor = tokens.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tasbih_custom_input")
            )

            Button(
                onClick = {
                    val trimmed = customText.trim()
                    if (trimmed.isNotEmpty()) {
                        onSelect(trimmed)
                    }
                },
                enabled = customText.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accentPrimary,
                    contentColor = LogicBlack
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("tasbih_save_custom_button")
            ) {
                Text(
                    text = stringResource(R.string.tasbih_save),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
