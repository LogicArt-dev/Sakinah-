package com.logicart.sakinah

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.view.View
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.notifications.NotificationChannels
import com.logicart.sakinah.core.notifications.OngoingPrayersNotifier
import com.logicart.sakinah.core.prayer.PrayerDisplayFormatter
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerLabelSet
import com.logicart.sakinah.core.prayer.PrayerName
import com.logicart.sakinah.core.prayer.PrayerTimesData
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase31NotificationWidgetTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val enLabels = PrayerLabelSet(
        fajr = "Fajr",
        dhuhr = "Dhuhr",
        jumuah = "Jumu'ah",
        asr = "Asr",
        maghrib = "Maghrib",
        isha = "Isha"
    )

    private val arLabels = PrayerLabelSet(
        fajr = "الفجر",
        dhuhr = "الظهر",
        jumuah = "الجمعة",
        asr = "العصر",
        maghrib = "المغرب",
        isha = "العشاء"
    )

    private fun sampleDay(date: LocalDate): PrayerTimesData = PrayerTimesData(
        date = date,
        fajr = date.atTime(4, 15),
        sunrise = date.atTime(5, 42),
        dhuhr = date.atTime(12, 3),
        asr = date.atTime(15, 29),
        maghrib = date.atTime(18, 24),
        isha = date.atTime(19, 44)
    )

    private fun assertNoArabicIndicDigits(text: String) {
        val arabicIndicDigits = Regex("[٠-٩۰-۹]")
        assertFalse("Expected Western digits 0-9 only, got: $text", arabicIndicDigits.containsMatchIn(text))
    }

    @Test
    fun `formatter enforces 12-hour format with AM PM and ص م using strict Western digits`() {
        val fajrTime = LocalDateTime.of(2026, 4, 17, 4, 15)
        val asrTime = LocalDateTime.of(2026, 4, 17, 15, 29)

        assertEquals("4:15 AM", PrayerDisplayFormatter.formatTime12Hour(fajrTime, isArabic = false))
        assertEquals("3:29 PM", PrayerDisplayFormatter.formatTime12Hour(asrTime, isArabic = false))

        val arFajr = PrayerDisplayFormatter.formatTime12Hour(fajrTime, isArabic = true)
        val arAsr = PrayerDisplayFormatter.formatTime12Hour(asrTime, isArabic = true)
        assertEquals("4:15 ص", arFajr)
        assertEquals("3:29 م", arAsr)
        assertNoArabicIndicDigits(arFajr)
        assertNoArabicIndicDigits(arAsr)

        val compactEn = PrayerDisplayFormatter.formatCompactDate(LocalDate.of(2026, 4, 17), hijriOffset = 0, isArabic = false)
        val compactAr = PrayerDisplayFormatter.formatCompactDate(LocalDate.of(2026, 4, 17), hijriOffset = 0, isArabic = true)
        assertNoArabicIndicDigits(compactEn)
        assertNoArabicIndicDigits(compactAr)
        assertTrue(compactEn.any { it in '0'..'9' })
        assertTrue(compactAr.any { it in '0'..'9' })
    }

    @Test
    fun `countdown formats HH MM SS above one hour, MM SS under one hour, and handles zero`() {
        assertEquals("01:25:05", PrayerDisplayFormatter.formatCountdown(5_105_000L))
        assertEquals("42:09", PrayerDisplayFormatter.formatCountdown(2_529_000L))
        assertEquals("00:00", PrayerDisplayFormatter.formatCountdown(0L))
        assertEquals("00:00", PrayerDisplayFormatter.formatCountdown(-5_000L))
        assertEquals(10_500L, PrayerDisplayFormatter.computeChronometerBase(10_000L, 500L))
    }

    @Test
    fun `schedule resolver produces 5 obligatory prayers, swaps Jumuah on Friday, and has no duplicate hero text`() {
        val friday = LocalDate.of(2026, 4, 17)
        val saturday = friday.plusDays(1)
        val snapshotAr = PrayerDisplayFormatter.resolveSchedule(
            now = friday.atTime(11, 0),
            zone = ZoneId.of("UTC"),
            todayTimes = sampleDay(friday),
            tomorrowTimes = sampleDay(saturday),
            hijriOffset = 0,
            labels = arLabels,
            isArabic = true,
            nextLabelPrefix = "الصلاة القادمة"
        )

        assertEquals(5, snapshotAr.prayers.size)
        assertEquals(PrayerName.DHUHR, snapshotAr.nextPrayer)
        assertEquals("الجمعة", snapshotAr.nextPrayerLabel)
        assertEquals("الجمعة", snapshotAr.prayers[1].label)
        assertTrue(snapshotAr.prayers[1].isNext)
        assertEquals(1, snapshotAr.prayers.count { it.isNext })
        assertEquals("الصلاة القادمة: الجمعة • 12:03 م", snapshotAr.heroSingleLine)
        // Ensure prefix never appears twice
        assertEquals(1, Regex("الصلاة القادمة").findAll(snapshotAr.heroSingleLine).count())
        assertNoArabicIndicDigits(snapshotAr.countdownText)
    }

    @Test
    fun `schedule resolver wraps after Isha to tomorrow Fajr`() {
        val thursday = LocalDate.of(2026, 4, 16)
        val friday = thursday.plusDays(1)
        val snapshot = PrayerDisplayFormatter.resolveSchedule(
            now = thursday.atTime(22, 0),
            zone = ZoneId.of("UTC"),
            todayTimes = sampleDay(thursday),
            tomorrowTimes = sampleDay(friday),
            hijriOffset = 0,
            labels = enLabels,
            isArabic = false,
            nextLabelPrefix = "Next prayer"
        )

        assertEquals(PrayerName.FAJR, snapshot.nextPrayer)
        assertEquals(friday.atTime(4, 15), snapshot.nextPrayerTime)
        assertTrue(snapshot.prayers.first { it.prayer == PrayerName.FAJR }.isNext)
    }

    @Test
    fun `ongoing notification collapsed and expanded RemoteViews inflate cleanly for Art and Logic themes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = PreferenceDataStoreFactory.create { File(tempFolder.root, "notif_prefs.preferences_pb") }
        val settingsRepo = SettingsRepository(dataStore)
        val notifier = OngoingPrayersNotifier(context, settingsRepo, PrayerEngine())

        val friday = LocalDate.of(2026, 4, 17)
        val snapshot = PrayerDisplayFormatter.resolveSchedule(
            now = friday.atTime(14, 0),
            zone = ZoneId.of("UTC"),
            todayTimes = sampleDay(friday),
            tomorrowTimes = sampleDay(friday.plusDays(1)),
            hijriOffset = 0,
            labels = enLabels,
            isArabic = false,
            nextLabelPrefix = "Next prayer"
        )

        listOf(ThemeMode.ART, ThemeMode.LOGIC).forEach { mode ->
            val palette = OngoingPrayersNotifier.resolvePalette(context, mode)
            val collapsed = notifier.buildCollapsedViews(context, snapshot, palette, 100_000L)
            val expanded = notifier.buildExpandedViews(context, snapshot, palette, 100_000L)

            val collapsedView = collapsed.apply(context, FrameLayout(context))
            val expandedView = expanded.apply(context, FrameLayout(context))

            assertEquals(
                "Asr",
                collapsedView.findViewById<TextView>(R.id.notif_collapsed_prayer_name).text.toString()
            )
            assertEquals(View.VISIBLE, collapsedView.findViewById<Chronometer>(R.id.notif_countdown).visibility)
            assertEquals(View.GONE, collapsedView.findViewById<View>(R.id.notif_time_arrived).visibility)

            assertEquals(
                "Asr",
                expandedView.findViewById<TextView>(R.id.notif_hero_prayer_name).text.toString()
            )
            assertEquals(
                "Jumu'ah",
                expandedView.findViewById<TextView>(R.id.notif_prayer_name_dhuhr).text.toString()
            )
            assertEquals(
                "3:29 PM",
                expandedView.findViewById<TextView>(R.id.notif_prayer_time_asr).text.toString()
            )
            assertEquals(View.VISIBLE, expandedView.findViewById<Chronometer>(R.id.notif_countdown).visibility)
            assertEquals(View.GONE, expandedView.findViewById<View>(R.id.notif_time_arrived).visibility)
        }
    }

    @Test
    fun `ongoing notification shows prayer time arrived fallback when remaining is zero`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = PreferenceDataStoreFactory.create { File(tempFolder.root, "arrived_prefs.preferences_pb") }
        val notifier = OngoingPrayersNotifier(context, SettingsRepository(dataStore), PrayerEngine())

        val friday = LocalDate.of(2026, 4, 17)
        val exactAsr = PrayerDisplayFormatter.resolveSchedule(
            now = friday.atTime(15, 29),
            zone = ZoneId.of("UTC"),
            todayTimes = sampleDay(friday),
            tomorrowTimes = sampleDay(friday.plusDays(1)),
            hijriOffset = 0,
            labels = enLabels,
            isArabic = false,
            nextLabelPrefix = "Next prayer"
        ).copy(remainingMillis = 0L)

        val palette = OngoingPrayersNotifier.resolvePalette(context, ThemeMode.ART)
        val collapsedView = notifier.buildCollapsedViews(context, exactAsr, palette, 50_000L)
            .apply(context, FrameLayout(context))
        val expandedView = notifier.buildExpandedViews(context, exactAsr, palette, 50_000L)
            .apply(context, FrameLayout(context))

        assertEquals(View.GONE, collapsedView.findViewById<Chronometer>(R.id.notif_countdown).visibility)
        assertEquals(View.VISIBLE, collapsedView.findViewById<View>(R.id.notif_time_arrived).visibility)
        assertEquals(View.GONE, expandedView.findViewById<Chronometer>(R.id.notif_countdown).visibility)
        assertEquals(View.VISIBLE, expandedView.findViewById<View>(R.id.notif_time_arrived).visibility)
    }

    @Test
    fun `widget RemoteViews binds 5 prayers, Friday Jumuah, themes, and arrived state without errors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val friday = LocalDate.of(2026, 4, 17)
        val activeSnapshot = PrayerDisplayFormatter.resolveSchedule(
            now = friday.atTime(11, 15),
            zone = ZoneId.of("UTC"),
            todayTimes = sampleDay(friday),
            tomorrowTimes = sampleDay(friday.plusDays(1)),
            hijriOffset = 0,
            labels = enLabels,
            isArabic = false,
            nextLabelPrefix = "Next prayer"
        )

        val artPalette = NextPrayerWidgetProvider.resolvePalette(context, ThemeMode.ART)
        val logicPalette = NextPrayerWidgetProvider.resolvePalette(context, ThemeMode.LOGIC)
        assertNotEquals(artPalette.bgRes, logicPalette.bgRes)
        assertNotEquals(artPalette.primaryText, logicPalette.primaryText)

        listOf(artPalette, logicPalette).forEach { palette ->
            val views = RemoteViews(context.packageName, R.layout.widget_next_prayer)
            NextPrayerWidgetProvider.bindWidgetViews(
                localizedContext = context,
                views = views,
                palette = palette,
                snapshot = activeSnapshot,
                elapsedRealtimeMs = 123_456L
            )
            val root = views.apply(context, FrameLayout(context))
            assertEquals("Jumu'ah", root.findViewById<TextView>(R.id.widget_prayer_name).text.toString())
            assertEquals("12:03 PM", root.findViewById<TextView>(R.id.widget_prayer_time).text.toString())
            assertEquals("4:15 AM", root.findViewById<TextView>(R.id.widget_prayer_time_fajr).text.toString())
            assertEquals("Jumu'ah", root.findViewById<TextView>(R.id.widget_prayer_name_dhuhr).text.toString())
            assertEquals("3:29 PM", root.findViewById<TextView>(R.id.widget_prayer_time_asr).text.toString())
            assertEquals("6:24 PM", root.findViewById<TextView>(R.id.widget_prayer_time_maghrib).text.toString())
            assertEquals("7:44 PM", root.findViewById<TextView>(R.id.widget_prayer_time_isha).text.toString())
            assertEquals(View.VISIBLE, root.findViewById<Chronometer>(R.id.widget_countdown).visibility)
            assertEquals(View.GONE, root.findViewById<View>(R.id.widget_time_arrived).visibility)
        }

        val arrivedViews = RemoteViews(context.packageName, R.layout.widget_next_prayer)
        NextPrayerWidgetProvider.bindWidgetViews(
            localizedContext = context,
            views = arrivedViews,
            palette = artPalette,
            snapshot = activeSnapshot.copy(remainingMillis = 0L),
            elapsedRealtimeMs = 123_456L
        )
        val arrivedRoot = arrivedViews.apply(context, FrameLayout(context))
        assertEquals(View.GONE, arrivedRoot.findViewById<Chronometer>(R.id.widget_countdown).visibility)
        assertEquals(View.VISIBLE, arrivedRoot.findViewById<View>(R.id.widget_time_arrived).visibility)
    }

    @Test
    fun `ongoing channel is IMPORTANCE_LOW, silent, no vibration, no badge, public visibility`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NotificationChannels.createAll(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = nm.getNotificationChannel(NotificationChannels.CHANNEL_ONGOING_PRAYERS)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
        assertFalse(channel.shouldVibrate())
        assertFalse(channel.canShowBadge())
        assertEquals(null, channel.sound)
        assertEquals(Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)
    }

    @Test
    fun `ongoing notifier cancels notification when disabled and computes smart refresh delays`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = PreferenceDataStoreFactory.create { File(tempFolder.root, "toggle_prefs.preferences_pb") }
        val settingsRepo = SettingsRepository(dataStore)
        val notifier = OngoingPrayersNotifier(context, settingsRepo, PrayerEngine())

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = Shadows.shadowOf(nm)

        settingsRepo.setOngoingPrayersNotificationEnabled(false)
        notifier.refreshOrCancel()
        org.junit.Assert.assertNull(shadowNm.getNotification(OngoingPrayersNotifier.NOTIFICATION_ID))

        // Near prayer transition uses remaining + 1.5s buffer; far transition caps at 15 min
        assertEquals(61_500L, OngoingPrayersNotifier.computeRefreshDelayMillis(60_000L))
        assertEquals(15L * 60_000L, OngoingPrayersNotifier.computeRefreshDelayMillis(45L * 60_000L))
        assertEquals(15L * 60_000L, OngoingPrayersNotifier.computeRefreshDelayMillis(0L))
    }
}
