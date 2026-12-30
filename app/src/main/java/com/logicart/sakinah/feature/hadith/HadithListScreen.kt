package com.logicart.sakinah.feature.hadith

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.hadith.HadithLoader
import com.logicart.sakinah.core.packs.ui.rememberPackManager
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahIconBadge
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.ui.StaggeredFadeIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class HadithCounts(
    val nawawi: Int = 42,
    val qudsi: Int = 40,
    val riyad: Int = 1896,
    val bukhari: Int = 7580,
    val muslim: Int = 7360,
    val abudawud: Int = 5272,
    val tirmidhi: Int = 3924,
    val nasai: Int = 5679,
    val ibnmajah: Int = 4338
)

private data class HadithAvailability(
    val riyad: Boolean = false,
    val bukhari: Boolean = false,
    val muslim: Boolean = false,
    val sunan: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithListScreen(
    onBack: () -> Unit,
    onOpenNawawi: () -> Unit,
    onOpenQudsi: () -> Unit,
    onOpenRiyad: () -> Unit,
    onOpenBukhari: () -> Unit = {},
    onOpenMuslim: () -> Unit = {},
    onOpenAbuDawud: () -> Unit = {},
    onOpenTirmidhi: () -> Unit = {},
    onOpenNasai: () -> Unit = {},
    onOpenIbnMajah: () -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = LocalSakinahColors2.current
    val packManager = rememberPackManager()
    val packTick = packManager?.packChangedTick?.collectAsState()?.value ?: 0L

    val availability by produceState(
        initialValue = HadithAvailability(),
        key1 = context,
        key2 = packTick
    ) {
        value = withContext(Dispatchers.IO) {
            HadithAvailability(
                riyad = HadithLoader.isSourceAvailable(context, "riyad"),
                bukhari = HadithLoader.isSourceAvailable(context, "bukhari"),
                muslim = HadithLoader.isSourceAvailable(context, "muslim"),
                sunan = HadithLoader.isSourceAvailable(context, "abudawud")
            )
        }
    }

    val counts by produceState(initialValue = HadithCounts(), key1 = context, key2 = packTick) {
        value = withContext(Dispatchers.IO) {
            HadithCounts(
                nawawi = HadithLoader.loadNawawi(context).size,
                qudsi = HadithLoader.loadQudsi(context).size,
                riyad = HadithLoader.loadRiyad(context)?.hadiths?.size ?: 1896,
                bukhari = HadithLoader.loadBukhari(context)?.hadiths?.size ?: 7580,
                muslim = HadithLoader.loadMuslim(context)?.hadiths?.size ?: 7360,
                abudawud = HadithLoader.loadAbuDawud(context)?.hadiths?.size ?: 5272,
                tirmidhi = HadithLoader.loadTirmidhi(context)?.hadiths?.size ?: 3924,
                nasai = HadithLoader.loadNasai(context)?.hadiths?.size ?: 5679,
                ibnmajah = HadithLoader.loadIbnMajah(context)?.hadiths?.size ?: 4338
            )
        }
    }

    Scaffold(
        containerColor = tokens.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.hadith_title),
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
                        modifier = Modifier.testTag("hadith_list_back_button")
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .testTag("hadith_list_column"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "collections_header") {
                    Column(modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)) {
                        Text(
                            text = stringResource(R.string.hadith_collections_header),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SakinahSectionDivider(color = tokens.accentGold, alpha = 0.5f)
                    }
                }

                // CARD 1: 40 Nawawi
                item(key = "nawawi_card") {
                    StaggeredFadeIn(index = 0) {
                        CollectionCard(
                            title = stringResource(R.string.hadith_nawawi_title),
                            subtitle = stringResource(R.string.hadith_nawawi_subtitle),
                            countText = counts.nawawi.toString(),
                            icon = Icons.Outlined.FormatQuote,
                            accent = tokens.accentMagenta,
                            featured = false,
                            badgeSize = 52.dp,
                            onClick = onOpenNawawi,
                            testTag = "hadith_nawawi_card"
                        )
                    }
                }

                // CARD 2: 40 Qudsi
                item(key = "qudsi_card") {
                    StaggeredFadeIn(index = 1) {
                        CollectionCard(
                            title = stringResource(R.string.hadith_qudsi_title),
                            subtitle = stringResource(R.string.hadith_qudsi_subtitle),
                            countText = counts.qudsi.toString(),
                            icon = Icons.Outlined.AutoAwesome,
                            accent = tokens.accentCyan,
                            featured = false,
                            badgeSize = 52.dp,
                            onClick = onOpenQudsi,
                            testTag = "hadith_qudsi_card"
                        )
                    }
                }

                // CARD 3: Riyad as-Salihin (FEATURED)
                item(key = "riyad_card") {
                    StaggeredFadeIn(index = 2) {
                        CollectionCard(
                            title = stringResource(R.string.hadith_riyad_title),
                            subtitle = stringResource(R.string.hadith_riyad_subtitle),
                            countText = String.format("%,d", counts.riyad),
                            needsDownload = !availability.riyad,
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            accent = tokens.accentGold,
                            featured = true,
                            badgeSize = 62.dp,
                            onClick = onOpenRiyad,
                            testTag = "hadith_riyad_card"
                        )
                    }
                }

                // CARD 4: Sahih al-Bukhari
                item(key = "bukhari_card") {
                    StaggeredFadeIn(index = 3) {
                        CollectionCard(
                            title = stringResource(R.string.hadith_bukhari_title),
                            subtitle = stringResource(R.string.hadith_bukhari_subtitle),
                            countText = String.format("%,d", counts.bukhari),
                            needsDownload = !availability.bukhari,
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            accent = tokens.accentLime,
                            featured = false,
                            badgeSize = 54.dp,
                            onClick = onOpenBukhari,
                            testTag = "hadith_bukhari_card"
                        )
                    }
                }

                // CARD 5: Sahih Muslim
                item(key = "muslim_card") {
                    StaggeredFadeIn(index = 4) {
                        CollectionCard(
                            title = stringResource(R.string.hadith_muslim_title),
                            subtitle = stringResource(R.string.hadith_muslim_subtitle),
                            countText = String.format("%,d", counts.muslim),
                            needsDownload = !availability.muslim,
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            accent = tokens.accentViolet,
                            featured = false,
                            badgeSize = 54.dp,
                            onClick = onOpenMuslim,
                            testTag = "hadith_muslim_card"
                        )
                    }
                }

                // CARD 6: Sunan Abi Dawud
                item(key = "abudawud_card") {
                    StaggeredFadeIn(index = 5) {
                        CollectionCard(
                            title = stringResource(R.string.hadith_abudawud_title),
                            subtitle = stringResource(R.string.hadith_abudawud_subtitle),
                            countText = String.format("%,d", counts.abudawud),
                            gradedBadgeText = stringResource(R.string.hadith_sunan_graded_badge),
                            needsDownload = !availability.sunan,
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            accent = tokens.accentCyan,
                            featured = false,
                            badgeSize = 54.dp,
                            onClick = onOpenAbuDawud,
                            testTag = "hadith_abudawud_card"
                        )
                    }
                }

                // CARD 7: Jami' at-Tirmidhi
                item(key = "tirmidhi_card") {
                    StaggeredFadeIn(index = 6) {
                        CollectionCard(
                            title = stringResource(R.string.hadith_tirmidhi_title),
                            subtitle = stringResource(R.string.hadith_tirmidhi_subtitle),
                            countText = String.format("%,d", counts.tirmidhi),
                            gradedBadgeText = stringResource(R.string.hadith_sunan_graded_badge),
                            needsDownload = !availability.sunan,
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            accent = tokens.accentWarm,
                            featured = false,
                            badgeSize = 54.dp,
                            onClick = onOpenTirmidhi,
                            testTag = "hadith_tirmidhi_card"
                        )
                    }
                }

                // CARD 8: Sunan an-Nasa'i
                item(key = "nasai_card") {
                    StaggeredFadeIn(index = 7) {
                        CollectionCard(
                            title = stringResource(R.string.hadith_nasai_title),
                            subtitle = stringResource(R.string.hadith_nasai_subtitle),
                            countText = String.format("%,d", counts.nasai),
                            gradedBadgeText = stringResource(R.string.hadith_sunan_graded_badge),
                            needsDownload = !availability.sunan,
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            accent = tokens.accentMagenta,
                            featured = false,
                            badgeSize = 54.dp,
                            onClick = onOpenNasai,
                            testTag = "hadith_nasai_card"
                        )
                    }
                }

                // CARD 9: Sunan Ibn Majah
                item(key = "ibnmajah_card") {
                    StaggeredFadeIn(index = 8) {
                        CollectionCard(
                            title = stringResource(R.string.hadith_ibnmajah_title),
                            subtitle = stringResource(R.string.hadith_ibnmajah_subtitle),
                            countText = String.format("%,d", counts.ibnmajah),
                            gradedBadgeText = stringResource(R.string.hadith_sunan_graded_badge),
                            needsDownload = !availability.sunan,
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            accent = tokens.accentGold,
                            featured = false,
                            badgeSize = 54.dp,
                            onClick = onOpenIbnMajah,
                            testTag = "hadith_ibnmajah_card"
                        )
                    }
                }

                item(key = "bottom_space") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CollectionCard(
    title: String,
    subtitle: String,
    countText: String,
    gradedBadgeText: String? = null,
    needsDownload: Boolean = false,
    icon: ImageVector,
    accent: Color,
    featured: Boolean,
    badgeSize: Dp,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = LocalSakinahColors2.current
    SakinahCard(
        showPattern = true,
        patternColor = accent,
        patternAlpha = when {
            featured && tokens.isArtMode -> 0.11f
            featured -> 0.055f
            tokens.isArtMode -> 0.07f
            else -> 0.035f
        },
        accentBorderColor = accent.copy(alpha = if (featured) 0.7f else 0.4f),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 18.dp,
                    vertical = if (featured) 24.dp else 18.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SakinahIconBadge(
                icon = icon,
                tint = accent,
                size = badgeSize,
                iconSize = badgeSize * 0.48f
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = if (featured) {
                        MaterialTheme.typography.titleLarge
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    fontWeight = FontWeight.Bold,
                    color = tokens.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = countText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    if (!gradedBadgeText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.accentSuccess.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = gradedBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentSuccess,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (needsDownload) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.accentWarm.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = stringResource(R.string.pack_badge_needs_download),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentWarm,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = accent.copy(alpha = 0.85f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
