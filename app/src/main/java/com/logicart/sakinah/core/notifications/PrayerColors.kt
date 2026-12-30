package com.logicart.sakinah.core.notifications

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.ArtMagenta
import com.logicart.sakinah.core.design.ArtMagentaDark
import com.logicart.sakinah.core.design.CreativeViolet
import com.logicart.sakinah.core.design.CreativeVioletDark
import com.logicart.sakinah.core.design.ErrorLight
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.PureWhite
import com.logicart.sakinah.core.design.SakinahGold
import com.logicart.sakinah.core.design.SakinahGoldDark
import com.logicart.sakinah.core.design.SakinahLimeGreen
import com.logicart.sakinah.core.design.SakinahOrange
import com.logicart.sakinah.core.design.SakinahOrangeDark
import com.logicart.sakinah.core.design.SignalLimeDark
import com.logicart.sakinah.core.prayer.PrayerName
import java.util.WeakHashMap
import kotlin.math.cos
import kotlin.math.sin

object PrayerColors {

    private const val ICON_SIZE_PX = 128
    private const val CORNER_RADIUS_PX = 30f
    private val bitmapCache = WeakHashMap<String, Bitmap>()

    fun colorFor(prayer: PrayerName, isArtMode: Boolean = true): Color = when (prayer) {
        PrayerName.FAJR -> if (isArtMode) SakinahOrange else SakinahOrangeDark
        PrayerName.SUNRISE -> if (isArtMode) SakinahOrange else SakinahOrangeDark
        PrayerName.DHUHR -> if (isArtMode) SakinahGold else SakinahGoldDark
        PrayerName.ASR -> if (isArtMode) SakinahLimeGreen else SignalLimeDark
        PrayerName.MAGHRIB -> if (isArtMode) ArtMagenta else ArtMagentaDark
        PrayerName.ISHA -> if (isArtMode) CreativeViolet else CreativeVioletDark
    }

    fun argbFor(prayer: PrayerName): Int = colorFor(prayer).toArgb()

    fun argbForQiyam(): Int = CreativeViolet.toArgb()
    fun argbForSalawat(): Int = SakinahGold.toArgb()
    fun argbForDailyDhikr(): Int = SakinahLimeGreen.toArgb()
    fun argbForRamadan(): Int = SakinahGold.toArgb()
    fun argbForDuha(): Int = SakinahOrange.toArgb()
    fun argbForError(): Int = ErrorLight.toArgb()

    fun renderPrayerLargeIcon(context: Context, prayer: PrayerName): Bitmap {
        return renderBrandedLargeIcon(
            context = context,
            cacheKey = "prayer_${prayer.name}",
            accentArgb = argbFor(prayer),
            drawableRes = R.drawable.ic_notification_sakinah
        )
    }

    fun renderBrandedLargeIcon(
        context: Context,
        cacheKey: String,
        accentArgb: Int,
        @DrawableRes drawableRes: Int = R.drawable.ic_notification_sakinah
    ): Bitmap {
        synchronized(bitmapCache) {
            bitmapCache[cacheKey]?.takeIf { !it.isRecycled }?.let { return it }

            val bitmap = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val rect = RectF(4f, 4f, ICON_SIZE_PX - 4f, ICON_SIZE_PX - 4f)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = LogicBlack.toArgb()
            }
            canvas.drawRoundRect(rect, CORNER_RADIUS_PX, CORNER_RADIUS_PX, bgPaint)

            val tintFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color(accentArgb).copy(alpha = 0.20f).toArgb()
            }
            canvas.drawRoundRect(rect, CORNER_RADIUS_PX, CORNER_RADIUS_PX, tintFillPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color(accentArgb).copy(alpha = 0.72f).toArgb()
            }
            canvas.drawRoundRect(rect, CORNER_RADIUS_PX, CORNER_RADIUS_PX, borderPaint)

            // Draw subtle geometric 8-point corner ornament at top-right
            drawStarOrnament(
                canvas = canvas,
                cx = ICON_SIZE_PX - 26f,
                cy = 26f,
                outerR = 7f,
                innerR = 3f,
                colorArgb = Color(accentArgb).copy(alpha = 0.65f).toArgb()
            )

            val drawable = runCatching { ContextCompat.getDrawable(context, drawableRes) }.getOrNull()
            if (drawable != null) {
                val inset = 28
                drawable.mutate().apply {
                    setTint(accentArgb)
                    setBounds(inset, inset, ICON_SIZE_PX - inset, ICON_SIZE_PX - inset)
                    draw(canvas)
                }
            } else {
                val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = PureWhite.toArgb()
                }
                canvas.drawCircle(ICON_SIZE_PX / 2f, ICON_SIZE_PX / 2f, 24f, fallbackPaint)
            }

            bitmapCache[cacheKey] = bitmap
            return bitmap
        }
    }

    private fun drawStarOrnament(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerR: Float,
        innerR: Float,
        colorArgb: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = colorArgb
        }
        val path = Path()
        val points = 8
        for (i in 0 until points * 2) {
            val angle = i * Math.PI / points
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, paint)
    }
}
