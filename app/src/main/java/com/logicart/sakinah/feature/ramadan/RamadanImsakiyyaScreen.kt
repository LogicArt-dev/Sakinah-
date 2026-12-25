package com.logicart.sakinah.feature.ramadan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.core.utils.ArabicNumerals
import com.logicart.sakinah.core.utils.IslamicDateHelper
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ImsakiyyaTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamadanImsakiyyaScreen(
    onBack: () -> Unit,
    viewModel: RamadanImsakiyyaViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tokens = SakinahThemeExt.tokens
    val isArabic = isArabicLocale()
    val accent = tokens.accentGold
    val listState = rememberLazyListState()

    LaunchedEffect(state.days) {
        val todayIndex = state.days.indexOfFirst { it.isToday }
        if (todayIndex > 0) {
            listState.scrollToItem(todayIndex)
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.ramadan_imsakiyya_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ramadan_imsakiyya_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = tokens.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.background
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("ramadan_imsakiyya_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "header") {
                        val yearDisplay = if (isArabic) {
                            ArabicNumerals.toArabicIndic(state.ramadanYear)
                        } else {
                            state.ramadanYear.toString()
                        }
                        SakinahCard(
                            showPattern = true,
                            patternColor = accent,
                            patternAlpha = if (tokens.isArtMode) 0.09f else 0.045f,
                            accentBorderColor = accent.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SakinahIconBadge(
                                    icon = Icons.Outlined.NightsStay,
                                    tint = accent,
                                    size = 46.dp,
                                    iconSize = 24.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.ramadan_imsakiyya_year_header, yearDisplay),
                                        fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.titleMedium.fontFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = "${state.locationName} • ${
                                            stringResource(
                                                R.string.ramadan_imsakiyya_imsak_note,
                                                state.imsakMinutesBefore
                                            )
                                        }",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    items(state.days, key = { it.dayNumber }) { row ->
                        ImsakiyyaDayCard(
                            row = row,
                            isArabic = isArabic,
                            modifier = Modifier.testTag("imsakiyya_day_${row.dayNumber}")
                        )
                    }

                    item(key = "bottom_space") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ImsakiyyaDayCard(
    row: ImsakiyyaDayRow,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    val accent = tokens.accentGold
    val dayDisplay = if (isArabic) {
        ArabicNumerals.toArabicIndic(row.dayNumber)
    } else {
        row.dayNumber.toString()
    }
    val weekday = IslamicDateHelper.weekdayLabel(row.gregorianDate.dayOfWeek, isArabic)
    val gregShort = IslamicDateHelper.formatGregorianShort(row.gregorianDate, isArabic)

    SakinahCard(
        accentBorderColor = if (row.isToday) accent else tokens.cardBorder,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (row.isToday) {
                        Modifier.background(accent.copy(alpha = if (tokens.isArtMode) 0.12f else 0.08f))
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ramadan_day_label, dayDisplay),
                    fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.titleSmall.fontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (row.isToday) accent else tokens.textPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$weekday, $gregShort",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                if (row.isToday) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = stringResource(R.string.ramadan_imsakiyya_today),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = tokens.cardBorder.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ImsakiyyaTimeCell(
                    label = stringResource(R.string.ramadan_imsak_label),
                    time = row.imsak.format(ImsakiyyaTimeFormatter),
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                ImsakiyyaTimeCell(
                    label = stringResource(R.string.prayer_fajr),
                    time = row.fajr.format(ImsakiyyaTimeFormatter),
                    modifier = Modifier.weight(1f)
                )
                ImsakiyyaTimeCell(
                    label = stringResource(
                        if (IslamicDateHelper.isFriday(row.gregorianDate)) R.string.prayer_jumuah else R.string.prayer_dhuhr
                    ),
                    time = row.dhuhr.format(ImsakiyyaTimeFormatter),
                    modifier = Modifier.weight(1f)
                )
                ImsakiyyaTimeCell(
                    label = stringResource(R.string.prayer_asr),
                    time = row.asr.format(ImsakiyyaTimeFormatter),
                    modifier = Modifier.weight(1f)
                )
                ImsakiyyaTimeCell(
                    label = stringResource(R.string.ramadan_iftar_label),
                    time = row.maghrib.format(ImsakiyyaTimeFormatter),
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                ImsakiyyaTimeCell(
                    label = stringResource(R.string.prayer_isha),
                    time = row.isha.format(ImsakiyyaTimeFormatter),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ImsakiyyaTimeCell(
    label: String,
    time: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tokens = SakinahThemeExt.tokens
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) tokens.accentGold else tokens.textSecondary,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = time,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) tokens.accentGold else tokens.textPrimary,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
