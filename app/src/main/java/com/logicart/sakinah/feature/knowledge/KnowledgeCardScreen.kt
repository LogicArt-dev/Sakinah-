package com.logicart.sakinah.feature.knowledge

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.ArtMagenta
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.CreativeViolet
import com.logicart.sakinah.core.design.CyberNavy
import com.logicart.sakinah.core.design.ErrorDark
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.LogicCyan
import com.logicart.sakinah.core.design.PureWhite
import com.logicart.sakinah.core.design.SakinahGold
import com.logicart.sakinah.core.design.SakinahOrange
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.SignalLime
import com.logicart.sakinah.core.design.TajawalFamily
import com.logicart.sakinah.core.knowledge.TahqiqVerdict
import com.logicart.sakinah.core.share.OffscreenSquareCaptureHost
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahPatternBackground

private const val KNOWLEDGE_CARD_PX = 1080

@Composable
fun KnowledgeCardGraphic(
    payload: KnowledgeCardPayload,
    modifier: Modifier = Modifier
) {
    val titleFontSize = when {
        payload.title.length > 70 -> 34.sp
        payload.title.length > 45 -> 40.sp
        else -> 46.sp
    }
    val insightFontSize = when {
        payload.insight.length > 360 -> 22.sp
        payload.insight.length > 220 -> 26.sp
        else -> 32.sp
    }
    val verdictTint = when (payload.verdict) {
        TahqiqVerdict.AUTHENTIC -> SignalLime
        TahqiqVerdict.FAMOUS -> SakinahOrange
        TahqiqVerdict.DISPUTED -> LogicCyan
        TahqiqVerdict.WEAK -> ErrorDark
        TahqiqVerdict.MIXED -> ArtMagenta
        TahqiqVerdict.FABRICATED -> ErrorDark
        null -> ArtMagenta
    }

    Box(
        modifier = modifier
            .requiredSize(KNOWLEDGE_CARD_PX.dp)
            .background(
                Brush.linearGradient(
                    colors = listOf(LogicBlack, CyberNavy, CreativeViolet.copy(alpha = 0.55f))
                )
            )
    ) {
        // Top ArtMagenta -> CreativeViolet gradient bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(ArtMagenta, CreativeViolet, LogicCyan)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 76.dp, vertical = 68.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Sakinah Brand + Category Pill
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "سَكينة",
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        color = ArtMagenta
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CreativeViolet.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = payload.categoryLabel,
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = SakinahGold,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Middle: Title + Divider + Key Insight (+ Verdict pill for Tahqiq)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (payload.verdict != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = verdictTint.copy(alpha = 0.18f),
                            border = BorderStroke(1.5.dp, verdictTint.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = knowledgeVerdictLabel(payload.verdict),
                                fontFamily = CairoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = verdictTint,
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    Text(
                        text = payload.title,
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = titleFontSize,
                        lineHeight = (titleFontSize.value * 1.4f).sp,
                        color = PureWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                    Box(
                        modifier = Modifier
                            .width(180.dp)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(ArtMagenta, LogicCyan)
                                )
                            )
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    if (payload.insight.isNotBlank()) {
                        Text(
                            text = payload.insight,
                            fontFamily = TajawalFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = insightFontSize,
                            lineHeight = (insightFontSize.value * 1.65f).sp,
                            color = PureWhite.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center,
                            maxLines = 9,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom: Source line + Sakinah footer & LogicArt logo
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (payload.sourceLine.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = payload.sourceLine,
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = SakinahGold.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Box(
                    modifier = Modifier
                        .width(260.dp)
                        .height(1.dp)
                        .background(PureWhite.copy(alpha = 0.18f))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logicart_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = "سَكينة — حيث يلتقي السكون بالتقنية",
                            fontFamily = TajawalFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 20.sp,
                            color = PureWhite.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KnowledgeCardScreen(
    onBack: () -> Unit,
    viewModel: KnowledgeCardViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMsg = stringResource(R.string.knowledge_card_saved)

    LaunchedEffect(state.savedSuccessfully) {
        if (state.savedSuccessfully) {
            snackbarHostState.showSnackbar(savedMsg)
            viewModel.resetSavedFlag()
        }
    }

    Scaffold(
        containerColor = tokens.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.knowledge_card_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("knowledge_card_back")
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
            val payload = state.payload
            if (payload != null && state.capturedBitmap == null && !state.hasError) {
                OffscreenSquareCaptureHost(
                    captureKey = "${payload.type}_${payload.id}",
                    onCapture = { viewModel.onCapture(it) },
                    onCaptureError = { viewModel.onCaptureError() }
                ) {
                    KnowledgeCardGraphic(payload = payload)
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    state.isLoadingData || state.isCapturing -> {
                        CircularProgressIndicator(color = tokens.accentPrimary)
                    }
                    state.hasError || state.capturedBitmap == null -> {
                        KnowledgeMissingCard(
                            message = stringResource(R.string.knowledge_card_error)
                        )
                    }
                    else -> {
                        val bmp = state.capturedBitmap!!
                        val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 520.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            SakinahCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                                accentBorderColor = tokens.accentPrimary.copy(alpha = 0.5f)
                            ) {
                                Image(
                                    bitmap = imageBitmap,
                                    contentDescription = payload?.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Button(
                                onClick = { viewModel.shareViaIntent(context) },
                                enabled = state.shareUri != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("knowledge_card_share_button"),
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
                                Text(text = stringResource(R.string.knowledge_card_share))
                            }

                            OutlinedButton(
                                onClick = { viewModel.saveToGallery() },
                                enabled = !state.isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("knowledge_card_save_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(R.string.knowledge_card_save_gallery))
                            }
                        }
                    }
                }
            }
        }
    }
}
