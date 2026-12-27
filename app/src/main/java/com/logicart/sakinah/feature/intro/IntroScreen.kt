package com.logicart.sakinah.feature.intro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.ArtMagenta
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.CreativeViolet
import com.logicart.sakinah.core.design.CyberNavy
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.LogicCyan
import com.logicart.sakinah.core.design.MutedGray
import com.logicart.sakinah.core.design.PlusJakartaSansFamily
import com.logicart.sakinah.core.design.PureWhite
import com.logicart.sakinah.core.design.SakinahGold
import com.logicart.sakinah.core.design.SpaceGroteskFamily
import com.logicart.sakinah.core.design.TajawalFamily
import kotlinx.coroutines.delay

@Composable
fun IntroScreen(
    appLanguage: String,
    onMarkCompleted: () -> Unit,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isArabic = remember(appLanguage, configuration) {
        when (appLanguage.uppercase()) {
            "AR" -> true
            "EN" -> false
            else -> configuration.locales[0]?.language == "ar"
        }
    }

    val fullText = remember(context, isArabic) {
        IntroTextLoader.load(context, isArabic)
    }
    val charDelayMs = remember(fullText) {
        IntroTypewriterTiming.computeCharDelayMs(fullText)
    }

    var visibleChars by remember(fullText) { mutableIntStateOf(0) }
    var isRevealed by remember(fullText) { mutableStateOf(false) }
    var markedCompleted by remember { mutableStateOf(false) }

    fun markCompletedOnce() {
        if (!markedCompleted) {
            markedCompleted = true
            onMarkCompleted()
        }
    }

    fun revealAllNow() {
        visibleChars = fullText.length
        isRevealed = true
        markCompletedOnce()
    }

    LaunchedEffect(fullText, isRevealed) {
        if (isRevealed) {
            visibleChars = fullText.length
            markCompletedOnce()
            return@LaunchedEffect
        }
        while (visibleChars < fullText.length) {
            val nextIndex = visibleChars
            visibleChars = nextIndex + 1
            val waitMs = IntroTypewriterTiming.delayAfterIndex(fullText, nextIndex, charDelayMs)
            if (waitMs > 0L) {
                delay(waitMs)
            }
        }
        isRevealed = true
        markCompletedOnce()
    }

    val backgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                LogicBlack,
                CyberNavy,
                CreativeViolet.copy(alpha = 0.14f),
                LogicBlack
            )
        )
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(visibleChars) {
        if (!isRevealed && scrollState.maxValue > 0 && visibleChars > 0) {
            // Gently follow the typing line on compact screens.
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .testTag("intro_screen")
    ) {
        // Static low-opacity ornament layer isolated from text recomposition.
        IntroOrnamentBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: subtle Sakinah brand mark + always-available Skip button.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_art),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = TextStyle(
                            fontFamily = if (isArabic) CairoFamily else SpaceGroteskFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = PureWhite.copy(alpha = 0.88f)
                        )
                    )
                }

                val skipLabel = stringResource(R.string.intro_skip)
                TextButton(
                    onClick = {
                        markCompletedOnce()
                        onComplete()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics { contentDescription = skipLabel }
                        .testTag("intro_skip_button")
                ) {
                    Text(
                        text = skipLabel,
                        style = TextStyle(
                            fontFamily = if (isArabic) TajawalFamily else PlusJakartaSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            color = MutedGray
                        )
                    )
                }
            }

            // Thin arabesque accent line near top.
            Icon(
                painter = painterResource(id = R.drawable.pattern_arabesque_line),
                contentDescription = null,
                tint = SakinahGold.copy(alpha = 0.28f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Main typewriter text area — tapping anywhere reveals full text immediately.
            val tapHint = stringResource(R.string.intro_tap_hint)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (!isRevealed) revealAllNow()
                        }
                    )
                    .semantics {
                        contentDescription = fullText
                    }
                    .testTag("intro_text_area"),
                contentAlignment = Alignment.CenterStart
            ) {
                IntroTypewriterText(
                    fullText = fullText,
                    visibleChars = visibleChars,
                    isRevealed = isRevealed,
                    isArabic = isArabic,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(vertical = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Subtle tap hint fades out after full reveal; Continue button fades in.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !isRevealed,
                    enter = fadeIn(tween(250)),
                    exit = fadeOut(tween(220))
                ) {
                    Text(
                        text = tapHint,
                        style = TextStyle(
                            fontFamily = if (isArabic) TajawalFamily else PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = MutedGray.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isRevealed,
                    enter = fadeIn(tween(420)),
                    exit = fadeOut(tween(200))
                ) {
                    val continueLabel = stringResource(R.string.intro_continue)
                    Button(
                        onClick = {
                            markCompletedOnce()
                            onComplete()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArtMagenta,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 320.dp)
                            .heightIn(min = 52.dp)
                            .semantics { contentDescription = continueLabel }
                            .testTag("intro_continue_button")
                    ) {
                        Text(
                            text = continueLabel,
                            style = TextStyle(
                                fontFamily = if (isArabic) CairoFamily else SpaceGroteskFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom LogicArt brand identity using the official attached logo.
            LogicArtBrandFooter(isArabic = isArabic)
        }
    }
}

@Composable
private fun IntroOrnamentBackground() {
    Box(modifier = Modifier.fillMaxSize()) {
        Icon(
            painter = painterResource(id = R.drawable.pattern_eight_star),
            contentDescription = null,
            tint = SakinahGold.copy(alpha = 0.055f),
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopEnd)
                .padding(top = 48.dp)
        )
        Icon(
            painter = painterResource(id = R.drawable.pattern_eight_star),
            contentDescription = null,
            tint = LogicCyan.copy(alpha = 0.045f),
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.BottomStart)
                .padding(bottom = 84.dp)
        )
    }
}

@Composable
private fun IntroTypewriterText(
    fullText: String,
    visibleChars: Int,
    isRevealed: Boolean,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val shownText = fullText.take(visibleChars.coerceIn(0, fullText.length))
    val fontFamily = if (isArabic) TajawalFamily else PlusJakartaSansFamily

    val cursorAlpha = if (!isRevealed) {
        val transition = rememberInfiniteTransition(label = "intro_cursor")
        val alpha by transition.animateFloat(
            initialValue = 0.15f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "intro_cursor_alpha"
        )
        alpha
    } else {
        0f
    }

    val annotated = buildAnnotatedString {
        append(shownText)
        if (!isRevealed) {
            withStyle(
                SpanStyle(
                    color = SakinahGold.copy(alpha = cursorAlpha),
                    fontWeight = FontWeight.Normal
                )
            ) {
                append("▍")
            }
        }
    }

    Text(
        text = annotated,
        style = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isArabic) 16.sp else 15.sp,
            lineHeight = if (isArabic) 30.sp else 27.sp,
            color = PureWhite,
            textAlign = TextAlign.Start
        ),
        modifier = modifier
    )
}

@Composable
private fun LogicArtBrandFooter(isArabic: Boolean) {
    val logoResId = rememberLogoDrawableId()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (logoResId != 0) {
            Image(
                painter = painterResource(id = logoResId),
                contentDescription = stringResource(R.string.intro_logo_content_description),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("intro_logicart_logo")
            )
        } else {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = LogicCyan)) { append("Logic") }
                    withStyle(SpanStyle(color = ArtMagenta)) { append("Art") }
                },
                style = TextStyle(
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp
                ),
                modifier = Modifier.testTag("intro_logicart_text_fallback")
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.intro_brand_tagline),
            style = TextStyle(
                fontFamily = if (isArabic) TajawalFamily else PlusJakartaSansFamily,
                fontSize = 11.sp,
                color = MutedGray.copy(alpha = 0.68f),
                textAlign = TextAlign.Center
            ),
            modifier = Modifier.alpha(0.92f)
        )
    }
}

@Composable
private fun rememberLogoDrawableId(): Int = R.drawable.logicart_logo
