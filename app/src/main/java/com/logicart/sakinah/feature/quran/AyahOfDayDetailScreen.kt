package com.logicart.sakinah.feature.quran

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.LocalSakinahColors2
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.quran.AyahOfDayLoader
import com.logicart.sakinah.core.quran.ResolvedAyahOfDay
import com.logicart.sakinah.core.ui.SakinahCard
import com.logicart.sakinah.core.ui.SakinahSectionDivider
import com.logicart.sakinah.core.utils.ArabicNumerals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AyahOfDayDetailScreen(
    onBack: () -> Unit,
    onReadInMushaf: (surah: Int, ayah: Int) -> Unit,
    onShareAsImage: (surah: Int, ayah: Int) -> Unit
) {
    val colors = LocalSakinahColors2.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val currentLocale = configuration.locales[0] ?: Locale.getDefault()
    val isArabic = currentLocale.language.startsWith("ar", ignoreCase = true)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var resolved by remember { mutableStateOf<ResolvedAyahOfDay?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val day = LocalDate.now().dayOfYear
                AyahOfDayLoader.todayAyah(context, day)?.let { meta ->
                    AyahOfDayLoader.resolve(context, meta)
                }
            }.getOrNull()
        }
        resolved = loaded
        isLoading = false
    }

    val copiedMessage = stringResource(R.string.ayah_of_day_copied)
    val shareTitle = stringResource(R.string.ayah_of_day_share_title)
    val tafsirLabel = stringResource(R.string.ayah_of_day_tafsir_label)
    val tadabburLabel = stringResource(R.string.ayah_of_day_tadabbur_label)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.ayah_of_day_screen_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ayah_of_day_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = colors.textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.surface
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            val current = resolved
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.accentSecondary)
                    }
                }
                current != null -> {
                    val surahDisplay = if (isArabic) {
                        current.surahNameAr
                    } else {
                        current.surahNameLatin.ifBlank { current.surahNameAr }
                    }
                    val ayahNumDisplay = if (isArabic) {
                        ArabicNumerals.toArabicIndic(current.meta.ayah)
                    } else {
                        current.meta.ayah.toString()
                    }
                    val badgeText = stringResource(
                        R.string.ayah_of_day_surah_ayah_format,
                        surahDisplay,
                        ayahNumDisplay
                    )
                    val tadabburText = if (isArabic) {
                        current.meta.tadabburAr
                    } else {
                        current.meta.tadabburEn.ifBlank { current.meta.tadabburAr }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .testTag("ayah_of_day_detail_list"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // 1) HEADER CARD
                        item {
                            SakinahCard(
                                showPattern = true,
                                patternColor = colors.accentSecondary,
                                patternAlpha = if (colors.isArtMode) 0.085f else 0.045f,
                                accentBorderColor = colors.accentSecondary.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ayah_of_day_header_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.accentSecondary.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.accentSecondary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = current.ayahText,
                                            fontFamily = QuranFontFamily,
                                            fontSize = 24.sp,
                                            lineHeight = 44.sp,
                                            color = colors.textPrimary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("ayah_of_day_full_text")
                                        )
                                    }

                                    if (!isArabic && current.translationEn.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Text(
                                            text = current.translationEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontStyle = FontStyle.Italic,
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))
                                    SakinahSectionDivider(
                                        color = colors.accentSecondary,
                                        height = 10.dp,
                                        alpha = 0.45f,
                                        modifier = Modifier.widthIn(max = 180.dp)
                                    )
                                }
                            }
                        }

                        // 2) TAFSIR SECTION
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = tafsirLabel,
                                    accentColor = colors.accentPrimary
                                )
                                SakinahCard(
                                    showPattern = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ayah_of_day_tafsir_card")
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = current.meta.tafsirAr,
                                            fontFamily = CairoFamily,
                                            fontSize = 17.sp,
                                            lineHeight = 30.sp,
                                            color = colors.textPrimary,
                                            textAlign = TextAlign.Justify,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 3) TADABBUR SECTION
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = tadabburLabel,
                                    accentColor = colors.accentGold
                                )
                                SakinahCard(
                                    showPattern = false,
                                    accentBorderColor = colors.accentGold.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ayah_of_day_tadabbur_card")
                                ) {
                                    val textDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                                    CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                                        Text(
                                            text = tadabburText,
                                            fontFamily = if (isArabic) CairoFamily else MaterialTheme.typography.bodyLarge.fontFamily,
                                            fontSize = 16.sp,
                                            lineHeight = 28.sp,
                                            color = colors.textPrimary,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 4) ACTIONS
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onReadInMushaf(current.meta.surah, current.meta.ayah) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentSecondary,
                                        contentColor = colors.background
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("ayah_of_day_read_mushaf_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = stringResource(R.string.ayah_of_day_read_in_mushaf),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onShareAsImage(current.meta.surah, current.meta.ayah) },
                                        border = BorderStroke(1.dp, colors.accentSecondary.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("ayah_of_day_share_image_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Image,
                                            contentDescription = null,
                                            tint = colors.accentSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = stringResource(R.string.ayah_of_day_share_image),
                                            color = colors.textPrimary,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val shareBody = buildString {
                                                append(current.ayahText)
                                                append("\n\n")
                                                append(badgeText)
                                                append("\n\n")
                                                append(tafsirLabel).append(":\n")
                                                append(current.meta.tafsirAr)
                                            }
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareBody)
                                            }
                                            context.startActivity(Intent.createChooser(intent, shareTitle))
                                        },
                                        border = BorderStroke(1.dp, colors.cardBorder),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("ayah_of_day_share_text_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            text = stringResource(R.string.ayah_of_day_share_text),
                                            color = colors.textPrimary,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val textToCopy = "${current.ayahText}\n$badgeText"
                                        clipboard.setPrimaryClip(ClipData.newPlainText(badgeText, textToCopy))
                                        scope.launch {
                                            snackbarHostState.showSnackbar(copiedMessage)
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .heightIn(min = 48.dp)
                                        .testTag("ayah_of_day_copy_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        tint = colors.accentSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = stringResource(R.string.ayah_of_day_copy_ayah),
                                        color = colors.accentSecondary,
                                        style = MaterialTheme.typography.labelLarge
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

@Composable
private fun SectionHeader(
    title: String,
    accentColor: androidx.compose.ui.graphics.Color
) {
    val colors = LocalSakinahColors2.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
        SakinahSectionDivider(
            color = accentColor,
            height = 8.dp,
            alpha = 0.5f,
            modifier = Modifier.widthIn(max = 120.dp)
        )
    }
}
