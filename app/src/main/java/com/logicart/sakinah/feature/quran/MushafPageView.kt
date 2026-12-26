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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.quran.JuzData
import com.logicart.sakinah.core.quran.MushafPage
import com.logicart.sakinah.core.quran.PageAyahRef
import com.logicart.sakinah.core.quran.PageJuzInfo
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.core.utils.ArabicNumerals
import kotlin.math.cos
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
    onRevealPageText: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens
    val isArabic = isArabicLocale()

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

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = 8.dp,
                end = 8.dp,
                top = 6.dp,
                bottom = if (isFullscreen) 10.dp else 74.dp
            )
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.background)
    ) {
        val isLandscape = maxWidth > maxHeight
        val effectiveFontSize = if (isLandscape) (fontSize + 2f).coerceAtMost(42f) else fontSize
        val frameHorizontalPad = if (isLandscape) 28.dp else 20.dp
        val frameVerticalPad = if (isCompactChrome || isLandscape) 12.dp else 18.dp
        SakinahPatternBackground(
            modifier = Modifier.fillMaxSize(),
            tileSize = 72.dp,
            patternColor = primaryBorderColor,
            alpha = if (tokens.isArtMode) 0.04f else 0.03f
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Ornamental Sakinah Double Frame + Corner Arabesque Ornaments
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val outerInset = 5.dp.toPx()
                    val innerInset = 11.dp.toPx()
                    val outerRadius = 14.dp.toPx()
                    val innerRadius = 10.dp.toPx()

                    drawRoundRect(
                        color = primaryBorderColor.copy(alpha = if (tokens.isArtMode) 0.72f else 0.65f),
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
                        cornerRadius = CornerRadius(outerRadius, outerRadius),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = secondaryBorderColor.copy(alpha = if (tokens.isArtMode) 0.48f else 0.42f),
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                        cornerRadius = CornerRadius(innerRadius, innerRadius),
                        style = Stroke(width = 1.dp.toPx())
                    )

                    val ornamentSize = 24.dp.toPx()
                    val cornerOffset = innerInset + 10.dp.toPx()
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
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .testTag("mushaf_page_header_strip"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Start (RTL right): Surah name + number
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

                            // Center: Ornate Page Number Badge / Cartouche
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
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp)
                                )
                            }

                            // End (RTL left): Juz / Hizb / Rub'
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

                    Spacer(modifier = Modifier.height(6.dp))
                    SakinahSectionDivider(
                        color = primaryBorderColor,
                        height = 8.dp,
                        alpha = 0.55f,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // ═══ SCROLLABLE PAGE CONTENT AREA ═══
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = if (isLandscape) 780.dp else 640.dp)
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = if (isLandscape) 12.dp else 4.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        pageSections.forEachIndexed { sectionIndex, (surah, refs, startsSurah) ->
                            if (sectionIndex > 0) {
                                Spacer(modifier = Modifier.height(16.dp))
                            }

                            if (startsSurah) {
                                val surahAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan
                                SakinahCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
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
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = surahAccent,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 9.dp)
                                        )
                                    }
                                }

                                // Surah 1 already includes Bismillah as ayah 1; Surah 9 (At-Tawbah) has none
                                if (surah.number != 1 && surah.number != 9) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = stringResource(R.string.quran_bismillah),
                                            fontFamily = QuranFontFamily,
                                            fontSize = (fontSize * 1.05f).coerceAtMost(36f).sp,
                                            lineHeight = (fontSize * 1.85f).sp,
                                            color = primaryBorderColor,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp)
                                                .testTag("mushaf_bismillah_${surah.number}")
                                        )
                                    }
                                    SakinahSectionDivider(
                                        color = primaryBorderColor,
                                        height = 8.dp,
                                        alpha = 0.45f,
                                        modifier = Modifier.padding(horizontal = 36.dp, vertical = 2.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                            }

                            val annotatedFlow = remember(
                                surah.number,
                                refs,
                                ayahMarkerColor,
                                highlightedAyahKey,
                                tokens.accentMagenta
                            ) {
                                buildAnnotatedString {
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
                            }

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
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = annotatedFlow,
                                        fontFamily = QuranFontFamily,
                                        fontSize = effectiveFontSize.sp,
                                        lineHeight = (effectiveFontSize * 1.85f).sp,
                                        color = tokens.textPrimary,
                                        textAlign = TextAlign.Justify,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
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
