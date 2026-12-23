package com.logicart.sakinah.feature.quran

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.quran.MushafPage
import com.logicart.sakinah.core.quran.PageAyahRef
import com.logicart.sakinah.core.quran.QuranDataLoader
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahPatternBackground
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.utils.ArabicNumerals

@Composable
fun MushafPageView(
    page: MushafPage,
    fontSize: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = SakinahThemeExt.tokens

    val pageSections = remember(page.pageNumber) {
        val refs = buildAyahRefsForPage(context, page)
        val grouped = refs.groupBy { it.surahNumber }
        grouped.mapNotNull { (surahNumber, surahRefs) ->
            val surah = QuranDataLoader.getSurah(context, surahNumber) ?: return@mapNotNull null
            Triple(surah, surahRefs, surahRefs.first().ayahNumber == 1)
        }
    }

    SakinahPatternBackground(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background),
        tileSize = 76.dp,
        patternColor = if (tokens.isArtMode) tokens.accentGold else tokens.accentCyan,
        alpha = if (tokens.isArtMode) 0.04f else 0.025f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 88.dp)
                .testTag("mushaf_page_${page.pageNumber}"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            pageSections.forEachIndexed { sectionIndex, (surah, refs, startsSurah) ->
                if (sectionIndex > 0) {
                    Spacer(modifier = Modifier.height(20.dp))
                }

                if (startsSurah) {
                    val surahAccent = if (tokens.isArtMode) tokens.accentGold else tokens.accentWarm
                    SakinahCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("mushaf_surah_header_${surah.number}"),
                        showPattern = true,
                        accentBorderColor = surahAccent.copy(alpha = 0.45f),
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
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }

                    // Surah 1 already includes Bismillah as ayah 1; Surah 9 (At-Tawbah) has none
                    if (surah.number != 1 && surah.number != 9) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = stringResource(R.string.quran_bismillah),
                                fontFamily = QuranFontFamily,
                                fontSize = (fontSize * 1.1f).coerceAtMost(38f).sp,
                                lineHeight = (fontSize * 1.85f).sp,
                                color = tokens.accentGold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("mushaf_bismillah_${surah.number}")
                            )
                        }
                        SakinahSectionDivider(
                            color = tokens.accentGold,
                            height = 10.dp,
                            alpha = 0.55f,
                            modifier = Modifier.padding(horizontal = 32.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }

                val flowingText = remember(surah.number, refs) {
                    buildString {
                        refs.forEachIndexed { index, ref ->
                            val ayah = surah.ayahs.firstOrNull { it.number == ref.ayahNumber }
                            val text = ayah?.text ?: return@forEachIndexed
                            if (index > 0) append(' ')
                            append(text)
                            append(" ﴿")
                            append(ArabicNumerals.toArabicIndic(ref.ayahNumber))
                            append('﴾')
                        }
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = flowingText,
                        fontFamily = QuranFontFamily,
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 1.9f).sp,
                        color = tokens.textPrimary,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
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
        // Safety guard against malformed metadata ranges
        if (refs.size > 300) break
    }
    return refs
}
