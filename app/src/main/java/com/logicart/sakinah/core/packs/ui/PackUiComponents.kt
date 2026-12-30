package com.logicart.sakinah.core.packs.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.work.ExistingWorkPolicy
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.packs.PackCatalog
import com.logicart.sakinah.core.packs.PackManager
import com.logicart.sakinah.core.packs.PackState
import com.logicart.sakinah.core.packs.ResolvedPackMeta
import com.logicart.sakinah.core.packs.toMessageRes
import com.logicart.sakinah.core.ui.SakinahCard
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PackUiEntryPoint {
    fun packManager(): PackManager
    fun settingsRepository(): SettingsRepository
}

@Composable
fun rememberPackManager(): PackManager? {
    val context = LocalContext.current
    return remember(context) {
        val appContext = context.applicationContext ?: context
        runCatching {
            EntryPointAccessors.fromApplication(appContext, PackUiEntryPoint::class.java).packManager()
        }.getOrNull()
    }
}

@Composable
fun rememberSettingsRepository(): SettingsRepository? {
    val context = LocalContext.current
    return remember(context) {
        val appContext = context.applicationContext ?: context
        runCatching {
            EntryPointAccessors.fromApplication(appContext, PackUiEntryPoint::class.java).settingsRepository()
        }.getOrNull()
    }
}

suspend fun triggerPackDownload(
    packManager: PackManager?,
    settingsRepository: SettingsRepository?,
    packId: String
) {
    val manager = packManager ?: return
    val wifiOnly = runCatching { settingsRepository?.isPackWifiOnly() ?: true }.getOrDefault(true)
    manager.enqueueDownload(
        packId = packId,
        wifiOnly = wifiOnly,
        existingPolicy = ExistingWorkPolicy.REPLACE
    )
}

fun formatPackSizeText(context: Context, bytes: Long): String {
    val mb = (bytes.toDouble() / (1024.0 * 1024.0)).coerceAtLeast(0.1)
    return context.getString(R.string.pack_size_mb, mb)
}

@Composable
fun PackDownloadCard(
    packId: String,
    packState: PackState,
    packMeta: ResolvedPackMeta?,
    titleOverride: String? = null,
    bodyOverride: String? = null,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    val context = LocalContext.current
    val fallbackSpec = PackCatalog.byId(packId)
    val title = titleOverride
        ?: packMeta?.let { stringResource(it.titleRes) }
        ?: fallbackSpec?.let { stringResource(it.titleRes) }
        ?: packId
    val body = bodyOverride
        ?: packMeta?.let { stringResource(it.descRes) }
        ?: fallbackSpec?.let { stringResource(it.descRes) }
        ?: ""
    val sizeBytes = packMeta?.sizeBytes ?: fallbackSpec?.defaultSizeBytes ?: 0L
    val sizeText = formatPackSizeText(context, sizeBytes)

    SakinahCard(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("pack_download_card_$packId")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.accentPrimary.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = if (packState is PackState.Failed) {
                            Icons.Outlined.ErrorOutline
                        } else {
                            Icons.Outlined.CloudDownload
                        },
                        contentDescription = null,
                        tint = if (packState is PackState.Failed) {
                            MaterialTheme.colorScheme.error
                        } else {
                            tokens.accentPrimary
                        },
                        modifier = Modifier
                            .padding(10.dp)
                            .size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                    if (body.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary
                        )
                    }
                }
            }

            when (packState) {
                is PackState.Downloading -> {
                    val fraction = (packState.progressPercent.coerceIn(0, 100) / 100f)
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                        color = tokens.accentPrimary,
                        trackColor = tokens.surfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.pack_progress_percent,
                                packState.progressPercent,
                                sizeText
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary
                        )
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pack_cancel_btn_$packId")
                        ) {
                            Text(stringResource(R.string.pack_action_cancel))
                        }
                    }
                }

                PackState.Queued -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = tokens.accentPrimary,
                        trackColor = tokens.surfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sizeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.textSecondary
                        )
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pack_cancel_btn_$packId")
                        ) {
                            Text(stringResource(R.string.pack_action_cancel))
                        }
                    }
                }

                PackState.Verifying -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = tokens.accentSuccess,
                        trackColor = tokens.surfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.pack_verifying),
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary
                    )
                }

                is PackState.Failed -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = stringResource(packState.error.toMessageRes()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentPrimary,
                            contentColor = tokens.onAccentPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pack_retry_btn_$packId")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.pack_action_retry))
                    }
                }

                PackState.NotInstalled, is PackState.Installed -> {
                    Button(
                        onClick = onDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentPrimary,
                            contentColor = tokens.onAccentPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pack_download_btn_$packId")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${stringResource(R.string.pack_action_download)} ($sizeText)")
                    }
                }
            }
        }
    }
}

@Composable
fun PackProgressBanner(
    packStates: Map<String, PackState>,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeStates = packStates.values.filter {
        it is PackState.Queued || it is PackState.Downloading || it is PackState.Verifying
    }
    AnimatedVisibility(visible = activeStates.isNotEmpty(), modifier = modifier) {
        val tokens = SakinahThemeExt.tokens
        val totalActive = activeStates.size.coerceAtLeast(1)
        val sumPct = activeStates.sumOf { state ->
            when (state) {
                PackState.Queued -> 0
                is PackState.Downloading -> state.progressPercent.coerceIn(0, 100)
                PackState.Verifying -> 99
                else -> 100
            }
        }
        val avgPct = (sumPct / totalActive).coerceIn(0, 100)

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = tokens.surface,
            border = BorderStroke(1.dp, tokens.accentPrimary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pack_progress_banner")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            tint = tokens.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.pack_banner_downloading, totalActive, avgPct),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = tokens.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(
                        onClick = onOpenDetails,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pack_banner_details_btn")
                    ) {
                        Text(stringResource(R.string.pack_banner_details))
                    }
                }
                LinearProgressIndicator(
                    progress = { avgPct / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = tokens.accentPrimary,
                    trackColor = tokens.surfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackWelcomeSheet(
    essentialTotalBytes: Long,
    onDownloadNow: () -> Unit,
    onLater: () -> Unit
) {
    val tokens = SakinahThemeExt.tokens
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sizeText = formatPackSizeText(context, essentialTotalBytes)

    ModalBottomSheet(
        onDismissRequest = onLater,
        sheetState = sheetState,
        containerColor = tokens.surface,
        modifier = Modifier.testTag("pack_welcome_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                    Icon(
                        imageVector = Icons.Outlined.CloudDownload,
                        contentDescription = null,
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = stringResource(R.string.pack_welcome_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary
                    )
                }
                IconButton(onClick = onLater) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.pack_action_download_later),
                        tint = tokens.textSecondary
                    )
                }
            }

            Text(
                text = stringResource(R.string.pack_welcome_body),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textPrimary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = null,
                    tint = tokens.accentSuccess,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.pack_welcome_wifi_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary
                )
            }

            Button(
                onClick = onDownloadNow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accentPrimary,
                    contentColor = tokens.onAccentPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pack_welcome_download_btn")
            ) {
                Text("${stringResource(R.string.pack_action_download_essential)} ($sizeText)")
            }

            OutlinedButton(
                onClick = onLater,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("pack_welcome_later_btn")
            ) {
                Text(stringResource(R.string.pack_action_download_later))
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
