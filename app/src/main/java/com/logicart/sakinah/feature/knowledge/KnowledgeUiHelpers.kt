package com.logicart.sakinah.feature.knowledge

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.ArtMagenta
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.CreativeViolet
import com.logicart.sakinah.core.design.ErrorDark
import com.logicart.sakinah.core.design.LogicCyan
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahGold
import com.logicart.sakinah.core.design.SakinahLimeDark
import com.logicart.sakinah.core.design.SakinahOrange
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.SignalLime
import com.logicart.sakinah.core.design.TajawalFamily
import com.logicart.sakinah.core.knowledge.KnowledgeSearchItem
import com.logicart.sakinah.core.knowledge.TadabburBlock
import com.logicart.sakinah.core.knowledge.TahqiqVerdict
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.utils.ArabicNumerals

@Composable
fun knowledgeVerdictColor(verdict: TahqiqVerdict): Color {
    val tokens = SakinahThemeExt.tokens
    return when (verdict) {
        TahqiqVerdict.AUTHENTIC -> if (tokens.isArtMode) SignalLime else SakinahLimeDark
        TahqiqVerdict.FAMOUS -> SakinahOrange
        TahqiqVerdict.DISPUTED -> LogicCyan
        TahqiqVerdict.WEAK -> ErrorDark
        TahqiqVerdict.MIXED -> CreativeViolet
        TahqiqVerdict.FABRICATED -> ErrorDark
    }
}

@Composable
fun knowledgeVerdictLabel(verdict: TahqiqVerdict): String = when (verdict) {
    TahqiqVerdict.AUTHENTIC -> stringResource(R.string.verdict_authentic)
    TahqiqVerdict.FAMOUS -> stringResource(R.string.verdict_famous)
    TahqiqVerdict.DISPUTED -> stringResource(R.string.verdict_disputed)
    TahqiqVerdict.WEAK -> stringResource(R.string.verdict_weak)
    TahqiqVerdict.MIXED -> stringResource(R.string.verdict_mixed)
    TahqiqVerdict.FABRICATED -> stringResource(R.string.verdict_fabricated)
}

@Composable
fun VerdictBadge(
    verdict: TahqiqVerdict,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val tint = knowledgeVerdictColor(verdict)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f))
    ) {
        Text(
            text = knowledgeVerdictLabel(verdict),
            fontFamily = CairoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 11.sp else 12.sp,
            color = tint,
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 3.dp else 5.dp
            )
        )
    }
}

@Composable
fun KnowledgeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    tag: String,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = tokens.accentPrimary
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = stringResource(R.string.knowledge_clear_search),
                        tint = tokens.textSecondary
                    )
                }
            }
        },
        shape = RoundedCornerShape(tokens.cardCornerRadius),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = tokens.accentPrimary,
            unfocusedBorderColor = tokens.cardBorder,
            focusedContainerColor = tokens.surface,
            unfocusedContainerColor = tokens.surface,
            focusedTextColor = tokens.textPrimary,
            unfocusedTextColor = tokens.textPrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KnowledgeTagChips(
    tags: List<String>,
    modifier: Modifier = Modifier
) {
    if (tags.isEmpty()) return
    val tokens = SakinahThemeExt.tokens
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tags.forEach { tag ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tokens.accentViolet.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, tokens.accentViolet.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = tag,
                        fontFamily = TajawalFamily,
                        fontSize = 12.sp,
                        color = tokens.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun KnowledgeVerseCard(
    textAr: String,
    surahName: String?,
    surahNumber: Int?,
    ayahNumber: Int?,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    val goldAccent = SakinahGold
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        SakinahCard(
            modifier = modifier.fillMaxWidth(),
            accentBorderColor = goldAccent.copy(alpha = 0.5f),
            containerColor = goldAccent.copy(alpha = if (tokens.isArtMode) 0.10f else 0.08f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "﴿$textAr﴾",
                    fontFamily = QuranFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 36.sp,
                    color = tokens.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!surahName.isNullOrBlank() || (surahNumber != null && ayahNumber != null)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val refLabel = when {
                        !surahName.isNullOrBlank() && ayahNumber != null ->
                            "سورة $surahName · آية ${ArabicNumerals.toArabicIndic(ayahNumber)}"
                        surahNumber != null && ayahNumber != null ->
                            "سورة ${ArabicNumerals.toArabicIndic(surahNumber)} · آية ${ArabicNumerals.toArabicIndic(ayahNumber)}"
                        else -> surahName.orEmpty()
                    }
                    Text(
                        text = refLabel,
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = tokens.dailyNameAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun TadabburBlockRenderer(
    block: TadabburBlock,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        when (block.type.lowercase()) {
            "paragraph" -> {
                Text(
                    text = block.text,
                    fontFamily = TajawalFamily,
                    fontSize = 16.sp,
                    lineHeight = 28.sp,
                    color = tokens.textPrimary,
                    modifier = modifier.fillMaxWidth()
                )
            }
            "verse" -> {
                KnowledgeVerseCard(
                    textAr = block.text,
                    surahName = block.surahName,
                    surahNumber = block.surah,
                    ayahNumber = block.ayah,
                    modifier = modifier
                )
            }
            "hadith", "quote" -> {
                val isLiterary = block.style.equals("literary", ignoreCase = true)
                val headerAccent = if (isLiterary) tokens.accentGold else tokens.accentCyan
                SakinahCard(
                    modifier = modifier.fillMaxWidth(),
                    accentBorderColor = headerAccent.copy(alpha = 0.45f),
                    containerColor = headerAccent.copy(alpha = if (tokens.isArtMode) 0.08f else 0.06f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MenuBook,
                                contentDescription = null,
                                tint = headerAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = block.title
                                    ?: when {
                                        block.type.equals("hadith", true) -> "حديث شريف"
                                        isLiterary -> "قول أدبي"
                                        else -> "إشارة"
                                    },
                                fontFamily = CairoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = headerAccent,
                                modifier = Modifier.weight(1f)
                            )
                            if (isLiterary) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = headerAccent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = androidx.compose.ui.res.stringResource(
                                            com.logicart.sakinah.R.string.knowledge_tag_literary
                                        ),
                                        fontFamily = CairoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = headerAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = block.text,
                            fontFamily = TajawalFamily,
                            fontSize = 15.sp,
                            lineHeight = 26.sp,
                            color = tokens.textPrimary
                        )
                        if (!block.source.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = block.source,
                                fontFamily = TajawalFamily,
                                fontSize = 12.sp,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }
            "bullets" -> {
                Column(
                    modifier = modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    block.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "•",
                                fontFamily = CairoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = tokens.accentPrimary,
                                modifier = Modifier.padding(top = 1.dp, end = 8.dp)
                            )
                            Text(
                                text = item,
                                fontFamily = TajawalFamily,
                                fontSize = 15.sp,
                                lineHeight = 25.sp,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            "numbered" -> {
                Column(
                    modifier = modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    block.items.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tokens.accentPrimary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = ArabicNumerals.toArabicIndic(index + 1),
                                    fontFamily = CairoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = tokens.accentPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = item,
                                fontFamily = TajawalFamily,
                                fontSize = 15.sp,
                                lineHeight = 25.sp,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            "callout" -> {
                val (calloutColor, calloutIcon) = when (block.calloutType?.lowercase()) {
                    "lesson" -> (if (tokens.isArtMode) SignalLime else SakinahLimeDark) to Icons.Outlined.Verified
                    "warning" -> SakinahOrange to Icons.Outlined.WarningAmber
                    "nudge" -> ArtMagenta to Icons.Outlined.Lightbulb
                    else -> LogicCyan to Icons.Outlined.Info
                }
                SakinahCard(
                    modifier = modifier.fillMaxWidth(),
                    accentBorderColor = calloutColor.copy(alpha = 0.6f),
                    containerColor = calloutColor.copy(alpha = if (tokens.isArtMode) 0.12f else 0.08f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (!block.title.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = calloutIcon,
                                    contentDescription = null,
                                    tint = calloutColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = block.title,
                                    fontFamily = CairoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = calloutColor
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        if (block.text.isNotBlank()) {
                            Text(
                                text = block.text,
                                fontFamily = TajawalFamily,
                                fontSize = 15.sp,
                                lineHeight = 25.sp,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
            }
            "subsection" -> {
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!block.title.isNullOrBlank()) {
                        Text(
                            text = block.title,
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = tokens.accentViolet
                        )
                    }
                    if (block.text.isNotBlank()) {
                        Text(
                            text = block.text,
                            fontFamily = TajawalFamily,
                            fontSize = 15.sp,
                            lineHeight = 26.sp,
                            color = tokens.textPrimary
                        )
                    }
                    block.blocks.forEach { child ->
                        TadabburBlockRenderer(block = child)
                    }
                }
            }
            "dua" -> {
                KnowledgeDuaCard(
                    title = block.title ?: stringResource(R.string.tadabbur_closing_dua),
                    duaText = block.text,
                    modifier = modifier
                )
            }
            else -> {
                if (block.text.isNotBlank()) {
                    Text(
                        text = block.text,
                        fontFamily = TajawalFamily,
                        fontSize = 15.sp,
                        lineHeight = 26.sp,
                        color = tokens.textPrimary,
                        modifier = modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun KnowledgeDuaCard(
    title: String,
    duaText: String,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        SakinahCard(
            modifier = modifier.fillMaxWidth(),
            showPattern = true,
            accentBorderColor = tokens.accentViolet.copy(alpha = 0.55f),
            containerColor = tokens.accentViolet.copy(alpha = if (tokens.isArtMode) 0.14f else 0.08f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = title,
                    fontFamily = CairoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = tokens.accentViolet
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = duaText,
                    fontFamily = TajawalFamily,
                    fontSize = 16.sp,
                    lineHeight = 28.sp,
                    color = tokens.textPrimary
                )
            }
        }
    }
}

@Composable
fun KnowledgeMissingCard(
    message: String = stringResource(R.string.knowledge_not_found),
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        SakinahCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            )
        }
    }
}

@Composable
fun KnowledgeGroupHeader(
    title: String,
    accent: Color = SakinahThemeExt.tokens.accentPrimary,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = title,
            fontFamily = CairoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = accent,
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 2.dp)
        )
    }
}

@Composable
fun KnowledgeSourcesCard(
    sources: List<String>,
    labelRes: Int = R.string.knowledge_sources_label,
    modifier: Modifier = Modifier
) {
    if (sources.isEmpty()) return
    val tokens = SakinahThemeExt.tokens
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        SakinahCard(
            modifier = modifier.fillMaxWidth(),
            accentBorderColor = tokens.cardBorder
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(labelRes),
                    fontFamily = CairoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = tokens.textSecondary
                )
                sources.forEachIndexed { idx, source ->
                    Text(
                        text = "${ArabicNumerals.toArabicIndic(idx + 1)}. $source",
                        fontFamily = TajawalFamily,
                        fontSize = 13.sp,
                        lineHeight = 21.sp,
                        color = tokens.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun RelatedKnowledgeSection(
    items: List<KnowledgeSearchItem>,
    onOpenItem: (KnowledgeSearchItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val tokens = SakinahThemeExt.tokens
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.knowledge_related_title),
                fontFamily = CairoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = tokens.accentPrimary
            )
            items.forEach { item ->
                val (icon, tint, typeLabel, title) = when (item) {
                    is KnowledgeSearchItem.TadabburMatch -> RelatedTuple(
                        Icons.Outlined.MenuBook,
                        tokens.accentGold,
                        stringResource(R.string.knowledge_group_tadabbur),
                        item.entry.title
                    )
                    is KnowledgeSearchItem.TahqiqMatch -> RelatedTuple(
                        Icons.Outlined.FactCheck,
                        tokens.accentCyan,
                        stringResource(R.string.knowledge_group_tahqiq),
                        item.entry.title
                    )
                    is KnowledgeSearchItem.SukunMatch -> RelatedTuple(
                        Icons.Outlined.SelfImprovement,
                        tokens.accentLime,
                        stringResource(R.string.knowledge_group_sukun),
                        item.entry.titleAr
                    )
                    is KnowledgeSearchItem.JourneyMatch -> RelatedTuple(
                        Icons.Outlined.Explore,
                        tokens.accentViolet,
                        stringResource(R.string.knowledge_group_journey),
                        item.entry.title
                    )
                    is KnowledgeSearchItem.WaqfaMatch -> RelatedTuple(
                        Icons.Outlined.PauseCircle,
                        tokens.accentMagenta,
                        stringResource(R.string.knowledge_group_waqfa),
                        item.entry.shortTextAr
                    )
                }
                SakinahCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorderColor = tint.copy(alpha = 0.4f),
                    onClick = { onOpenItem(item) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SakinahIconBadge(icon = icon, tint = tint, size = 40.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = typeLabel,
                                fontFamily = CairoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = tint
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = title,
                                fontFamily = CairoFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = tokens.textPrimary,
                                maxLines = 2
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = tokens.textSecondary
                        )
                    }
                }
            }
        }
    }
}

private data class RelatedTuple(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color,
    val label: String,
    val title: String
)
