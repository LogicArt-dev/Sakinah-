package com.logicart.sakinah.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

data class OngoingNotificationPalette(
    @DrawableRes val bgRes: Int,
    @DrawableRes val activeChipRes: Int,
    @DrawableRes val idleChipRes: Int,
    @ColorInt val primaryText: Int,
    @ColorInt val mutedText: Int,
    @ColorInt val accentColor: Int,
    @ColorInt val heroNameColor: Int,
    @ColorInt val ornamentColor: Int
)

@Singleton
class OngoingPrayersNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val prayerEngine: PrayerEngine
) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    suspend fun refreshOrCancel() {
        val enabled = settingsRepository.isOngoingPrayersNotificationEnabled()
        if (!enabled || !hasNotificationPermission()) {
            cancel()
            return
        }

        val location = settingsRepository.getCurrentLocation()
        val lat = location?.latitude ?: CAIRO_LAT
        val lng = location?.longitude ?: CAIRO_LNG
        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()
        val themeMode = settingsRepository.getThemeMode()
        val hijriOffset = settingsRepository.getHijriDayOffset()
        val languagePref = settingsRepository.language.first()

        val localizedContext = PrayerDisplayFormatter.resolveLocalizedContext(context, languagePref)
        val isArabic = PrayerDisplayFormatter.isArabicLocale(localizedContext)
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val today = now.toLocalDate()
        val todayTimes = prayerEngine.calculate(lat, lng, today, method, madhab)
        val tomorrowTimes = prayerEngine.calculate(lat, lng, today.plusDays(1), method, madhab)

        val snapshot = PrayerDisplayFormatter.resolveSchedule(
            now = now,
            zone = zone,
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            hijriOffset = hijriOffset,
            labels = PrayerLabelSet.fromContext(localizedContext),
            isArabic = isArabic,
            nextLabelPrefix = localizedContext.getString(R.string.prayer_next_label)
        )

        val palette = resolvePalette(localizedContext, themeMode)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            OPEN_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_ONGOING_PRAYERS)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setColor(palette.accentColor)
            .setContentTitle(localizedContext.getString(R.string.notif_ongoing_brand_header))
            .setContentText(snapshot.heroSingleLine)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingOpen)

        val baseElapsed = PrayerDisplayFormatter.computeChronometerBase(
            elapsedRealtimeMs = SystemClock.elapsedRealtime(),
            remainingMillis = snapshot.remainingMillis
        )
        runCatching {
            val collapsed = buildCollapsedViews(localizedContext, snapshot, palette, baseElapsed)
            val expanded = buildExpandedViews(localizedContext, snapshot, palette, baseElapsed)
            builder.setCustomContentView(collapsed)
            builder.setCustomBigContentView(expanded)
        }.onFailure { err ->
            Timber.w(err, "Custom ongoing RemoteViews failed; using clean fallback line")
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        }.onFailure { err ->
            Timber.w(err, "Failed posting ongoing prayer times notification")
        }

        scheduleNextRefresh(zone, snapshot.remainingMillis)
    }

    internal fun buildCollapsedViews(
        localizedContext: Context,
        snapshot: PrayerScheduleSnapshot,
        palette: OngoingNotificationPalette,
        baseElapsedMs: Long
    ): RemoteViews {
        val views = RemoteViews(localizedContext.packageName, R.layout.notif_ongoing_collapsed)
        views.setInt(R.id.notif_root, "setBackgroundResource", palette.bgRes)
        views.setInt(R.id.notif_brand_icon, "setColorFilter", palette.accentColor)
        views.setInt(R.id.notif_corner_ornament, "setColorFilter", palette.ornamentColor)

        views.setTextViewText(R.id.notif_title, localizedContext.getString(R.string.ongoing_prayers_title))
        views.setTextColor(R.id.notif_title, palette.primaryText)

        views.setTextViewText(R.id.notif_collapsed_time, snapshot.nextPrayerFormattedTime)
        views.setTextColor(R.id.notif_collapsed_time, palette.mutedText)

        views.setTextViewText(
            R.id.notif_collapsed_next_prefix,
            localizedContext.getString(R.string.prayer_next_label)
        )
        views.setTextColor(R.id.notif_collapsed_next_prefix, palette.mutedText)
        views.setTextColor(R.id.notif_collapsed_colon, palette.mutedText)

        views.setTextViewText(R.id.notif_collapsed_prayer_name, snapshot.nextPrayerLabel)
        views.setTextColor(R.id.notif_collapsed_prayer_name, palette.accentColor)

        views.setTextColor(R.id.notif_collapsed_separator, palette.mutedText)
        views.setTextViewText(
            R.id.notif_collapsed_remaining_prefix,
            localizedContext.getString(R.string.prayer_remaining_label)
        )
        views.setTextColor(R.id.notif_collapsed_remaining_prefix, palette.mutedText)

        applyCountdown(
            views = views,
            chronometerId = R.id.notif_countdown,
            arrivedId = R.id.notif_time_arrived,
            arrivedLabel = localizedContext.getString(R.string.prayer_time_arrived),
            remainingMillis = snapshot.remainingMillis,
            baseElapsedMs = baseElapsedMs,
            accentColor = palette.heroNameColor,
            prefixIdsToHideOnArrived = intArrayOf(
                R.id.notif_collapsed_remaining_prefix,
                R.id.notif_collapsed_space
            )
        )
        return views
    }

    internal fun buildExpandedViews(
        localizedContext: Context,
        snapshot: PrayerScheduleSnapshot,
        palette: OngoingNotificationPalette,
        baseElapsedMs: Long
    ): RemoteViews {
        val views = RemoteViews(localizedContext.packageName, R.layout.notif_ongoing_expanded)
        views.setInt(R.id.notif_root, "setBackgroundResource", palette.bgRes)
        views.setInt(R.id.notif_brand_icon, "setColorFilter", palette.accentColor)
        views.setInt(R.id.notif_corner_ornament, "setColorFilter", palette.ornamentColor)
        views.setInt(R.id.notif_ornament_divider, "setColorFilter", palette.ornamentColor)

        views.setTextViewText(R.id.notif_brand_name, localizedContext.getString(R.string.app_name))
        views.setTextColor(R.id.notif_brand_name, palette.accentColor)
        views.setTextColor(R.id.notif_title_sep, palette.mutedText)
        views.setTextViewText(R.id.notif_title, localizedContext.getString(R.string.ongoing_prayers_title))
        views.setTextColor(R.id.notif_title, palette.primaryText)

        views.setTextViewText(R.id.notif_date, snapshot.compactDate)
        views.setTextColor(R.id.notif_date, palette.mutedText)

        views.setTextViewText(R.id.notif_hero_label, localizedContext.getString(R.string.prayer_next_label))
        views.setTextColor(R.id.notif_hero_label, palette.mutedText)
        views.setTextViewText(R.id.notif_hero_prayer_name, snapshot.nextPrayerLabel)
        views.setTextColor(R.id.notif_hero_prayer_name, palette.heroNameColor)
        views.setTextViewText(R.id.notif_hero_prayer_time, snapshot.nextPrayerFormattedTime)
        views.setTextColor(R.id.notif_hero_prayer_time, palette.primaryText)

        views.setTextViewText(
            R.id.notif_remaining_label,
            localizedContext.getString(R.string.prayer_remaining_label)
        )
        views.setTextColor(R.id.notif_remaining_label, palette.mutedText)

        applyCountdown(
            views = views,
            chronometerId = R.id.notif_countdown,
            arrivedId = R.id.notif_time_arrived,
            arrivedLabel = localizedContext.getString(R.string.prayer_time_arrived),
            remainingMillis = snapshot.remainingMillis,
            baseElapsedMs = baseElapsedMs,
            accentColor = palette.accentColor,
            prefixIdsToHideOnArrived = intArrayOf(R.id.notif_remaining_label)
        )

        snapshot.prayers.forEach { item ->
            val slotIds = slotIdsFor(item.prayer) ?: return@forEach
            val boxBg = if (item.isNext) palette.activeChipRes else palette.idleChipRes
            val iconTint = if (item.isNext) palette.accentColor else palette.mutedText
            val nameColor = if (item.isNext) palette.accentColor else palette.mutedText
            val timeColor = if (item.isNext) palette.heroNameColor else palette.primaryText

            views.setInt(slotIds.boxId, "setBackgroundResource", boxBg)
            views.setInt(slotIds.iconId, "setColorFilter", iconTint)
            views.setTextViewText(slotIds.nameId, item.label)
            views.setTextColor(slotIds.nameId, nameColor)
            views.setTextViewText(slotIds.timeId, item.formattedTime)
            views.setTextColor(slotIds.timeId, timeColor)
        }

        views.setTextViewText(
            R.id.notif_footer_hint,
            localizedContext.getString(R.string.prayer_tap_to_open)
        )
        views.setTextColor(R.id.notif_footer_hint, palette.mutedText)
        return views
    }

    private fun applyCountdown(
        views: RemoteViews,
        chronometerId: Int,
        arrivedId: Int,
        arrivedLabel: String,
        remainingMillis: Long,
        baseElapsedMs: Long,
        @ColorInt accentColor: Int,
        prefixIdsToHideOnArrived: IntArray
    ) {
        if (remainingMillis > 0L) {
            views.setViewVisibility(chronometerId, View.VISIBLE)
            views.setViewVisibility(arrivedId, View.GONE)
            prefixIdsToHideOnArrived.forEach { views.setViewVisibility(it, View.VISIBLE) }
            views.setTextColor(chronometerId, accentColor)
            views.setChronometerCountDown(chronometerId, true)
            views.setChronometer(chronometerId, baseElapsedMs, "%s", true)
        } else {
            views.setChronometer(chronometerId, baseElapsedMs, null, false)
            views.setViewVisibility(chronometerId, View.GONE)
            prefixIdsToHideOnArrived.forEach { views.setViewVisibility(it, View.GONE) }
            views.setViewVisibility(arrivedId, View.VISIBLE)
            views.setTextViewText(arrivedId, arrivedLabel)
            views.setTextColor(arrivedId, accentColor)
        }
    }

    private fun slotIdsFor(prayer: PrayerName): PrayerSlotIds? = when (prayer) {
        PrayerName.FAJR -> PrayerSlotIds(
            R.id.notif_prayer_box_fajr,
            R.id.notif_prayer_icon_fajr,
            R.id.notif_prayer_name_fajr,
            R.id.notif_prayer_time_fajr
        )
        PrayerName.DHUHR -> PrayerSlotIds(
            R.id.notif_prayer_box_dhuhr,
            R.id.notif_prayer_icon_dhuhr,
            R.id.notif_prayer_name_dhuhr,
            R.id.notif_prayer_time_dhuhr
        )
        PrayerName.ASR -> PrayerSlotIds(
            R.id.notif_prayer_box_asr,
            R.id.notif_prayer_icon_asr,
            R.id.notif_prayer_name_asr,
            R.id.notif_prayer_time_asr
        )
        PrayerName.MAGHRIB -> PrayerSlotIds(
            R.id.notif_prayer_box_maghrib,
            R.id.notif_prayer_icon_maghrib,
            R.id.notif_prayer_name_maghrib,
            R.id.notif_prayer_time_maghrib
        )
        PrayerName.ISHA -> PrayerSlotIds(
            R.id.notif_prayer_box_isha,
            R.id.notif_prayer_icon_isha,
            R.id.notif_prayer_name_isha,
            R.id.notif_prayer_time_isha
        )
        PrayerName.SUNRISE -> null
    }

    fun cancel() {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
        val manager = alarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            REFRESH_REQUEST_CODE,
            Intent(context, OngoingPrayersReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pi?.let {
            manager.cancel(it)
            it.cancel()
        }
    }

    private fun scheduleNextRefresh(zone: ZoneId, remainingMillis: Long) {
        val manager = alarmManager ?: return
        val refreshMillis = computeRefreshDelayMillis(remainingMillis)
        val triggerAtMillis = System.currentTimeMillis() + refreshMillis
        val pi = PendingIntent.getBroadcast(
            context,
            REFRESH_REQUEST_CODE,
            Intent(context, OngoingPrayersReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }.onFailure { err ->
            Timber.w(err, "Unable to schedule periodic ongoing prayer notification refresh (zone=%s)", zone)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private data class PrayerSlotIds(
        val boxId: Int,
        val iconId: Int,
        val nameId: Int,
        val timeId: Int
    )

    companion object {
        const val NOTIFICATION_ID = 2401
        const val REFRESH_REQUEST_CODE = 8000
        private const val OPEN_REQUEST_CODE = 8001
        private const val REFRESH_INTERVAL_MS = 15L * 60_000L
        private const val CAIRO_LAT = 30.0444
        private const val CAIRO_LNG = 31.2357

        fun computeRefreshDelayMillis(remainingMillis: Long): Long =
            if (remainingMillis in 1_000L..REFRESH_INTERVAL_MS) {
                remainingMillis + 1_500L
            } else {
                REFRESH_INTERVAL_MS
            }

        fun resolvePalette(context: Context, themeMode: ThemeMode): OngoingNotificationPalette {
            val isDark = themeMode == ThemeMode.ART
            return if (isDark) {
                OngoingNotificationPalette(
                    bgRes = R.drawable.notif_bg_art,
                    activeChipRes = R.drawable.notif_highlight_art,
                    idleChipRes = R.drawable.widget_chip_idle_art,
                    primaryText = ContextCompat.getColor(context, R.color.sakinah_white),
                    mutedText = ContextCompat.getColor(context, R.color.sakinah_muted_art),
                    accentColor = ContextCompat.getColor(context, R.color.sakinah_magenta),
                    heroNameColor = ContextCompat.getColor(context, R.color.sakinah_gold),
                    ornamentColor = ContextCompat.getColor(context, R.color.sakinah_gold)
                )
            } else {
                OngoingNotificationPalette(
                    bgRes = R.drawable.notif_bg_logic,
                    activeChipRes = R.drawable.notif_highlight_logic,
                    idleChipRes = R.drawable.widget_chip_idle_logic,
                    primaryText = ContextCompat.getColor(context, R.color.sakinah_black),
                    mutedText = ContextCompat.getColor(context, R.color.sakinah_muted_logic),
                    accentColor = ContextCompat.getColor(context, R.color.sakinah_violet),
                    heroNameColor = ContextCompat.getColor(context, R.color.sakinah_black),
                    ornamentColor = ContextCompat.getColor(context, R.color.sakinah_cyan)
                )
            }
        }
    }
}

@AndroidEntryPoint
class OngoingPrayersReceiver : BroadcastReceiver() {

    @Inject
    lateinit var ongoingPrayersNotifier: OngoingPrayersNotifier

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ongoingPrayersNotifier.refreshOrCancel()
            } catch (err: Exception) {
                Timber.w(err, "OngoingPrayersReceiver failed")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
