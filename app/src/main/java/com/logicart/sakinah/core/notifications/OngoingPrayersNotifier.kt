package com.logicart.sakinah.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.ArtMagenta
import com.logicart.sakinah.core.design.LogicCyan
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.utils.ArabicNumerals
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class OngoingPrayersContent(
    val summaryLine: String,
    val expandedBody: String
)

data class PrayerLabelSet(
    val fajr: String,
    val dhuhr: String,
    val jumuah: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)

@javax.inject.Singleton
class OngoingPrayersNotifier @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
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
        val lat = location?.latitude ?: 30.0444
        val lng = location?.longitude ?: 31.2357
        val method = settingsRepository.getCurrentMethod()
        val madhab = settingsRepository.getCurrentMadhab()
        val themeMode = settingsRepository.getThemeMode()

        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val today = now.toLocalDate()
        val todayTimes = prayerEngine.calculate(lat, lng, today, method, madhab)
        val tomorrowTimes = prayerEngine.calculate(lat, lng, today.plusDays(1), method, madhab)

        val isArabic = context.resources.configuration.locales[0]?.language == "ar"
        val labels = PrayerLabelSet(
            fajr = context.getString(R.string.prayer_fajr),
            dhuhr = context.getString(R.string.prayer_dhuhr),
            jumuah = context.getString(R.string.prayer_jumuah),
            asr = context.getString(R.string.prayer_asr),
            maghrib = context.getString(R.string.prayer_maghrib),
            isha = context.getString(R.string.prayer_isha)
        )

        val content = buildContent(
            now = now,
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            labels = labels,
            isArabic = isArabic,
            formatNextLine = { nextName, countdown ->
                context.getString(R.string.ongoing_prayers_next_format, nextName, countdown)
            }
        )

        val accentArgb = when (themeMode) {
            ThemeMode.ART -> ArtMagenta.toArgb()
            ThemeMode.LOGIC -> LogicCyan.toArgb()
        }
        val largeIcon = PrayerColors.renderBrandedLargeIcon(
            context = context,
            cacheKey = "ongoing_prayers_${themeMode.name}",
            accentArgb = accentArgb
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            OPEN_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_ONGOING_PRAYERS)
            .setSmallIcon(R.drawable.ic_notification_sakinah)
            .setLargeIcon(largeIcon)
            .setColor(accentArgb)
            .setColorized(true)
            .setContentTitle(content.summaryLine)
            .setContentText(context.getString(R.string.ongoing_prayers_title))
            .setStyle(NotificationCompat.BigTextStyle().bigText(content.expandedBody))
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(pendingOpen)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }.onFailure { err ->
            Timber.w(err, "Failed posting ongoing prayer times notification")
        }

        scheduleNextRefresh(zone)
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

    private fun scheduleNextRefresh(zone: ZoneId) {
        val manager = alarmManager ?: return
        val triggerAtMillis = LocalDateTime.now(zone)
            .plusMinutes(REFRESH_INTERVAL_MINUTES)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val pi = PendingIntent.getBroadcast(
            context,
            REFRESH_REQUEST_CODE,
            Intent(context, OngoingPrayersReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }.onFailure { err ->
            Timber.w(err, "Unable to schedule periodic ongoing prayer notification refresh")
        }
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        const val NOTIFICATION_ID = 2401
        const val REFRESH_REQUEST_CODE = 8000
        private const val OPEN_REQUEST_CODE = 8001
        private const val REFRESH_INTERVAL_MINUTES = 15L

        private val TIME_FORMAT = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)

        fun buildContent(
            now: LocalDateTime,
            todayTimes: PrayerTimesData,
            tomorrowTimes: PrayerTimesData,
            labels: PrayerLabelSet,
            isArabic: Boolean,
            formatNextLine: (nextName: String, countdown: String) -> String
        ): OngoingPrayersContent {
            val isFriday = now.toLocalDate().dayOfWeek == DayOfWeek.FRIDAY
            val dhuhrLabel = if (isFriday) labels.jumuah else labels.dhuhr

            val rows: List<Pair<String, LocalDateTime>> = listOf(
                labels.fajr to todayTimes.fajr,
                dhuhrLabel to todayTimes.dhuhr,
                labels.asr to todayTimes.asr,
                labels.maghrib to todayTimes.maghrib,
                labels.isha to todayTimes.isha
            )

            val upcoming = rows.firstOrNull { (_, t) -> t.isAfter(now) }
                ?: (labels.fajr to tomorrowTimes.fajr)
            val totalMinutes = Duration.between(now, upcoming.second).toMinutes().coerceAtLeast(0L)
            val hours = totalMinutes / 60L
            val mins = totalMinutes % 60L
            val rawCountdown = String.format(Locale.US, "%02d:%02d", hours, mins)
            val localizedCountdown = if (isArabic) ArabicNumerals.toArabicIndic(rawCountdown) else rawCountdown
            val summary = formatNextLine(upcoming.first, localizedCountdown)

            val scheduleLines = rows.joinToString("\n") { (name, time) ->
                val rawTime = time.format(TIME_FORMAT)
                val displayTime = if (isArabic) {
                    ArabicNumerals.toArabicIndic(rawTime)
                        .replace("AM", "ص")
                        .replace("PM", "م")
                } else {
                    rawTime
                }
                "$name: $displayTime"
            }

            return OngoingPrayersContent(
                summaryLine = summary,
                expandedBody = "$summary\n\n$scheduleLines"
            )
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
