package com.logicart.sakinah.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.utils.IslamicDateHelper
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class NextPrayerWidgetProvider : AppWidgetProvider() {

    @Inject
    lateinit var prayerEngine: PrayerEngine

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { widgetId ->
                    updateWidget(context, appWidgetManager, widgetId)
                }
            } catch (err: Exception) {
                Timber.e(err, "Failed to update NextPrayerWidgetProvider")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        widgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_next_prayer)

        val themeMode = runCatching { settingsRepository.getThemeMode() }
            .getOrDefault(ThemeMode.ART)
        val isDark = themeMode == ThemeMode.ART

        val bgRes = if (isDark) {
            R.drawable.widget_background_dark
        } else {
            R.drawable.widget_background_light
        }
        val accentColor = ContextCompat.getColor(
            context,
            if (isDark) R.color.widget_accent_art else R.color.widget_accent_logic
        )
        val textColor = ContextCompat.getColor(
            context,
            if (isDark) R.color.widget_text_art else R.color.widget_text_logic
        )
        val labelColor = ContextCompat.getColor(
            context,
            if (isDark) R.color.widget_label_art else R.color.widget_label_logic
        )

        views.setInt(R.id.widget_root, "setBackgroundResource", bgRes)
        views.setTextColor(R.id.widget_label, labelColor)
        views.setTextColor(R.id.widget_prayer_name, accentColor)
        views.setTextColor(R.id.widget_countdown, textColor)
        views.setTextColor(R.id.widget_prayer_time, labelColor)

        val languagePref = runCatching { settingsRepository.language.first() }
            .getOrDefault("SYSTEM")
        val localizedContext = resolveLocalizedContext(context, languagePref)
        val activeLocale = localizedContext.resources.configuration.locales[0] ?: Locale.getDefault()

        views.setTextViewText(
            R.id.widget_label,
            localizedContext.getString(R.string.home_next_prayer_label)
        )

        val nextPrayer = runCatching {
            val location = settingsRepository.getCurrentLocation()
            val lat = location?.latitude ?: CAIRO_LAT
            val lng = location?.longitude ?: CAIRO_LNG
            val method = settingsRepository.getCurrentMethod()
            val madhab = settingsRepository.getCurrentMadhab()
            prayerEngine.nextPrayer(
                latitude = lat,
                longitude = lng,
                now = LocalDateTime.now(),
                method = method,
                madhab = madhab
            )
        }.onFailure { err ->
            Timber.e(err, "Failed to calculate next prayer for widget %d", widgetId)
        }.getOrNull()

        if (nextPrayer != null) {
            val prayerName = if (nextPrayer.prayer == PrayerName.DHUHR &&
                IslamicDateHelper.isFriday(nextPrayer.time.toLocalDate())
            ) {
                localizedContext.getString(R.string.prayer_jumuah)
            } else {
                localizedContext.getString(nextPrayer.prayer.displayNameRes())
            }
            val totalMinutes = nextPrayer.remaining.toMinutes().coerceAtLeast(0L)
            val hours = totalMinutes / 60L
            val minutes = totalMinutes % 60L
            val countdownText = if (hours > 0L) {
                String.format(Locale.US, "%02d:%02d", hours, minutes)
            } else {
                String.format(Locale.US, "%d", minutes)
            }
            val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", activeLocale)
            val timeText = nextPrayer.time.format(timeFormatter)

            views.setTextViewText(R.id.widget_prayer_name, prayerName)
            views.setTextViewText(R.id.widget_countdown, countdownText)
            views.setTextViewText(R.id.widget_prayer_time, timeText)
        } else {
            views.setTextViewText(R.id.widget_prayer_name, "--")
            views.setTextViewText(R.id.widget_countdown, "--:--")
            views.setTextViewText(R.id.widget_prayer_time, "--:--")
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            widgetId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        views.setOnClickPendingIntent(R.id.widget_label, pendingIntent)
        views.setOnClickPendingIntent(R.id.widget_prayer_name, pendingIntent)
        views.setOnClickPendingIntent(R.id.widget_countdown, pendingIntent)
        views.setOnClickPendingIntent(R.id.widget_prayer_time, pendingIntent)

        appWidgetManager.updateAppWidget(widgetId, views)
    }

    private fun resolveLocalizedContext(context: Context, languagePref: String): Context {
        val tag = when (languagePref) {
            "AR" -> "ar"
            "EN" -> "en"
            else -> return context
        }
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return context.createConfigurationContext(config)
    }

    private fun PrayerName.displayNameRes(): Int = when (this) {
        PrayerName.FAJR -> R.string.prayer_fajr
        PrayerName.SUNRISE -> R.string.prayer_sunrise
        PrayerName.DHUHR -> R.string.prayer_dhuhr
        PrayerName.ASR -> R.string.prayer_asr
        PrayerName.MAGHRIB -> R.string.prayer_maghrib
        PrayerName.ISHA -> R.string.prayer_isha
    }

    companion object {
        private const val CAIRO_LAT = 30.0444
        private const val CAIRO_LNG = 31.2357

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, NextPrayerWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val intent = Intent(context, NextPrayerWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}
