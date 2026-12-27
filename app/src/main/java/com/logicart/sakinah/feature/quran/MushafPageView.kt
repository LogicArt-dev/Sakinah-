package com.logicart.sakinah.feature.quran

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.MushafFontFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.quran.Mushaf15LineLoader
import com.logicart.sakinah.core.quran.Mushaf15LinePage
import com.logicart.sakinah.core.quran.MushafLineData
import com.logicart.sakinah.core.quran.MushafPage
import com.logicart.sakinah.core.quran.MushafPageFitLogic
import com.logicart.sakinah.core.quran.PageJuzInfo
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.core.utils.ArabicNumerals
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val AYAH_MARKER_REGEX = Regex("\u06DD[\u0660-\u0669]+")

@Composable
fun MushafPageView(
    page: MushafPage,
    juzInfo: PageJuzInfo,
    fontSize: Float,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
    linePage: Mushaf15LinePage? = null,
    hideTextForMemo: Boolean = false,
    highlightedAyahKey: String? = null,
    isCompactChrome: Boolean = false,
    isContinuousVertical: Boolean = false,
    onRevealPageText: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val isArabic = isArabicLocale()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 64)

    val primaryBorderColor = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan
    val secondaryBorderColor = if (tokens.isArtMode) tokens.accentMagenta else tokens.accentWarm
    val cornerStarColor = if (tokens.isArtMode) tokens.accentViolet else tokens.accentLime
    val ayahMarkerColor = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan

    val resolvedLinePage = remember(page.pageNumber, linePage) {
        linePage ?: Mushaf15LineLoader.getPage(context, page.pageNumber)
    }
    val lines = resolvedLinePage?.lines.orEmpty()

    val primarySurahNumber = resolvedLinePage?.surah?.takeIf { it > 0 } ?: page.startSurah
    val primarySurah = remember(primarySurahNumber) {
        QuranDataLoader.getSurah(context, primarySurahNumber)
    }
    val surahHeaderLabel = remember(primarySurah, primarySurahNumber, isArabic) {
        primarySurah?.let { s ->
            if (isArabic) {
                "${s.name} · ${ArabicNumerals.toArabicIndic(s.number)}"
            } else {
                "${s.nameLatin} · ${s.number}"
            }
        } ?: if (isArabic) {
            ArabicNumerals.toArabicIndic(primarySurahNumber)
        } else {
            primarySurahNumber.toString()
        }
    }
    val juzHizbLabel = remember(juzInfo, isArabic) {
        if (isArabic) {
            "الجزء ${ArabicNumerals.toArabicIndic(juzInfo.juzNumber)} • الحزب ${ArabicNumerals.toArabicIndic(juzInfo.hizbNumber)} • ربع ${ArabicNumerals.toArabicIndic(juzInfo.rubNumber)}"
        } else {
            "Juz ${juzInfo.juzNumber} • Hizb ${juzInfo.hizbNumber} • Q${juzInfo.rubNumber}"
        }
    }

    val isOpeningSpread = page.pageNumber == 1 || page.pageNumber == 2
    val outerShape = if (isContinuousVertical) RectangleShape else RoundedCornerShape(16.dp)
    val outerHorizontalPad = if (isContinuousVertical) 4.dp else 8.dp
    val outerVerticalPad = if (isContinuousVertical) 0.dp else 4.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = outerHorizontalPad,
                vertical = outerVerticalPad
            )
            .clip(outerShape)
            .background(tokens.background)
    ) {
        val isLandscape = maxWidth > maxHeight
        val frameHorizontalPad = when {
            isLandscape -> 24.dp
            isOpeningSpread -> 22.dp
            else -> 16.dp
        }
        val frameVerticalPad = when {
            isContinuousVertical -> 10.dp
            isCompactChrome || isLandscape || isFullscreen -> 10.dp
            else -> 12.dp
        }
        val bodyHorizontalPad = when {
            isLandscape -> 14.dp
            isOpeningSpread -> 10.dp
            else -> 4.dp
        }

        SakinahPatternBackground(
            modifier = Modifier.fillMaxSize(),
            tileSize = 72.dp,
            patternColor = primaryBorderColor,
            alpha = if (tokens.isArtMode) 0.04f else 0.03f
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Ornamental Sakinah Double Frame + Corner Arabesque Ornaments
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val outerInset = if (isContinuousVertical) 2.dp.toPx() else 5.dp.toPx()
                    val innerInset = if (isContinuousVertical) 6.dp.toPx() else 10.dp.toPx()
                    val outerRadius = if (isContinuousVertical) 2.dp.toPx() else 14.dp.toPx()
                    val innerRadius = if (isContinuousVertical) 2.dp.toPx() else 10.dp.toPx()

                    drawRoundRect(
                        color = primaryBorderColor.copy(alpha = if (tokens.isArtMode) 0.74f else 0.66f),
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
                        cornerRadius = CornerRadius(outerRadius, outerRadius),
                        style = Stroke(width = if (isContinuousVertical) 1.5.dp.toPx() else 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = secondaryBorderColor.copy(alpha = if (tokens.isArtMode) 0.50f else 0.42f),
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                        cornerRadius = CornerRadius(innerRadius, innerRadius),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    val ornamentSize = if (isContinuousVertical) 16.dp.toPx() else 20.dp.toPx()
                    val cornerOffset = innerInset + 7.dp.toPx()
                    drawCornerOrnament(
                        center = Offset(cornerOffset, cornerOffset),
                        radius = ornamentSize * 0.34f,
                        outerColor = primaryBorderColor.copy(alpha = 0.78f),
                        innerColor = cornerStarColor.copy(alpha = 0.78f)
                    )
                    drawCornerOrnament(
                        center = Offset(size.width - cornerOffset, cornerOffset),
                        radius = ornamentSize * 0.34f,
                        outerColor = primaryBorderColor.copy(alpha = 0.78f),
                        innerColor = cornerStarColor.copy(alpha = 0.78f)
                    )
                    drawCornerOrnament(
                        center = Offset(cornerOffset, size.height - cornerOffset),
                        radius = ornamentSize * 0.34f,
                        outerColor = primaryBorderColor.copy(alpha = 0.78f),
                        innerColor = cornerStarColor.copy(alpha = 0.78f)
                    )
                    drawCornerOrnament(
                        center = Offset(size.width - cornerOffset, size.height - cornerOffset),
                        radius = ornamentSize * 0.34f,
                        outerColor = primaryBorderColor.copy(alpha = 0.78f),
                        innerColor = cornerStarColor.copy(alpha = 0.78f)
                    )

                    if (isContinuousVertical) {
                        // Subtle seam divider separating contiguous Mushaf pages
                        drawLine(
                            color = primaryBorderColor.copy(alpha = 0.45f),
                            start = Offset(0f, size.height - 0.5.dp.toPx()),
                            end = Offset(size.width, size.height - 0.5.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = frameHorizontalPad, vertical = frameVerticalPad)
                        .testTag("mushaf_page_${page.pageNumber}"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // ═══ TOP HEADER STRIP (3-Zone Sakinah Layout) ═══
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 1.dp)
                                .testTag("mushaf_page_header_strip"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = surahHeaderLabel,
                                fontFamily = CairoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = primaryBorderColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.weight(1f)
                            )

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = primaryBorderColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.2.dp, primaryBorderColor.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("mushaf_page_number_badge")
                            ) {
                                Text(
                                    text = if (isArabic) {
                                        ArabicNumerals.toArabicIndic(page.pageNumber)
                                    } else {
                                        page.pageNumber.toString()
                                    },
                                    fontFamily = CairoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryBorderColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                                )
                            }

                            Text(
                                text = juzHizbLabel,
                                fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))
                    SakinahSectionDivider(
                        color = primaryBorderColor,
                        height = 5.dp,
                        alpha = 0.52f,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))

                    // ═══ AUTHENTIC 15-LINE PRE-LAID UTHMANI MUSHAF CONTENT ═══
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 780.dp else 640.dp)
                            .weight(1f)
                            .padding(horizontal = bodyHorizontalPad)
                    ) {
                        if (hideTextForMemo) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tokens.surfaceVariant.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, primaryBorderColor.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 120.dp)
                                        .clickable(enabled = onRevealPageText != null) {
                                            onRevealPageText?.invoke()
                                        }
                                        .testTag("mushaf_memo_hidden_box")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.quran_memo_tap_to_reveal),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = primaryBorderColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else if (lines.isNotEmpty()) {
                            val availableWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                            val availableHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                            val lineCount = lines.size
                            val slotHeightPx = availableHeightPx / lineCount.toFloat()
                            val scaledDensity = (density.density * density.fontScale).coerceAtLeast(0.5f)
                            val userOffsetSp = ((fontSize - MushafPageFitLogic.DEFAULT_USER_FONT_SP) * 0.25f)
                                .coerceIn(-1.5f, 1.5f)
                            val maxCandidateSp = (if (isOpeningSpread) 30f else 28f) + userOffsetSp

                            val textLines = remember(lines) {
                                lines.filter { it.isText || it.isBasmala }
                            }

                            val fittedFontSp = remember(
                                page.pageNumber,
                                availableWidthPx.roundToInt(),
                                slotHeightPx.roundToInt(),
                                scaledDensity,
                                maxCandidateSp,
                                textLines
                            ) {
                                MushafPageFitLogic.solveUniformSingleLineFontSizeSp(
                                    lineCount = lineCount,
                                    availableWidthPx = availableWidthPx,
                                    slotHeightPx = slotHeightPx,
                                    scaledDensity = scaledDensity,
                                    maxFontSp = maxCandidateSp,
                                    minFontSp = 9.5f,
                                    stepSp = 0.5f,
                                    widthSafetyRatio = if (isOpeningSpread) 0.94f else 0.975f
                                ) { candidateSp ->
                                    val measureStyle = TextStyle(
                                        fontFamily = MushafFontFamily,
                                        fontSize = candidateSp.sp,
                                        textDirection = TextDirection.Rtl
                                    )
                                    var maxLineWidth = 0f
                                    for (ln in textLines) {
                                        val measured = textMeasurer.measure(
                                            text = AnnotatedString(ln.text),
                                            style = measureStyle,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                        // Add tiny breathing room per word gap so justified Row never crowds
                                        val gapCount = (MushafPageFitLogic.splitArabicWords(ln.text).size - 1)
                                            .coerceAtLeast(0)
                                        val effectiveWidth = measured.size.width.toFloat() +
                                            gapCount * (candidateSp * scaledDensity * 0.06f)
                                        if (effectiveWidth > maxLineWidth) {
                                            maxLineWidth = effectiveWidth
                                        }
                                    }
                                    maxLineWidth
                                }
                            }

                            val slotHeightDp = MushafPageFitLogic.computeLineSlotHeightDp(
                                availableHeightDp = maxHeight.value,
                                lineCount = lineCount
                            ).dp

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("mushaf_lines_container_${page.pageNumber}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = if (isOpeningSpread) {
                                    Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                                } else {
                                    Arrangement.Top
                                }
                            ) {
                                lines.forEach { lineData ->
                                    val isHighlighted = Mushaf15LineLoader.isAyahInVerseRange(
                                        ayahKey = highlightedAyahKey,
                                        verseRange = lineData.verseRange
                                    )
                                    val lineModifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isOpeningSpread) {
                                                Modifier.height(slotHeightDp * 0.86f)
                                            } else {
                                                Modifier.weight(1f)
                                            }
                                        )
                                        .then(
                                            if (isHighlighted) {
                                                Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(tokens.accentMagenta.copy(alpha = 0.16f))
                                            } else {
                                                Modifier
                                            }
                                        )

                                    when {
                                        lineData.isSurahHeader -> {
                                            val headerSurahNum = lineData.surah ?: primarySurahNumber
                                            val surahAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan
                                            Box(
                                                modifier = lineModifier
                                                    .padding(vertical = 1.dp)
                                                    .testTag("mushaf_surah_header_$headerSurahNum"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                SakinahCard(
                                                    modifier = Modifier.fillMaxSize(),
                                                    showPattern = true,
                                                    accentBorderColor = surahAccent.copy(alpha = 0.6f),
                                                    patternColor = surahAccent,
                                                    patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f
                                                ) {
                                                    Box(
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                            Text(
                                                                text = lineData.text,
                                                                fontFamily = CairoFamily,
                                                                fontSize = ((slotHeightPx / scaledDensity) * 0.44f)
                                                                    .coerceIn(11f, 18f).sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = surahAccent,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis,
                                                                textAlign = TextAlign.Center
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        lineData.isBasmala -> {
                                            Box(
                                                modifier = lineModifier
                                                    .testTag("mushaf_bismillah_$primarySurahNumber"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                    Text(
                                                        text = lineData.text,
                                                        style = TextStyle(
                                                            fontFamily = MushafFontFamily,
                                                            fontSize = (fittedFontSp * 1.02f).sp,
                                                            color = primaryBorderColor,
                                                            textAlign = TextAlign.Center,
                                                            textDirection = TextDirection.Rtl
                                                        ),
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }

                                        lineData.centered -> {
                                            MushafCenteredLine(
                                                lineText = lineData.text,
                                                fontSizeSp = fittedFontSp,
                                                textColor = tokens.textPrimary,
                                                markerColor = ayahMarkerColor,
                                                modifier = lineModifier
                                            )
                                        }

                                        else -> {
                                            MushafJustifiedLine(
                                                lineData = lineData,
                                                fontSizeSp = fittedFontSp,
                                                textColor = tokens.textPrimary,
                                                markerColor = ayahMarkerColor,
                                                modifier = lineModifier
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
}

@Composable
private fun MushafJustifiedLine(
    lineData: MushafLineData,
    fontSizeSp: Float,
    textColor: Color,
    markerColor: Color,
    modifier: Modifier = Modifier
) {
    val words = remember(lineData.text) {
        MushafPageFitLogic.splitArabicWords(lineData.text)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (words.size > 1) {
                Arrangement.SpaceBetween
            } else {
                Arrangement.Center
            }
        ) {
            words.forEach { token ->
                val isMarker = MushafPageFitLogic.isAyahMarkerToken(token)
                Text(
                    text = token,
                    style = TextStyle(
                        fontFamily = MushafFontFamily,
                        fontSize = fontSizeSp.sp,
                        color = if (isMarker) markerColor else textColor,
                        textDirection = TextDirection.Rtl
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun MushafCenteredLine(
    lineText: String,
    fontSizeSp: Float,
    textColor: Color,
    markerColor: Color,
    modifier: Modifier = Modifier
) {
    val annotated = remember(lineText, textColor, markerColor) {
        buildAnnotatedString {
            var lastEnd = 0
            AYAH_MARKER_REGEX.findAll(lineText).forEach { match ->
                if (match.range.first > lastEnd) {
                    append(lineText.substring(lastEnd, match.range.first))
                }
                withStyle(SpanStyle(color = markerColor)) {
                    append(match.value)
                }
                lastEnd = match.range.last + 1
            }
            if (lastEnd < lineText.length) {
                append(lineText.substring(lastEnd))
            }
        }
    }
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = annotated,
                style = TextStyle(
                    fontFamily = MushafFontFamily,
                    fontSize = fontSizeSp.sp,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    textDirection = TextDirection.Rtl
                ),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun DrawScope.drawCornerOrnament(
    center: Offset,
    radius: Float,
    outerColor: Color,
    innerColor: Color
) {
    val path = Path()
    val points = 8
    for (i in 0 until points * 2) {
        val angle = i * Math.PI / points
        val r = if (i % 2 == 0) radius else radius * 0.44f
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = outerColor, style = Stroke(width = 1.2.dp.toPx()))
    drawCircle(color = innerColor, radius = radius * 0.2f, center = center)
}
