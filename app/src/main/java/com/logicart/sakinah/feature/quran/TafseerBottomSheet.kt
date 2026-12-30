package com.logicart.sakinah.feature.quran

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ui.PackDownloadCard
import com.logicart.sakinah.core.packs.ui.rememberPackManager
import com.logicart.sakinah.core.packs.ui.rememberSettingsRepository
import com.logicart.sakinah.core.packs.ui.triggerPackDownload
import com.logicart.sakinah.core.quran.TafseerLoader
import com.logicart.sakinah.core.quran.TafseerSource
import com.logicart.sakinah.core.utils.ArabicNumerals
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafseerBottomSheet(
    state: TafseerState,
    surahNameAr: String,
    onDismiss: () -> Unit,
    onReloadTafseer: (Int, Int) -> Unit = { _, _ -> },
    onSelectSource: (TafseerSource) -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val packManager = rememberPackManager()
    val settingsRepo = rememberSettingsRepository()
    val packStates = packManager?.states?.collectAsState()?.value ?: emptyMap()
    val selectedSource = state.source
    val selectedPackId = selectedSource.packId
    val packState = packStates[selectedPackId] ?: PackState.NotInstalled
    val packTick = packManager?.packChangedTick?.collectAsState()?.value ?: 0L
    val isPackAvailable = remember(context, packTick, packState, selectedSource) {
        TafseerLoader.isTafseerAvailable(context, selectedSource)
    }

    LaunchedEffect(
        packTick,
        packState is PackState.Installed,
        state.surahNumber,
        state.ayahNumber,
        state.hasTafseer,
        selectedSource
    ) {
        val s = state.surahNumber
        val a = state.ayahNumber
        if (s != null && a != null && !state.hasTafseer && !state.isLoading && packState is PackState.Installed) {
            onReloadTafseer(s, a)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("tafseer_bottom_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Article,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.tafseer_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (state.surahNumber != null && state.ayahNumber != null) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "سورة $surahNameAr · آية ${ArabicNumerals.toArabicIndic(state.ayahNumber)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SakinahThemeExt.colors.muted,
                                textAlign = TextAlign.Right
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tafseer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.dialog_close),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TafseerSource.entries.forEach { source ->
                    val isSelected = source == selectedSource
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (!isSelected) onSelectSource(source)
                        },
                        label = { Text(text = stringResource(source.titleRes)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tafseer_source_chip_${source.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (state.ayahText.isNotEmpty()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = state.ayahText,
                        fontFamily = QuranFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 36.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Right,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tafseer_ayah_text")
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Spacer(modifier = Modifier.height(20.dp))
            }

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                !state.hasTafseer -> {
                    if (!isPackAvailable) {
                        val sourceLabel = stringResource(selectedSource.titleRes)
                        val titleOverride = if (selectedSource == TafseerSource.MUYASSAR) {
                            stringResource(R.string.pack_tafseer_missing_title)
                        } else {
                            stringResource(R.string.tafseer_pack_required_title, sourceLabel)
                        }
                        val bodyOverride = if (selectedSource == TafseerSource.MUYASSAR) {
                            stringResource(R.string.pack_tafseer_missing_body)
                        } else {
                            stringResource(R.string.tafseer_pack_required_body)
                        }
                        PackDownloadCard(
                            packId = selectedPackId,
                            packState = packState,
                            packMeta = packManager?.resolveMeta(selectedPackId),
                            titleOverride = titleOverride,
                            bodyOverride = bodyOverride,
                            onDownload = {
                                coroutineScope.launch {
                                    triggerPackDownload(packManager, settingsRepo, selectedPackId)
                                }
                            },
                            onCancel = { packManager?.cancelDownload(selectedPackId) },
                            onRetry = {
                                coroutineScope.launch {
                                    triggerPackDownload(packManager, settingsRepo, selectedPackId)
                                }
                            },
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.tafseer_not_available),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SakinahThemeExt.colors.muted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    Text(
                        text = "${stringResource(R.string.tafseer_label)} · ${stringResource(selectedSource.titleRes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SakinahThemeExt.colors.muted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = state.tafseerText,
                            fontFamily = FontFamily.Default,
                            fontSize = 16.sp,
                            lineHeight = 28.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Right,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tafseer_body_text")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
