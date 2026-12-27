package com.logicart.sakinah.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.prayer.PrayerDisplayFormatter
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerLabelSet
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.prayer.PrayerScheduleSnapshot
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

data class WidgetPalette(
    @DrawableRes val bgRes: Int,
    @DrawableRes val activeChipRes: Int,
    @DrawableRes val idleChipRes: Int,
    @ColorInt val primaryText: Int,
    @ColorInt val mutedText: Int,
    @ColorInt val accentColor: Int,
    @ColorInt val heroNameColor: Int,
    @ColorInt val ornamentColor: Int
)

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
        val themeMode = runCatching { settingsRepository.getThemeMode() }
            .getOrDefault(ThemeMode.ART)
        val languagePref = runCatching { settingsRepository.language.first() }
            .getOrDefault("SYSTEM")
        val hijriOffset = runCatching { settingsRepository.getHijriDayOffset() }
            .getOrDefault(0)

        val localizedContext = PrayerDisplayFormatter.resolveLocalizedContext(context, languagePref)
        val isArabic = PrayerDisplayFormatter.isArabicLocale(localizedContext)
        val palette = resolvePalette(localizedContext, themeMode)

        val snapshot: PrayerScheduleSnapshot? = runCatching {
            val location = settingsRepository.getCurrentLocation()
            val lat = location?.latitude ?: CAIRO_LAT
            val lng = location?.longitude ?: CAIRO_LNG
            val method = settingsRepository.getCurrentMethod()
            val madhab = settingsRepository.getCurrentMadhab()
            val zone = ZoneId.systemDefault()
            val now = LocalDateTime.now(zone)
            val today = now.toLocalDate()
            val todayTimes = prayerEngine.calculate(lat, lng, today, method, madhab)
            val tomorrowTimes = prayerEngine.calculate(lat, lng, today.plusDays(1), method, madhab)
            PrayerDisplayFormatter.resolveSchedule(
                now = now,
                zone = zone,
                todayTimes = todayTimes,
                tomorrowTimes = tomorrowTimes,
                hijriOffset = hijriOffset,
                labels = PrayerLabelSet.fromContext(localizedContext),
                isArabic = isArabic,
                nextLabelPrefix = localizedContext.getString(R.string.prayer_next_label)
            )
        }.onFailure { err ->
            Timber.e(err, "Failed to calculate schedule for widget %d", widgetId)
        }.getOrNull()

        val views = RemoteViews(localizedContext.packageName, R.layout.widget_next_prayer)
        bindWidgetViews(
            localizedContext = localizedContext,
            views = views,
            palette = palette,
            snapshot = snapshot,
            elapsedRealtimeMs = SystemClock.elapsedRealtime()
        )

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

        appWidgetManager.updateAppWidget(widgetId, views)
    }

    companion object {
        private const val CAIRO_LAT = 30.0444
        private const val CAIRO_LNG = 31.2357

        fun resolvePalette(context: Context, themeMode: ThemeMode): WidgetPalette {
            val isDark = themeMode == ThemeMode.ART
            return if (isDark) {
                WidgetPalette(
                    bgRes = R.drawable.widget_background_dark,
                    activeChipRes = R.drawable.notif_highlight_art,
                    idleChipRes = R.drawable.widget_chip_idle_art,
                    primaryText = ContextCompat.getColor(context, R.color.widget_text_art),
                    mutedText = ContextCompat.getColor(context, R.color.widget_label_art),
                    accentColor = ContextCompat.getColor(context, R.color.widget_accent_art),
                    heroNameColor = ContextCompat.getColor(context, R.color.sakinah_gold),
                    ornamentColor = ContextCompat.getColor(context, R.color.sakinah_gold)
                )
            } else {
                WidgetPalette(
                    bgRes = R.drawable.widget_background_light,
                    activeChipRes = R.drawable.notif_highlight_logic,
                    idleChipRes = R.drawable.widget_chip_idle_logic,
                    primaryText = ContextCompat.getColor(context, R.color.widget_text_logic),
                    mutedText = ContextCompat.getColor(context, R.color.widget_label_logic),
                    accentColor = ContextCompat.getColor(context, R.color.sakinah_violet),
                    heroNameColor = ContextCompat.getColor(context, R.color.widget_text_logic),
                    ornamentColor = ContextCompat.getColor(context, R.color.widget_accent_logic)
                )
            }
        }

        fun bindWidgetViews(
            localizedContext: Context,
            views: RemoteViews,
            palette: WidgetPalette,
            snapshot: PrayerScheduleSnapshot?,
            elapsedRealtimeMs: Long
        ) {
            views.setInt(R.id.widget_root, "setBackgroundResource", palette.bgRes)
            views.setInt(R.id.widget_brand_icon, "setColorFilter", palette.accentColor)
            views.setInt(R.id.widget_corner_star, "setColorFilter", palette.ornamentColor)
            views.setInt(R.id.widget_corner_crescent, "setColorFilter", palette.accentColor)
            views.setInt(R.id.widget_ornament_divider, "setColorFilter", palette.ornamentColor)

            views.setTextViewText(R.id.widget_brand_name, localizedContext.getString(R.string.app_name))
            views.setTextColor(R.id.widget_brand_name, palette.accentColor)

            views.setTextViewText(R.id.widget_label, localizedContext.getString(R.string.prayer_next_label))
            views.setTextColor(R.id.widget_label, palette.mutedText)
            views.setTextColor(R.id.widget_date, palette.mutedText)

            views.setTextViewText(
                R.id.widget_remaining_label,
                localizedContext.getString(R.string.prayer_remaining_label)
            )
            views.setTextColor(R.id.widget_remaining_label, palette.mutedText)

            views.setTextViewText(
                R.id.widget_footer_hint,
                localizedContext.getString(R.string.prayer_tap_to_open)
            )
            views.setTextColor(R.id.widget_footer_hint, palette.mutedText)

            if (snapshot != null) {
                views.setTextViewText(R.id.widget_date, snapshot.compactDate)
                views.setTextViewText(R.id.widget_prayer_name, snapshot.nextPrayerLabel)
                views.setTextColor(R.id.widget_prayer_name, palette.heroNameColor)
                views.setTextViewText(R.id.widget_prayer_time, snapshot.nextPrayerFormattedTime)
                views.setTextColor(R.id.widget_prayer_time, palette.primaryText)

                val baseElapsed = PrayerDisplayFormatter.computeChronometerBase(
                    elapsedRealtimeMs = elapsedRealtimeMs,
                    remainingMillis = snapshot.remainingMillis
                )
                if (snapshot.remainingMillis > 0L) {
                    views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_time_arrived, View.GONE)
                    views.setViewVisibility(R.id.widget_remaining_label, View.VISIBLE)
                    views.setTextColor(R.id.widget_countdown, palette.accentColor)
                    views.setChronometerCountDown(R.id.widget_countdown, true)
                    views.setChronometer(R.id.widget_countdown, baseElapsed, "%s", true)
                } else {
                    views.setChronometer(R.id.widget_countdown, baseElapsed, null, false)
                    views.setViewVisibility(R.id.widget_countdown, View.GONE)
                    views.setViewVisibility(R.id.widget_remaining_label, View.GONE)
                    views.setViewVisibility(R.id.widget_time_arrived, View.VISIBLE)
                    views.setTextViewText(
                        R.id.widget_time_arrived,
                        localizedContext.getString(R.string.prayer_time_arrived)
                    )
                    views.setTextColor(R.id.widget_time_arrived, palette.accentColor)
                }

                snapshot.prayers.forEach { item ->
                    val ids = widgetSlotIdsFor(item.prayer) ?: return@forEach
                    val chipBg = if (item.isNext) palette.activeChipRes else palette.idleChipRes
                    val iconTint = if (item.isNext) palette.accentColor else palette.mutedText
                    val nameColor = if (item.isNext) palette.accentColor else palette.mutedText
                    val timeColor = if (item.isNext) palette.heroNameColor else palette.primaryText

                    views.setInt(ids.boxId, "setBackgroundResource", chipBg)
                    views.setInt(ids.iconId, "setColorFilter", iconTint)
                    views.setTextViewText(ids.nameId, item.label)
                    views.setTextColor(ids.nameId, nameColor)
                    views.setTextViewText(ids.timeId, item.formattedTime)
                    views.setTextColor(ids.timeId, timeColor)
                }
            } else {
                views.setTextViewText(R.id.widget_date, "")
                views.setTextViewText(R.id.widget_prayer_name, "--")
                views.setTextColor(R.id.widget_prayer_name, palette.heroNameColor)
                views.setTextViewText(R.id.widget_prayer_time, "--:--")
                views.setTextColor(R.id.widget_prayer_time, palette.primaryText)
                views.setChronometer(R.id.widget_countdown, elapsedRealtimeMs, null, false)
                views.setViewVisibility(R.id.widget_countdown, View.GONE)
                views.setViewVisibility(R.id.widget_time_arrived, View.VISIBLE)
                views.setTextViewText(R.id.widget_time_arrived, "--:--")
            }
        }

        private fun widgetSlotIdsFor(prayer: PrayerName): WidgetSlotIds? = when (prayer) {
            PrayerName.FAJR -> WidgetSlotIds(
                R.id.widget_prayer_box_fajr,
                R.id.widget_prayer_icon_fajr,
                R.id.widget_prayer_name_fajr,
                R.id.widget_prayer_time_fajr
            )
            PrayerName.DHUHR -> WidgetSlotIds(
                R.id.widget_prayer_box_dhuhr,
                R.id.widget_prayer_icon_dhuhr,
                R.id.widget_prayer_name_dhuhr,
                R.id.widget_prayer_time_dhuhr
            )
            PrayerName.ASR -> WidgetSlotIds(
                R.id.widget_prayer_box_asr,
                R.id.widget_prayer_icon_asr,
                R.id.widget_prayer_name_asr,
                R.id.widget_prayer_time_asr
            )
            PrayerName.MAGHRIB -> WidgetSlotIds(
                R.id.widget_prayer_box_maghrib,
                R.id.widget_prayer_icon_maghrib,
                R.id.widget_prayer_name_maghrib,
                R.id.widget_prayer_time_maghrib
            )
            PrayerName.ISHA -> WidgetSlotIds(
                R.id.widget_prayer_box_isha,
                R.id.widget_prayer_icon_isha,
                R.id.widget_prayer_name_isha,
                R.id.widget_prayer_time_isha
            )
            PrayerName.SUNRISE -> null
        }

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

        private data class WidgetSlotIds(
            val boxId: Int,
            val iconId: Int,
            val nameId: Int,
            val timeId: Int
        )
    }
}
