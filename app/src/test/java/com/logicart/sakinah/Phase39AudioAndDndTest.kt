package com.logicart.sakinah

import android.media.AudioDeviceInfo
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.AudioOutputRouter
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.notifications.FocusModeHelper
import com.logicart.sakinah.feature.video.VideoAlarmActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Phase39AudioAndDndTest {

    private val projectRoot: File by lazy {
        var dir: File? = File(System.getProperty("user.dir") ?: ".")
        while (dir != null && !File(dir, "app/src/main").exists()) {
            dir = dir.parentFile
        }
        dir ?: File(".")
    }

    private fun readProjectFile(relativePath: String): String =
        File(projectRoot, relativePath).readText()

    // ─── Fix 1: Hardware Volume Unit & Static Tests ───

    @Test
    fun playbackVolumeConstantsAreFullUnityGain() {
        assertEquals(1f, AdhanPlayerService.PLAYBACK_VOLUME, 0f)
        assertEquals(1f, ReminderAudioService.PLAYBACK_VOLUME, 0f)
        assertEquals(1f, ShortAudioPlayer.PLAYBACK_VOLUME, 0f)
        assertEquals(1f, VideoAlarmActivity.PLAYBACK_VOLUME, 0f)
    }

    @Test
    fun internalVolumeUiAndStringsAreRemoved() {
        val settingsScreen = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/settings/SettingsScreen.kt")
        val settingsVm = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/settings/SettingsViewModel.kt")
        val settingsDialogs = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/settings/SettingsDialogs.kt")
        val perPrayerScreen = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/settings/PerPrayerSettingsScreen.kt")
        val enStrings = readProjectFile("app/src/main/res/values/strings.xml")
        val arStrings = readProjectFile("app/src/main/res/values-ar/strings.xml")

        assertFalse(settingsScreen.contains("settings_volume_item"))
        assertFalse(settingsScreen.contains("VolumeSliderBottomSheet"))
        assertFalse(settingsVm.contains("setAdhanVolume"))
        assertFalse(settingsVm.contains("adhanVolume"))
        assertFalse(settingsDialogs.contains("fun VolumeSliderBottomSheet"))
        assertFalse(perPrayerScreen.contains("per_prayer_volume_note"))

        for (key in listOf(
            "name=\"settings_volume\"",
            "name=\"settings_adhan_volume_value\"",
            "name=\"settings_adhan_volume_slider_title\"",
            "name=\"settings_adhan_volume_confirm\"",
            "name=\"settings_adhan_volume_cancel\"",
            "name=\"per_prayer_volume_note\""
        )) {
            assertFalse("EN strings should not contain $key", enStrings.contains(key))
            assertFalse("AR strings should not contain $key", arStrings.contains(key))
        }
    }

    @Test
    fun audioPlayersIgnoreSavedVolumeAndPreservePreferenceKey() {
        val prefKeys = readProjectFile("app/src/main/java/com/logicart/sakinah/core/data/prefs/PreferenceKeys.kt")
        val adhanService = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/AdhanPlayerService.kt")
        val reminderService = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/ReminderAudioService.kt")
        val shortPlayer = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/ShortAudioPlayer.kt")
        val videoActivity = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/video/VideoAlarmActivity.kt")

        // Keep legacy DataStore key defined (non-destructive)
        assertTrue(prefKeys.contains("val ADHAN_VOLUME = floatPreferencesKey(\"adhan_volume\")"))

        // No playback class reads saved internal volume
        assertFalse(adhanService.contains("getAdhanVolume"))
        assertFalse(reminderService.contains("getAdhanVolume"))
        assertFalse(videoActivity.contains("adhanVolume"))
        assertTrue(adhanService.contains("setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)"))
        assertTrue(reminderService.contains("setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)"))
        assertTrue(shortPlayer.contains("setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)"))
        assertTrue(videoActivity.contains("volumeControlStream = AudioManager.STREAM_ALARM"))
        assertTrue(videoActivity.contains("AudioAttributes.USAGE_ALARM"))
    }

    // ─── Fix 2: DND PRIORITY + setAlarmClock + Auto-Revert Unit & Static Tests ───

    @Test
    fun computeExtendedEndTimeMsExtendsWhenActiveAndReplacesWhenInactive() {
        val now = 1_000_000L
        val fifteenMin = 15 * 60_000L
        val thirtyMin = 30 * 60_000L

        // Inactive ignores stale existing end time
        assertEquals(
            now + fifteenMin,
            FocusModeHelper.computeExtendedEndTimeMs(
                nowEpochMs = now,
                existingEndTimeMs = now + thirtyMin,
                isActive = false,
                durationMinutes = 15
            )
        )
        // Active keeps longer existing window
        assertEquals(
            now + thirtyMin,
            FocusModeHelper.computeExtendedEndTimeMs(
                nowEpochMs = now,
                existingEndTimeMs = now + thirtyMin,
                isActive = true,
                durationMinutes = 15
            )
        )
        // Active extends when requested window is longer
        assertEquals(
            now + thirtyMin,
            FocusModeHelper.computeExtendedEndTimeMs(
                nowEpochMs = now,
                existingEndTimeMs = now + fifteenMin,
                isActive = true,
                durationMinutes = 30
            )
        )
    }

    @Test
    fun resolveDndEndDecisionCoversNoneRescheduleAndDeactivate() {
        val now = 2_000_000L
        assertEquals(
            FocusModeHelper.DndEndDecision.NONE,
            FocusModeHelper.resolveDndEndDecision(nowEpochMs = now, endTimeMs = 0L, isActive = false)
        )
        val early = FocusModeHelper.resolveDndEndDecision(
            nowEpochMs = now,
            endTimeMs = now + 120_000L,
            isActive = true
        )
        assertTrue(early is FocusModeHelper.DndEndDecision.RESCHEDULE_REMAINING)
        assertEquals(120_000L, (early as FocusModeHelper.DndEndDecision.RESCHEDULE_REMAINING).remainingMs)

        assertEquals(
            FocusModeHelper.DndEndDecision.DEACTIVATE,
            FocusModeHelper.resolveDndEndDecision(
                nowEpochMs = now,
                endTimeMs = now + 500L, // within 2s tolerance
                isActive = true
            )
        )
        assertEquals(
            FocusModeHelper.DndEndDecision.DEACTIVATE,
            FocusModeHelper.resolveDndEndDecision(
                nowEpochMs = now,
                endTimeMs = now - 60_000L,
                isActive = true
            )
        )
    }

    @Test
    fun dndUsesPriorityFilterSetAlarmClockAndSafetyNetsWithoutAirplaneMode() {
        val helper = readProjectFile("app/src/main/java/com/logicart/sakinah/core/notifications/FocusModeHelper.kt")
        val scheduler = readProjectFile("app/src/main/java/com/logicart/sakinah/core/notifications/FocusModeScheduler.kt")
        val startRx = readProjectFile("app/src/main/java/com/logicart/sakinah/core/notifications/FocusModeStartReceiver.kt")
        val endRx = readProjectFile("app/src/main/java/com/logicart/sakinah/core/notifications/FocusModeEndReceiver.kt")
        val app = readProjectFile("app/src/main/java/com/logicart/sakinah/app/SakinahApplication.kt")
        val boot = readProjectFile("app/src/main/java/com/logicart/sakinah/core/notifications/BootReceiver.kt")
        val timeChange = readProjectFile("app/src/main/java/com/logicart/sakinah/core/utils/TimeChangeReceiver.kt")
        val prefKeys = readProjectFile("app/src/main/java/com/logicart/sakinah/core/data/prefs/PreferenceKeys.kt")

        assertTrue(helper.contains("nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)"))
        assertFalse(helper.contains("nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)"))
        assertFalse(helper.contains("nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)"))
        assertTrue(helper.contains("restoreFilter: Int? = null"))
        assertTrue(prefKeys.contains("FOCUS_MODE_END_TIME_MS"))
        assertTrue(prefKeys.contains("FOCUS_MODE_PREV_FILTER"))
        assertTrue(scheduler.contains("setAlarmClock("))
        assertTrue(scheduler.contains("enforceAutoRevertIfExpired("))
        assertTrue(startRx.contains("setFocusModePrevFilter("))
        assertTrue(startRx.contains("setFocusModeEndTimeMs("))
        assertTrue(startRx.contains("scheduleEndAt("))
        assertTrue(endRx.contains("resolveDndEndDecision("))
        assertTrue(endRx.contains("clearFocusModeRuntimeState()"))
        assertTrue(app.contains("enforceAutoRevertIfExpired("))
        assertTrue(boot.contains("enforceAutoRevertIfExpired("))
        assertTrue(timeChange.contains("enforceAutoRevertIfExpired("))

        // No airplane mode tampering anywhere in Focus Mode files
        for (src in listOf(helper, scheduler, startRx, endRx)) {
            assertFalse(src.contains("AIRPLANE_MODE", ignoreCase = true))
        }
    }

    // ─── Fix 3: Headset Routing Unit & Static Tests ───

    @Test
    fun selectPreferredDeviceTypeHonorsPriorityOrder() {
        val fullPriority = listOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        )

        assertNull(AudioOutputRouter.selectPreferredDeviceType(emptyList(), fullPriority))
        assertNull(
            AudioOutputRouter.selectPreferredDeviceType(
                listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BUILTIN_EARPIECE),
                fullPriority
            )
        )
        assertEquals(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioOutputRouter.selectPreferredDeviceType(
                listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP),
                fullPriority
            )
        )
        assertEquals(
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioOutputRouter.selectPreferredDeviceType(
                listOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_USB_HEADSET),
                fullPriority
            )
        )
        assertEquals(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioOutputRouter.selectPreferredDeviceType(
                listOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET),
                fullPriority
            )
        )
    }

    @Test
    fun adhanServiceAndVideoActivityWireAudioOutputRouter() {
        val router = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/AudioOutputRouter.kt")
        val adhanService = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/AdhanPlayerService.kt")
        val videoActivity = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/video/VideoAlarmActivity.kt")

        assertTrue(router.contains("setPreferredDevice("))
        assertTrue(router.contains("AudioDeviceCallback"))
        assertTrue(router.contains("buildAttributes"))
        assertTrue(router.contains("normalizeAudioMode"))
        assertTrue(router.contains("applyRouting"))
        assertTrue(router.contains("TYPE_WIRED_HEADSET"))
        assertTrue(router.contains("TYPE_WIRED_HEADPHONES"))
        assertTrue(router.contains("TYPE_USB_HEADSET"))
        assertTrue(router.contains("TYPE_BLUETOOTH_A2DP"))
        assertTrue(router.contains("TYPE_BLUETOOTH_SCO"))
        assertTrue(router.contains("TYPE_BLE_HEADSET"))
        assertTrue(router.contains("TYPE_BLE_SPEAKER"))

        assertTrue(adhanService.contains("audioOutputRouter.applyRouting"))
        assertTrue(adhanService.contains("audioOutputRouter.registerListener"))
        assertTrue(adhanService.contains("audioOutputRouter.unregisterListener"))
        assertTrue(videoActivity.contains("audioOutputRouter.applyRouting"))
        assertTrue(videoActivity.contains("audioOutputRouter.registerListener"))
        assertTrue(videoActivity.contains("audioOutputRouter.unregisterListener"))
    }

    // ─── General Invariants ───

    @Test
    fun enAndArStringsParityAndPackPermissionsAndZeroTts() {
        val en = readProjectFile("app/src/main/res/values/strings.xml")
        val ar = readProjectFile("app/src/main/res/values-ar/strings.xml")
        val manifest = readProjectFile("app/src/main/AndroidManifest.xml")
        val regex = Regex("""<string\s+name="([^"]+)"""")
        val enKeys = regex.findAll(en).map { it.groupValues[1] }.toSet()
        val arKeys = regex.findAll(ar).map { it.groupValues[1] }.toSet()
        assertEquals("EN/AR string keys must match exactly", enKeys, arKeys)
        assertTrue(manifest.contains("android.permission.INTERNET"))
        assertTrue(manifest.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertFalse(en.contains("TextToSpeech"))
    }
}
