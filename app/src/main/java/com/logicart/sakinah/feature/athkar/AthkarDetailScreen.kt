package com.logicart.sakinah.feature.athkar

import android.content.Intent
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
    onShareAsImage: (AthkarItem) -> Unit = {},
    viewModel: AthkarDetailViewModel = hiltViewModel()
) {
    val items by viewModel.itemsState.collectAsStateWithLifecycle()
    val progressMap by viewModel.progress.collectAsStateWithLifecycle()
    val tokens = SakinahThemeExt.tokens
    val currentLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val isArabic = currentLocale.language.startsWith("ar", ignoreCase = true)
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val copiedToast = stringResource(R.string.athkar_copied_toast)

    val categoryTitle = viewModel.category?.let {
        if (isArabic) it.title_ar else it.title_en
    } ?: stringResource(R.string.athkar_title)
    val categoryAccent = tokens.accentPrimary

    val totalItems = items.size
    val completedItems = items.count { progressMap[it.id]?.completed == true }
    val progressFraction = if (totalItems > 0) completedItems.toFloat() / totalItems.toFloat() else 0f

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<AthkarItem?>(null) }
    var deletingItem by remember { mutableStateOf<AthkarItem?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = tokens.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
                actions = {
                    if (viewModel.isCustomCategory) {
                        IconButton(
                            onClick = {
                                editingItem = null
                                showEditorDialog = true
                            },
                            modifier = Modifier.testTag("custom_athkar_top_add_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = stringResource(R.string.custom_athkar_add_button),
                                tint = categoryAccent
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background,
                    titleContentColor = categoryAccent
                )
            )
        },
        floatingActionButton = {
            if (viewModel.isCustomCategory) {
                FloatingActionButton(
                    onClick = {
                        editingItem = null
                        showEditorDialog = true
                    },
                    containerColor = categoryAccent,
                    contentColor = tokens.onAccentPrimary,
                    modifier = Modifier.testTag("custom_athkar_fab")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.custom_athkar_add_button)
                    )
                }
            }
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

            if (viewModel.isCustomCategory && items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SakinahCard(
                        showPattern = true,
                        patternColor = categoryAccent,
                        accentBorderColor = categoryAccent.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FavoriteBorder,
                                contentDescription = null,
                                tint = categoryAccent,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(R.string.custom_athkar_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.custom_athkar_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    editingItem = null
                                    showEditorDialog = true
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("custom_athkar_empty_add_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.custom_athkar_add_button))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .weight(1f)
                        .testTag("athkar_detail_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(items, key = { _, it -> it.id }) { index, item ->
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
                                isCustomItem = viewModel.isCustomCategory,
                                onIncrement = { viewModel.incrementItem(item) },
                                onReset = { viewModel.resetItem(item) },
                                onCopy = {
                                    clipboard.setText(AnnotatedString(item.arabic))
                                    coroutineScope.launch { snackbarHostState.showSnackbar(copiedToast) }
                                },
                                onShareText = {
                                    val shareBody = buildString {
                                        append(item.arabic)
                                        if (item.reference.isNotBlank()) {
                                            append("\n— ")
                                            append(item.reference)
                                        }
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, categoryTitle))
                                },
                                onShareAsImage = { onShareAsImage(item) },
                                onEdit = if (viewModel.isCustomCategory) {
                                    {
                                        editingItem = item
                                        showEditorDialog = true
                                    }
                                } else null,
                                onDelete = if (viewModel.isCustomCategory) {
                                    { deletingItem = item }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        CustomDhikrEditorDialog(
            initialItem = editingItem,
            onDismiss = { showEditorDialog = false },
            onSave = { text, target, note ->
                val current = editingItem
                if (current == null) {
                    viewModel.addCustomDhikr(text, target, note)
                } else {
                    viewModel.updateCustomDhikr(current.id, text, target, note)
                }
                showEditorDialog = false
            }
        )
    }

    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            containerColor = tokens.surface,
            title = { Text(stringResource(R.string.custom_athkar_delete_title), color = tokens.textPrimary) },
            text = { Text(stringResource(R.string.custom_athkar_delete_body), color = tokens.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCustomDhikr(item.id)
                        deletingItem = null
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("custom_athkar_delete_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.custom_athkar_delete_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingItem = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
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
    isCustomItem: Boolean,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onCopy: () -> Unit,
    onShareText: () -> Unit,
    onShareAsImage: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: (() -> Unit)?
) {
    val tokens = SakinahThemeExt.tokens
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var showMenu by remember { mutableStateOf(false) }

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
            .combinedClickable(
                onClick = {},
                onLongClick = { showMenu = true }
            )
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1f)) {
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
                }
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("athkar_item_menu_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.athkar_more_options_cd),
                            tint = tokens.textSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.athkar_copy_action)) },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onCopy()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.athkar_share_text_action)) },
                            leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onShareText()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.share_image_dhikr_action)) },
                            leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onShareAsImage()
                            },
                            modifier = Modifier.testTag("athkar_share_image_${item.id}")
                        )
                        if (isCustomItem && onEdit != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.custom_athkar_edit_action)) },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onEdit()
                                },
                                modifier = Modifier.testTag("custom_athkar_edit_${item.id}")
                            )
                        }
                        if (isCustomItem && onDelete != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.custom_athkar_delete_action),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                },
                                modifier = Modifier.testTag("custom_athkar_delete_${item.id}")
                            )
                        }
                    }
                }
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

            if (item.reference.isNotBlank()) {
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

                    // 52dp circular tap-to-count button with 150ms scale pulse & CLOCK_TICK haptic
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
                            .size(52.dp)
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
                            style = MaterialTheme.typography.titleMedium,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomDhikrEditorDialog(
    initialItem: AthkarItem?,
    onDismiss: () -> Unit,
    onSave: (arabicText: String, targetCount: Int, note: String) -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    var text by remember(initialItem) { mutableStateOf(initialItem?.arabic.orEmpty()) }
    var targetStr by remember(initialItem) { mutableStateOf((initialItem?.count ?: 33).toString()) }
    var note by remember(initialItem) { mutableStateOf(initialItem?.reference.orEmpty()) }
    val presets = listOf(1, 3, 7, 33, 100)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        title = {
            Text(
                text = stringResource(
                    if (initialItem == null) R.string.custom_athkar_new_title
                    else R.string.custom_athkar_edit_title
                ),
                color = tokens.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.custom_athkar_text_label)) },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_athkar_text_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = targetStr == preset.toString(),
                            onClick = { targetStr = preset.toString() },
                            label = { Text("$preset") },
                            modifier = Modifier.testTag("custom_athkar_preset_$preset")
                        )
                    }
                }
                OutlinedTextField(
                    value = targetStr,
                    onValueChange = { raw ->
                        if (raw.all { it.isDigit() }) {
                            targetStr = raw
                        }
                    },
                    label = { Text(stringResource(R.string.custom_athkar_target_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_athkar_target_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.custom_athkar_note_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_athkar_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val count = (targetStr.toIntOrNull() ?: 33).coerceIn(1, 10000)
                    onSave(text, count, note)
                },
                enabled = text.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("custom_athkar_save_button")
            ) {
                Text(stringResource(R.string.custom_athkar_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.dialog_cancel))
            }
        }
    )
}
