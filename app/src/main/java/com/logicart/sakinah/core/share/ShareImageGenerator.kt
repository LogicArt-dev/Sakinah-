package com.logicart.sakinah.core.share

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.logicart.sakinah.core.design.ArtMagenta
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.CreativeViolet
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.PureWhite
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.utils.ArabicNumerals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

private const val CARD_PX = 1080
private const val CACHE_MAX_AGE_MS = 3_600_000L

/**
 * Branded 1080×1080 dark Art-theme share card for a Quran ayah.
 * Always rendered with dark brand tokens from Color.kt for visual consistency.
 */
@Composable
fun ShareCard(
    ayahText: String,
    surahNameAr: String,
    ayahNumber: Int,
    modifier: Modifier = Modifier
) {
    // Dynamic auto-fit so long ayahs (including 2:282) never clip or truncate
    val fontSize = when {
        ayahText.length > 1000 -> 20.sp
        ayahText.length > 750 -> 23.sp
        ayahText.length > 600 -> 27.sp
        ayahText.length > 400 -> 32.sp
        ayahText.length > 250 -> 38.sp
        ayahText.length > 150 -> 44.sp
        else -> 52.sp
    }

    Box(
        modifier = modifier
            .requiredSize(CARD_PX.dp)
            .background(LogicBlack)
    ) {
        // Top ArtMagenta-Violet gradient accent line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(ArtMagenta, CreativeViolet, ArtMagenta)
                    )
                )
        )

        // Subtle decorative corner marks (top-right and bottom-left)
        Canvas(
            modifier = Modifier
                .size(88.dp)
                .align(Alignment.TopEnd)
                .padding(24.dp)
        ) {
            val w = size.width
            val h = size.height
            drawLine(
                color = ArtMagenta.copy(alpha = 0.4f),
                start = Offset(w, 0f),
                end = Offset(w, h * 0.65f),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = ArtMagenta.copy(alpha = 0.4f),
                start = Offset(w, 0f),
                end = Offset(w * 0.35f, 0f),
                strokeWidth = 2.dp.toPx()
            )
        }
        Canvas(
            modifier = Modifier
                .size(88.dp)
                .align(Alignment.BottomStart)
                .padding(24.dp)
        ) {
            val w = size.width
            val h = size.height
            drawLine(
                color = CreativeViolet.copy(alpha = 0.45f),
                start = Offset(0f, h),
                end = Offset(0f, h * 0.35f),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = CreativeViolet.copy(alpha = 0.45f),
                start = Offset(0f, h),
                end = Offset(w * 0.65f, h),
                strokeWidth = 2.dp.toPx()
            )
        }

        // Top emblem
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "سَكينة",
                    fontFamily = QuranFontFamily,
                    fontSize = 36.sp,
                    color = ArtMagenta.copy(alpha = 0.92f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(2.dp)
                    .background(ArtMagenta.copy(alpha = 0.6f))
            )
        }

        // Center: Ayah text (never truncated)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 84.dp, vertical = 190.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = ayahText,
                    fontFamily = QuranFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = fontSize,
                    lineHeight = (fontSize.value * 1.9f).sp,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom: Surah info + branding
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 80.dp, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = surahNameAr,
                    fontFamily = QuranFontFamily,
                    fontSize = 34.sp,
                    color = ArtMagenta
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "\uFD3E${ArabicNumerals.toArabicIndic(ayahNumber)}\uFD3F",
                    fontFamily = QuranFontFamily,
                    fontSize = 26.sp,
                    color = PureWhite.copy(alpha = 0.85f)
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(1.dp)
                    .background(PureWhite.copy(alpha = 0.16f))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "سَكينة",
                    color = PureWhite.copy(alpha = 0.72f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = " · ",
                    color = PureWhite.copy(alpha = 0.4f),
                    fontSize = 18.sp
                )
                Text(
                    text = "LogicArt",
                    color = ArtMagenta.copy(alpha = 0.88f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Off-screen renderer that measures ShareCard at exactly 1080×1080px
 * (Density 1f, fontScale 1f) and captures it via Compose GraphicsLayer.
 */
@Composable
fun ShareCardCaptureHost(
    ayahText: String,
    surahNameAr: String,
    ayahNumber: Int,
    onCapture: (Bitmap) -> Unit,
    onCaptureError: (String) -> Unit,
    captureKey: Any = "default"
) {
    OffscreenSquareCaptureHost(
        captureKey = captureKey,
        onCapture = onCapture,
        onCaptureError = onCaptureError
    ) {
        ShareCard(
            ayahText = ayahText,
            surahNameAr = surahNameAr,
            ayahNumber = ayahNumber
        )
    }
}

/**
 * Branded 1080×1080 dark Art-theme share card for Hadith, Dhikr, and general Islamic quotes.
 */
@Composable
fun GenericShareCard(
    mainText: String,
    subtitleText: String,
    badgeText: String = "",
    modifier: Modifier = Modifier
) {
    val fontSize = when {
        mainText.length > 1400 -> 17.sp
        mainText.length > 1000 -> 20.sp
        mainText.length > 750 -> 23.sp
        mainText.length > 550 -> 26.sp
        mainText.length > 350 -> 30.sp
        mainText.length > 200 -> 36.sp
        mainText.length > 100 -> 42.sp
        else -> 48.sp
    }

    Box(
        modifier = modifier
            .requiredSize(CARD_PX.dp)
            .background(LogicBlack)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(ArtMagenta, CreativeViolet, ArtMagenta)
                    )
                )
        )

        Canvas(
            modifier = Modifier
                .size(88.dp)
                .align(Alignment.TopEnd)
                .padding(24.dp)
        ) {
            val w = size.width
            val h = size.height
            drawLine(
                color = ArtMagenta.copy(alpha = 0.4f),
                start = Offset(w, 0f),
                end = Offset(w, h * 0.65f),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = ArtMagenta.copy(alpha = 0.4f),
                start = Offset(w, 0f),
                end = Offset(w * 0.35f, 0f),
                strokeWidth = 2.dp.toPx()
            )
        }
        Canvas(
            modifier = Modifier
                .size(88.dp)
                .align(Alignment.BottomStart)
                .padding(24.dp)
        ) {
            val w = size.width
            val h = size.height
            drawLine(
                color = CreativeViolet.copy(alpha = 0.45f),
                start = Offset(0f, h),
                end = Offset(0f, h * 0.35f),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = CreativeViolet.copy(alpha = 0.45f),
                start = Offset(0f, h),
                end = Offset(w * 0.65f, h),
                strokeWidth = 2.dp.toPx()
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = "سَكينة",
                    fontFamily = CairoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp,
                    color = ArtMagenta.copy(alpha = 0.92f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(2.dp)
                    .background(ArtMagenta.copy(alpha = 0.6f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 80.dp, vertical = 185.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = mainText,
                    fontFamily = CairoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = fontSize,
                    lineHeight = (fontSize.value * 1.65f).sp,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 72.dp, vertical = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                if (subtitleText.isNotBlank()) {
                    Text(
                        text = subtitleText,
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = ArtMagenta,
                        textAlign = TextAlign.Center
                    )
                }
                if (badgeText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = badgeText,
                        fontFamily = CairoFamily,
                        fontSize = 20.sp,
                        color = PureWhite.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(1.dp)
                    .background(PureWhite.copy(alpha = 0.16f))
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "سَكينة",
                    color = PureWhite.copy(alpha = 0.72f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = " · ",
                    color = PureWhite.copy(alpha = 0.4f),
                    fontSize = 18.sp
                )
                Text(
                    text = "LogicArt",
                    color = ArtMagenta.copy(alpha = 0.88f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun GenericShareCardCaptureHost(
    mainText: String,
    subtitleText: String,
    badgeText: String = "",
    onCapture: (Bitmap) -> Unit,
    onCaptureError: (String) -> Unit,
    captureKey: Any = "generic"
) {
    OffscreenSquareCaptureHost(
        captureKey = captureKey,
        onCapture = onCapture,
        onCaptureError = onCaptureError
    ) {
        GenericShareCard(
            mainText = mainText,
            subtitleText = subtitleText,
            badgeText = badgeText
        )
    }
}

/**
 * Reusable off-screen 1080×1080 capture host (Density 1f, fontScale 1f) backed by GraphicsLayer.
 */
@Composable
fun OffscreenSquareCaptureHost(
    captureKey: Any = "default",
    onCapture: (Bitmap) -> Unit,
    onCaptureError: (String) -> Unit,
    content: @Composable () -> Unit
) {
    val graphicsLayer = rememberGraphicsLayer()

    // Force 1f density and fontScale so 1080.dp renders at exact 1080×1080 pixels
    CompositionLocalProvider(
        LocalDensity provides Density(density = 1f, fontScale = 1f)
    ) {
        Box(
            modifier = Modifier
                .alpha(0f)
                .layout { measurable, _ ->
                    val fixedConstraints = Constraints.fixed(CARD_PX, CARD_PX)
                    val placeable = measurable.measure(fixedConstraints)
                    // Report 0×0 to parent so visible UI layout is unaffected,
                    // while placing child fully laid out off-screen for GraphicsLayer capture
                    layout(0, 0) {
                        placeable.place(-CARD_PX - 100, -CARD_PX - 100)
                    }
                }
                .drawWithContent {
                    graphicsLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(graphicsLayer)
                }
        ) {
            content()
        }
    }

    LaunchedEffect(captureKey) {
        // Wait for layout & initial draw frame to settle before reading GraphicsLayer
        withFrameNanos { }
        delay(80)
        var captured: Bitmap? = null
        var lastError: Exception? = null
        repeat(4) { attempt ->
            try {
                if (graphicsLayer.size.width > 0 && graphicsLayer.size.height > 0) {
                    captured = graphicsLayer.toImageBitmap().asAndroidBitmap()
                    return@repeat
                }
            } catch (e: Exception) {
                lastError = e
                Timber.w(e, "Share card capture attempt %d failed", attempt + 1)
            }
            withFrameNanos { }
            delay(80)
        }
        val result = captured
        if (result != null) {
            onCapture(result)
        } else {
            val msg = lastError?.message ?: "Capture timed out"
            Timber.e(lastError, "Failed to capture share card")
            onCaptureError(msg)
        }
    }
}

/**
 * Saves bitmap to cache/share_images/ as PNG (pruning files > 1h old)
 * and returns a FileProvider content URI.
 */
suspend fun saveShareBitmapToCache(
    context: Context,
    bitmap: Bitmap,
    surahNumber: Int,
    ayahNumber: Int
): Uri? = saveShareBitmapToCache(context, bitmap, "ayah_${surahNumber}_${ayahNumber}")

suspend fun saveShareBitmapToCache(
    context: Context,
    bitmap: Bitmap,
    filePrefix: String
): Uri? = withContext(Dispatchers.IO) {
    try {
        val sanitized = filePrefix.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val shareDir = File(context.cacheDir, "share_images").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - CACHE_MAX_AGE_MS
        shareDir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) file.delete()
        }

        val file = File(shareDir, "${sanitized}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    } catch (e: Exception) {
        Timber.e(e, "Failed to save share bitmap to cache")
        null
    }
}

/**
 * Saves bitmap to Pictures/Sakinah/ via MediaStore on API 29+,
 * or app-specific Pictures/Sakinah/ directory on API 24-28 (zero permissions required).
 */
suspend fun saveShareBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    surahNumber: Int,
    ayahNumber: Int
): Boolean = saveShareBitmapToGallery(context, bitmap, "sakinah_ayah_${surahNumber}_${ayahNumber}")

suspend fun saveShareBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    filePrefix: String
): Boolean = withContext(Dispatchers.IO) {
    try {
        val sanitized = filePrefix.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val fileName = "${sanitized}_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/Sakinah"
                )
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: return@withContext false
            true
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "Sakinah"
            ).apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        }
    } catch (e: Exception) {
        Timber.e(e, "Failed to save share bitmap to gallery")
        false
    }
}
