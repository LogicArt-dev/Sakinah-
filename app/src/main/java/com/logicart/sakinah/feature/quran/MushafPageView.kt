package com.logicart.sakinah.feature.quran

import android.content.Context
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
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.quran.MushafPage
import com.logicart.sakinah.core.quran.MushafPageFitLogic
import com.logicart.sakinah.core.quran.PageAyahRef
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

@Composable
fun MushafPageView(
    page: MushafPage,
    juzInfo: PageJuzInfo,
    fontSize: Float,
    isFullscreen: Boolean,
    modifier: Modifier = Modifier,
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
    val textMeasurer = rememberTextMeasurer(cacheSize = 24)

    val primaryBorderColor = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan
    val secondaryBorderColor = if (tokens.isArtMode) tokens.accentMagenta else tokens.accentWarm
    val cornerStarColor = if (tokens.isArtMode) tokens.accentViolet else tokens.accentLime
    val ayahMarkerColor = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan

    val pageSections = remember(page.pageNumber) {
        val refs = buildAyahRefsForPage(context, page)
        val grouped = refs.groupBy { it.surahNumber }
        grouped.mapNotNull { (surahNumber, surahRefs) ->
            val surah = QuranDataLoader.getSurah(context, surahNumber) ?: return@mapNotNull null
            Triple(surah, surahRefs, surahRefs.first().ayahNumber == 1)
        }
    }

    val primarySurah = pageSections.firstOrNull()?.first
    val surahHeaderLabel = remember(primarySurah, isArabic) {
        primarySurah?.let { s ->
            if (isArabic) {
                "${s.name} · ${ArabicNumerals.toArabicIndic(s.number)}"
            } else {
                "${s.nameLatin} · ${s.number}"
            }
        }.orEmpty()
    }
    val juzHizbLabel = remember(juzInfo, isArabic) {
        if (isArabic) {
            "الجزء ${ArabicNumerals.toArabicIndic(juzInfo.juzNumber)} • الحزب ${ArabicNumerals.toArabicIndic(juzInfo.hizbNumber)} • ربع ${ArabicNumerals.toArabicIndic(juzInfo.rubNumber)}"
        } else {
            "Juz ${juzInfo.juzNumber} • Hizb ${juzInfo.hizbNumber} • Q${juzInfo.rubNumber}"
        }
    }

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
        val frameHorizontalPad = if (isLandscape) 24.dp else 18.dp
        val frameVerticalPad = when {
            isContinuousVertical -> 12.dp
            isCompactChrome || isLandscape || isFullscreen -> 12.dp
            else -> 14.dp
        }
        val bodyHorizontalPad = if (isLandscape) 10.dp else 4.dp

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
                    val innerInset = if (isContinuousVertical) 7.dp.toPx() else 11.dp.toPx()
                    val outerRadius = if (isContinuousVertical) 2.dp.toPx() else 14.dp.toPx()
                    val innerRadius = if (isContinuousVertical) 2.dp.toPx() else 10.dp.toPx()

                    drawRoundRect(
                        color = primaryBorderColor.copy(alpha = if (tokens.isArtMode) 0.72f else 0.65f),
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
                        cornerRadius = CornerRadius(outerRadius, outerRadius),
                        style = Stroke(width = if (isContinuousVertical) 1.5.dp.toPx() else 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = secondaryBorderColor.copy(alpha = if (tokens.isArtMode) 0.48f else 0.42f),
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                        cornerRadius = CornerRadius(innerRadius, innerRadius),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    val ornamentSize = if (isContinuousVertical) 18.dp.toPx() else 22.dp.toPx()
                    val cornerOffset = innerInset + 8.dp.toPx()
                    drawCornerOrnament(
                        center = Offset(cornerOffset, cornerOffset),
                        radius = ornamentSize * 0.34f,
                        outerColor = primaryBorderColor.copy(alpha = 0.75f),
                        innerColor = cornerStarColor.copy(alpha = 0.75f)
                    )
                    drawCornerOrnament(
                        center = Offset(size.width - cornerOffset, cornerOffset),
                        radius = ornamentSize * 0.34f,
                        outerColor = primaryBorderColor.copy(alpha = 0.75f),
                        innerColor = cornerStarColor.copy(alpha = 0.75f)
                    )
                    drawCornerOrnament(
                        center = Offset(cornerOffset, size.height - cornerOffset),
                        radius = ornamentSize * 0.34f,
                        outerColor = primaryBorderColor.copy(alpha = 0.75f),
                        innerColor = cornerStarColor.copy(alpha = 0.75f)
                    )
                    drawCornerOrnament(
                        center = Offset(size.width - cornerOffset, size.height - cornerOffset),
                        radius = ornamentSize * 0.34f,
                        outerColor = primaryBorderColor.copy(alpha = 0.75f),
                        innerColor = cornerStarColor.copy(alpha = 0.75f)
                    )

                    if (isContinuousVertical) {
                        // Subtle seam line between contiguous vertical pages (Shamarly style)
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
                                .padding(horizontal = 10.dp, vertical = 1.dp)
                                .testTag("mushaf_page_header_strip"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    style = MaterialTheme.typography.labelLarge,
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

                    Spacer(modifier = Modifier.height(4.dp))
                    SakinahSectionDivider(
                        color = primaryBorderColor,
                        height = 6.dp,
                        alpha = 0.55f,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    // ═══ AUTO-FITTED PAGE CONTENT AREA (NO INNER SCROLL, NO EMPTY BOTTOM) ═══
                    val annotatedSections = remember(
                        pageSections,
                        ayahMarkerColor,
                        highlightedAyahKey,
                        tokens.accentMagenta,
                        tokens.textPrimary
                    ) {
                        pageSections.map { (surah, refs, startsSurah) ->
                            val flow = buildAnnotatedString {
                                refs.forEachIndexed { index, ref ->
                                    val ayah = surah.ayahs.firstOrNull { it.number == ref.ayahNumber }
                                    val text = ayah?.text ?: return@forEachIndexed
                                    if (index > 0) append(' ')
                                    val isHighlighted = highlightedAyahKey == "${surah.number}:${ref.ayahNumber}"
                                    if (isHighlighted) {
                                        withStyle(
                                            SpanStyle(
                                                background = tokens.accentMagenta.copy(alpha = 0.22f),
                                                color = tokens.textPrimary
                                            )
                                        ) {
                                            append(text)
                                        }
                                    } else {
                                        append(text)
                                    }
                                    append(' ')
                                    withStyle(
                                        SpanStyle(
                                            color = ayahMarkerColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ) {
                                        append("﴿")
                                        append(ArabicNumerals.toArabicIndic(ref.ayahNumber))
                                        append("﴾")
                                    }
                                }
                            }
                            Triple(surah, startsSurah, flow)
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 780.dp else 640.dp)
                            .weight(1f)
                            .padding(horizontal = bodyHorizontalPad)
                    ) {
                        val availableWidthPx = constraints.maxWidth.coerceAtLeast(1)
                        val availableHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                        val sectionChromeHeightDp = remember(annotatedSections) {
                            var total = 0f
                            annotatedSections.forEachIndexed { idx, (surah, startsSurah, _) ->
                                if (idx > 0) total += 8f
                                if (startsSurah) {
                                    total += 44f // Surah header card
                                    if (surah.number != 1 && surah.number != 9) {
                                        total += 44f // Bismillah + divider + spacing
                                    }
                                }
                            }
                            total
                        }
                        val chromeHeightPx = with(density) { sectionChromeHeightDp.dp.toPx() }
                        val textBudgetHeightPx = (availableHeightPx - chromeHeightPx).coerceAtLeast(availableHeightPx * 0.45f)
                        val scaledDensity = (density.density * density.fontScale).coerceAtLeast(0.5f)
                        val effectiveUserFont = if (isLandscape) (fontSize + 1.5f).coerceAtMost(26f) else fontSize

                        val measurementTexts: List<AnnotatedString> = remember(annotatedSections) {
                            annotatedSections.map { it.third }
                        }

                        val fitResult = remember(
                            page.pageNumber,
                            availableWidthPx,
                            textBudgetHeightPx.roundToInt(),
                            effectiveUserFont,
                            scaledDensity,
                            measurementTexts
                        ) {
                            MushafPageFitLogic.solvePageFit(
                                availableHeightPx = textBudgetHeightPx,
                                userFontSizeSp = effectiveUserFont,
                                scaledDensity = scaledDensity
                            ) { candidateSp, candidateLineHeightSp ->
                                val style = TextStyle(
                                    fontFamily = QuranFontFamily,
                                    fontSize = candidateSp.sp,
                                    lineHeight = candidateLineHeightSp.sp,
                                    textAlign = TextAlign.Justify,
                                    textDirection = TextDirection.Rtl
                                )
                                var totalLines = 0
                                var totalHeight = 0f
                                for (annotated in measurementTexts) {
                                    val result = textMeasurer.measure(
                                        text = annotated,
                                        style = style,
                                        constraints = Constraints(maxWidth = availableWidthPx)
                                    )
                                    totalLines += result.lineCount.coerceAtLeast(1)
                                    totalHeight += result.size.height.toFloat()
                                }
                                totalLines to totalHeight
                            }
                        }

                        val verticalArrangement = when {
                            hideTextForMemo -> Arrangement.Center
                            fitResult.shouldCenterVertically -> Arrangement.Center
                            annotatedSections.size > 1 -> Arrangement.SpaceBetween
                            else -> Arrangement.Top
                        }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = verticalArrangement
                        ) {
                            if (hideTextForMemo) {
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
                            } else {
                                val bismillahFontSp = (fitResult.fontSizeSp * 1.02f).coerceIn(16f, 28f)
                                val bismillahLineHeightSp = (bismillahFontSp * 1.45f)

                                annotatedSections.forEachIndexed { sectionIndex, (surah, startsSurah, annotatedFlow) ->
                                    if (sectionIndex > 0) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }

                                    if (startsSurah) {
                                        val surahAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan
                                        SakinahCard(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp)
                                                .testTag("mushaf_surah_header_${surah.number}"),
                                            showPattern = true,
                                            accentBorderColor = surahAccent.copy(alpha = 0.55f),
                                            patternColor = surahAccent,
                                            patternAlpha = if (tokens.isArtMode) 0.08f else 0.04f
                                        ) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = surah.name,
                                                    fontFamily = CairoFamily,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = surahAccent,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                                )
                                            }
                                        }

                                        // Surah 1 already includes Bismillah as ayah 1; Surah 9 (At-Tawbah) has none
                                        if (surah.number != 1 && surah.number != 9) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                                Text(
                                                    text = stringResource(R.string.quran_bismillah),
                                                    fontFamily = QuranFontFamily,
                                                    fontSize = bismillahFontSp.sp,
                                                    lineHeight = bismillahLineHeightSp.sp,
                                                    color = primaryBorderColor,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 1.dp)
                                                        .testTag("mushaf_bismillah_${surah.number}")
                                                )
                                            }
                                            SakinahSectionDivider(
                                                color = primaryBorderColor,
                                                height = 5.dp,
                                                alpha = 0.45f,
                                                modifier = Modifier.padding(horizontal = 36.dp)
                                            )
                                        }
                                    }

                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = annotatedFlow,
                                            style = TextStyle(
                                                fontFamily = QuranFontFamily,
                                                fontSize = fitResult.fontSizeSp.sp,
                                                lineHeight = fitResult.lineHeightSp.sp,
                                                color = tokens.textPrimary,
                                                textAlign = TextAlign.Justify,
                                                textDirection = TextDirection.Rtl
                                            ),
                                            modifier = Modifier.fillMaxWidth()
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

private fun buildAyahRefsForPage(context: Context, page: MushafPage): List<PageAyahRef> {
    val refs = mutableListOf<PageAyahRef>()
    var surahNum = page.startSurah
    var ayahNum = page.startAyah
    while (true) {
        refs.add(PageAyahRef(surahNum, ayahNum))
        if (surahNum == page.endSurah && ayahNum == page.endAyah) break
        val surah = QuranDataLoader.getSurah(context, surahNum) ?: break
        ayahNum++
        if (ayahNum > surah.ayahCount) {
            surahNum++
            if (surahNum > 114) break
            ayahNum = 1
        }
        if (refs.size > 300) break
    }
    return refs
}
