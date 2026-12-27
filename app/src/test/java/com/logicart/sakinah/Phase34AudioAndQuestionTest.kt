package com.logicart.sakinah

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.audio.AudioKind
import com.logicart.sakinah.core.audio.SakinahAudioCoordinator
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.audio.StartDecision
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.PrayerNotifier
import com.logicart.sakinah.core.notifications.PrePrayerContentLoader
import com.logicart.sakinah.core.notifications.SalawatRandomScheduler
import com.logicart.sakinah.core.prayer.PrayerEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase34AudioAndQuestionTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private class RecordingBridge : SakinahAudioCoordinator.CoordinatorBridge {
        var pauseRuqyahCalls = 0
        var resumeRuqyahCalls = 0
        var stopShortsCalls = 0
        var triggerSalawatCalls = 0

        override fun pauseRuqyah() {
            pauseRuqyahCalls++
        }

        override fun resumeRuqyah() {
            resumeRuqyahCalls++
        }

        override fun stopShorts() {
            stopShortsCalls++
        }

        override fun triggerSalawatNow() {
            triggerSalawatCalls++
        }
    }

    private fun createCoordinator(
        scope: TestScope,
        bridge: RecordingBridge,
        salawatEligible: () -> Boolean = { true }
    ): SakinahAudioCoordinator {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { tempFolder.newFile("phase34_prefs_${System.nanoTime()}.preferences_pb") }
        )
        val settingsRepository = SettingsRepository(dataStore)
        val salawatScheduler = SalawatRandomScheduler(context, settingsRepository, PrayerEngine())
        val prayerNotifier = PrayerNotifier(context)
        return SakinahAudioCoordinator(
            context = context,
            settingsRepository = settingsRepository,
            salawatRandomScheduler = salawatScheduler,
            prayerNotifier = prayerNotifier,
            bridge = bridge,
            salawatEligibilityCheck = { salawatEligible() },
            dispatcher = UnconfinedTestDispatcher(scope.testScheduler)
        )
    }

    @Test
    fun `pre-prayer content maps Fajr to Qiyam and all other prayers to previous prayer in AR and EN`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val fajr = PrePrayerContentLoader.getEntry(context, "FAJR", isFriday = false)
        assertEquals("هل صليت قيام الليل؟", fajr.resolvedQuestion(isArabic = true))
        assertEquals("Have you prayed Qiyam al-Layl?", fajr.resolvedQuestion(isArabic = false))
        assertEquals("QIYAM", PrePrayerContentLoader.previousPrayerName("FAJR", isFriday = false))

        val dhuhr = PrePrayerContentLoader.getEntry(context, "DHUHR", isFriday = false)
        assertEquals("هل صليت الفجر؟", dhuhr.resolvedQuestion(isArabic = true))
        assertEquals("Have you prayed Fajr?", dhuhr.resolvedQuestion(isArabic = false))
        assertEquals("FAJR", PrePrayerContentLoader.previousPrayerName("DHUHR", isFriday = false))

        val jumuah = PrePrayerContentLoader.getEntry(context, "DHUHR", isFriday = true)
        assertEquals("الجمعة", jumuah.prayerAr)
        assertEquals("هل صليت الفجر؟", jumuah.resolvedQuestion(isArabic = true))
        assertEquals("Have you prayed Fajr?", jumuah.resolvedQuestion(isArabic = false))
        assertEquals("FAJR", PrePrayerContentLoader.previousPrayerName("DHUHR", isFriday = true))

        val asr = PrePrayerContentLoader.getEntry(context, "ASR", isFriday = false)
        assertEquals("هل صليت الظهر؟", asr.resolvedQuestion(isArabic = true))
        assertEquals("Have you prayed Dhuhr?", asr.resolvedQuestion(isArabic = false))
        assertEquals("DHUHR", PrePrayerContentLoader.previousPrayerName("ASR", isFriday = false))

        val maghrib = PrePrayerContentLoader.getEntry(context, "MAGHRIB", isFriday = false)
        assertEquals("هل صليت العصر؟", maghrib.resolvedQuestion(isArabic = true))
        assertEquals("Have you prayed Asr?", maghrib.resolvedQuestion(isArabic = false))
        assertEquals("ASR", PrePrayerContentLoader.previousPrayerName("MAGHRIB", isFriday = false))

        val isha = PrePrayerContentLoader.getEntry(context, "ISHA", isFriday = false)
        assertEquals("هل صليت المغرب؟", isha.resolvedQuestion(isArabic = true))
        assertEquals("Have you prayed Maghrib?", isha.resolvedQuestion(isArabic = false))
        assertEquals("MAGHRIB", PrePrayerContentLoader.previousPrayerName("ISHA", isFriday = false))

        val qiyam = PrePrayerContentLoader.getEntry(context, "QIYAM", isFriday = false)
        assertEquals("هل صليت العشاء؟", qiyam.resolvedQuestion(isArabic = true))
        assertEquals("Have you prayed Isha?", qiyam.resolvedQuestion(isArabic = false))
        assertEquals("ISHA", PrePrayerContentLoader.previousPrayerName("QIYAM", isFriday = false))
    }

    @Test
    fun `Adhan pauses active Ruqyah and resumes Ruqyah after Adhan finishes`() = runTest {
        val bridge = RecordingBridge()
        val coordinator = createCoordinator(this, bridge)

        assertEquals(StartDecision.START, coordinator.requestStart(AudioKind.RUQYAH, owner = SakinahAudioCoordinator.OWNER_RUQYAH))
        assertTrue(coordinator.isAdhanOrRuqyahActive.value)

        // Incoming Adhan preempts Ruqyah
        assertEquals(StartDecision.PAUSE_CURRENT, coordinator.requestStart(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE))
        assertEquals(AudioKind.ADHAN, coordinator.activeKind.value)
        assertTrue(coordinator.isPausedByAdhan)
        assertEquals(1, bridge.pauseRuqyahCalls)

        // Ruqyah reporting paused during Adhan keeps pausedByAdhan intact
        coordinator.onRuqyahPaused(SakinahAudioCoordinator.OWNER_RUQYAH)
        assertEquals(AudioKind.ADHAN, coordinator.activeKind.value)
        assertTrue(coordinator.isPausedByAdhan)

        // Adhan finishes -> resumes Ruqyah
        coordinator.onFinished(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE)
        assertFalse(coordinator.isPausedByAdhan)
        assertEquals(1, bridge.resumeRuqyahCalls)
    }

    @Test
    fun `Salawat suppressed during Adhan triggers once after Adhan finishes when eligible`() = runTest {
        var eligible = true
        val bridge = RecordingBridge()
        val coordinator = createCoordinator(this, bridge, salawatEligible = { eligible })

        assertEquals(StartDecision.START, coordinator.requestStart(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE))
        assertFalse(coordinator.preCheckShortStart(ShortKind.SALAWAT))
        assertTrue(coordinator.hasDeferredSalawat)
        assertEquals(StartDecision.SUPPRESS, coordinator.requestStart(AudioKind.SHORT_REMINDER, ShortKind.SALAWAT))

        // Clear activeKind cleanly and evaluate deferred Salawat explicitly in test
        coordinator.onFinished(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE)
        assertFalse(coordinator.hasDeferredSalawat)
        testScheduler.advanceUntilIdle()
        assertEquals(1, bridge.triggerSalawatCalls)

        // Also test eligibility=false suppresses deferred replay
        eligible = false
        coordinator.requestStart(AudioKind.RUQYAH, owner = SakinahAudioCoordinator.OWNER_RUQYAH)
        assertFalse(coordinator.preCheckShortStart(ShortKind.SALAWAT))
        assertTrue(coordinator.hasDeferredSalawat)
        coordinator.onFinished(AudioKind.RUQYAH, owner = SakinahAudioCoordinator.OWNER_RUQYAH)
        testScheduler.advanceUntilIdle()
        assertEquals(1, bridge.triggerSalawatCalls)
    }

    @Test
    fun `Adhan plus paused Ruqyah defers Salawat until Ruqyah also finishes`() = runTest {
        val bridge = RecordingBridge()
        val coordinator = createCoordinator(this, bridge)

        coordinator.requestStart(AudioKind.RUQYAH, owner = SakinahAudioCoordinator.OWNER_RUQYAH)
        assertEquals(StartDecision.PAUSE_CURRENT, coordinator.requestStart(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE))

        // Salawat arrives during Adhan while Ruqyah is paused by Adhan
        assertFalse(coordinator.preCheckShortStart(ShortKind.SALAWAT))
        assertTrue(coordinator.hasDeferredSalawat)

        // Adhan ends -> Ruqyah resumes first; Salawat remains deferred
        coordinator.onFinished(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE)
        testScheduler.advanceUntilIdle()
        assertEquals(1, bridge.resumeRuqyahCalls)
        assertEquals(0, bridge.triggerSalawatCalls)
        assertTrue(coordinator.hasDeferredSalawat)

        // Resumed Ruqyah starts and then completes -> now Salawat triggers once
        coordinator.requestStart(AudioKind.RUQYAH, owner = SakinahAudioCoordinator.OWNER_RUQYAH)
        coordinator.onFinished(AudioKind.RUQYAH, owner = SakinahAudioCoordinator.OWNER_RUQYAH)
        testScheduler.advanceUntilIdle()
        assertEquals(1, bridge.triggerSalawatCalls)
        assertFalse(coordinator.hasDeferredSalawat)
    }

    @Test
    fun `concurrent short reminders suppress overlap and Ruqyah stops active short`() = runTest {
        val bridge = RecordingBridge()
        val coordinator = createCoordinator(this, bridge)

        assertEquals(StartDecision.START, coordinator.requestStart(AudioKind.SHORT_REMINDER, ShortKind.PRE_PRAYER))
        assertFalse(coordinator.preCheckShortStart(ShortKind.SALAWAT))
        // Pre-check during another SHORT_REMINDER must NOT set deferredSalawat (only Adhan/Ruqyah defers Salawat)
        assertFalse(coordinator.hasDeferredSalawat)
        assertEquals(StartDecision.SUPPRESS, coordinator.requestStart(AudioKind.SHORT_REMINDER, ShortKind.POST_DUA))

        // Ruqyah preempts active short reminder
        assertEquals(StartDecision.START, coordinator.requestStart(AudioKind.RUQYAH, owner = SakinahAudioCoordinator.OWNER_RUQYAH))
        assertEquals(1, bridge.stopShortsCalls)

        // Ruqyah cannot start while Adhan is active
        coordinator.requestStart(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE)
        assertEquals(StartDecision.SUPPRESS, coordinator.requestStart(AudioKind.RUQYAH, owner = SakinahAudioCoordinator.OWNER_RUQYAH))
    }

    @Test
    fun `AudioFocus mapping assigns transient exclusive to Adhan and transient pause to Ruqyah and shorts`() {
        assertEquals(
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE,
            SakinahAudioCoordinator.focusGainTypeFor(AudioKind.ADHAN)
        )
        assertEquals(
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
            SakinahAudioCoordinator.focusGainTypeFor(AudioKind.RUQYAH)
        )
        assertEquals(
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
            SakinahAudioCoordinator.focusGainTypeFor(AudioKind.SHORT_REMINDER)
        )

        val adhanAttrs = SakinahAudioCoordinator.buildAudioAttributes(AudioKind.ADHAN)
        assertEquals(AudioAttributes.USAGE_ALARM, adhanAttrs.usage)
        val req = SakinahAudioCoordinator.buildAudioFocusRequest(
            kind = AudioKind.ADHAN,
            attributes = adhanAttrs,
            listener = AudioManager.OnAudioFocusChangeListener { }
        )
        assertEquals(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE, req.focusGain)
        assertFalse(req.willPauseWhenDucked())
        assertFalse(req.acceptsDelayedFocusGain())
    }

    @Test
    fun `SalawatRandomScheduler isWithinActiveWindow respects start and end bounds`() {
        val zone = ZoneId.of("UTC")
        val insideMs = LocalDateTime.of(2026, 6, 1, 14, 0).atZone(zone).toInstant().toEpochMilli()
        val beforeMs = LocalDateTime.of(2026, 6, 1, 3, 15).atZone(zone).toInstant().toEpochMilli()
        val afterMs = LocalDateTime.of(2026, 6, 1, 22, 30).atZone(zone).toInstant().toEpochMilli()

        assertTrue(SalawatRandomScheduler.isWithinActiveWindow(insideMs, zone, LocalTime.of(4, 30), 22))
        assertFalse(SalawatRandomScheduler.isWithinActiveWindow(beforeMs, zone, LocalTime.of(4, 30), 22))
        assertFalse(SalawatRandomScheduler.isWithinActiveWindow(afterMs, zone, LocalTime.of(4, 30), 22))
    }
}
