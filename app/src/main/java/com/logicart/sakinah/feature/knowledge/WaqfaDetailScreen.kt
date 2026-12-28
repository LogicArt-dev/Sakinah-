package com.logicart.sakinah.feature.knowledge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.knowledge.KnowledgeLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import com.logicart.sakinah.core.ui.SakinahSectionDivider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaqfaDetailScreen(
    id: String,
    onBack: () -> Unit,
    onShareCard: (String) -> Unit,
    onOpenTadabbur: (String) -> Unit,
    onOpenTarget: ((String, String) -> Unit)? = null
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    var currentId by remember(id) { mutableStateOf(id) }
    val allWaqfas = remember(context) { KnowledgeLoader.loadWaqfaIndex(context) }
    val waqfa = remember(currentId, context) { KnowledgeLoader.loadWaqfa(context, currentId) }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_waqfa_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("waqfa_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.knowledge_back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                actions = {
                    if (waqfa != null) {
                        IconButton(
                            onClick = { onShareCard(waqfa.id) },
                            modifier = Modifier.testTag("waqfa_detail_share_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.knowledge_share_card),
                                tint = tokens.accentPrimary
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
            if (waqfa == null) {
                KnowledgeMissingCard()
                return@SakinahPatternBackground
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        SakinahCard(
                            showPattern = true,
                            accentBorderColor = tokens.accentMagenta.copy(alpha = 0.55f),
                            containerBrush = Brush.verticalGradient(
                                colors = listOf(
                                    tokens.surface,
                                    tokens.accentViolet.copy(alpha = if (tokens.isArtMode) 0.16f else 0.06f)
                                )
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.PauseCircle,
                                    tint = tokens.accentMagenta,
                                    size = 52.dp
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = waqfa.shortTextAr,
                                    fontFamily = CairoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 21.sp,
                                    lineHeight = 36.sp,
                                    color = tokens.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                if (waqfa.refAr.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(18.dp))
                                    SakinahSectionDivider(
                                        color = tokens.accentGold,
                                        alpha = 0.45f,
                                        modifier = Modifier.widthIn(max = 200.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = waqfa.refAr,
                                        fontFamily = CairoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = tokens.dailyNameAccent,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onShareCard(waqfa.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("waqfa_share_card_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentPrimary,
                            contentColor = tokens.onAccentPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.knowledge_share_card))
                    }

                    val target = waqfa.resolvedTarget()
                    if (target != null) {
                        val (targetType, targetId) = target
                        val buttonText = if (targetType == "tadabbur") {
                            stringResource(R.string.waqfa_read_full_tadabbur)
                        } else {
                            stringResource(R.string.waqfa_open_source)
                        }
                        OutlinedButton(
                            onClick = {
                                val handler = onOpenTarget
                                if (handler != null) {
                                    handler(targetType, targetId)
                                } else if (targetType == "tadabbur") {
                                    onOpenTadabbur(targetId)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("waqfa_read_tadabbur_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = buttonText)
                        }
                    }

                    if (allWaqfas.size > 1) {
                        OutlinedButton(
                            onClick = {
                                val next = allWaqfas.filter { it.id != currentId }.randomOrNull()
                                if (next != null) currentId = next.id
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("waqfa_another_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = stringResource(R.string.waqfa_another))
                        }
                    }

                    if (waqfa.hashtags.isNotEmpty()) {
                        KnowledgeTagChips(tags = waqfa.hashtags)
                    }
                }
            }
        }
    }
}
