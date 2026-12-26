package com.logicart.sakinah.core.audio

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.PureWhite
import com.logicart.sakinah.core.design.SakinahGold
import com.logicart.sakinah.core.notifications.PrayerColors
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.utils.IslamicDateHelper
import timber.log.Timber

class AdhanOverlayManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager: WindowManager?
        get() = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private var overlayView: View? = null

    fun show(
        prayer: PrayerName?,
        subtitle: String,
        onStopClick: () -> Unit
    ) {
        mainHandler.post {
            if (!canDrawOverlays(context)) return@post
            dismissInternal()

            val wm = windowManager ?: return@post
            val accentArgb = prayer?.let { PrayerColors.argbFor(it) } ?: SakinahGold.toArgb()
            val prayerLabel = resolvePrayerLabel(prayer)
            val titleText = context.getString(R.string.overlay_adhan_banner_title, prayerLabel)

            val root = buildBannerView(
                titleText = titleText,
                subtitle = subtitle,
                accentArgb = accentArgb,
                onStopClick = {
                    dismiss()
                    onStopClick()
                }
            )

            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dp(40)
            }

            runCatching {
                wm.addView(root, params)
                overlayView = root
                Timber.d("Displayed Adhan overlay banner for %s", prayerLabel)
            }.onFailure { err ->
                Timber.w(err, "Unable to attach Adhan overlay window")
                overlayView = null
            }
        }
    }

    fun dismiss() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            dismissInternal()
        } else {
            mainHandler.post { dismissInternal() }
        }
    }

    private fun dismissInternal() {
        val view = overlayView ?: return
        overlayView = null
        val wm = windowManager ?: return
        runCatching {
            if (view.isAttachedToWindow) {
                wm.removeViewImmediate(view)
            }
        }.onFailure { err ->
            Timber.w(err, "Error removing Adhan overlay window")
        }
    }

    private fun buildBannerView(
        titleText: String,
        subtitle: String,
        accentArgb: Int,
        onStopClick: () -> Unit
    ): View {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }

        val cardBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(18).toFloat()
            setColor(LogicBlack.copy(alpha = 0.94f).toArgb())
            setStroke(dp(2), accentArgb)
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardBackground
            elevation = dp(10).toFloat()
            setPadding(dp(16), dp(12), dp(12), dp(12))
        }

        val textColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val titleView = TextView(context).apply {
            text = titleText
            setTextColor(accentArgb)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            paint.isFakeBoldText = true
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val subtitleView = TextView(context).apply {
            text = subtitle
            setTextColor(PureWhite.toArgb())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        textColumn.addView(titleView)
        textColumn.addView(subtitleView)

        val stopBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(24).toFloat()
            setColor(accentArgb)
        }

        val stopButton = Button(context).apply {
            text = context.getString(R.string.overlay_adhan_stop)
            setTextColor(LogicBlack.toArgb())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            paint.isFakeBoldText = true
            background = stopBg
            isAllCaps = false
            minWidth = dp(76)
            minHeight = dp(48)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setOnClickListener { onStopClick() }
        }

        val stopParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = dp(12)
        }

        card.addView(textColumn)
        card.addView(stopButton, stopParams)
        wrapper.addView(card)
        return wrapper
    }

    private fun resolvePrayerLabel(prayer: PrayerName?): String {
        val isFriday = IslamicDateHelper.isFriday()
        val resId = when {
            prayer == PrayerName.DHUHR && isFriday -> R.string.prayer_jumuah
            prayer == PrayerName.FAJR -> R.string.prayer_fajr
            prayer == PrayerName.DHUHR -> R.string.prayer_dhuhr
            prayer == PrayerName.ASR -> R.string.prayer_asr
            prayer == PrayerName.MAGHRIB -> R.string.prayer_maghrib
            prayer == PrayerName.ISHA -> R.string.prayer_isha
            prayer == PrayerName.SUNRISE -> R.string.prayer_sunrise
            else -> R.string.prayer_dhuhr
        }
        return context.getString(resId)
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }

    companion object {
        fun canDrawOverlays(context: Context): Boolean {
            return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
        }
    }
}
