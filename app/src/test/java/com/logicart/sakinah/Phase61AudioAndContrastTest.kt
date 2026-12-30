package com.logicart.sakinah

import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import androidx.compose.ui.graphics.Color
import com.logicart.sakinah.core.audio.AudioOutputRouter
import com.logicart.sakinah.core.audio.VolumeKeySync
import com.logicart.sakinah.core.design.ArtColors
import com.logicart.sakinah.core.design.ArtMagenta
import com.logicart.sakinah.core.design.ArtMagentaDark
import com.logicart.sakinah.core.design.CreativeVioletDark
import com.logicart.sakinah.core.design.ErrorLogicDark
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.LogicColors
import com.logicart.sakinah.core.design.LogicCyan
import com.logicart.sakinah.core.design.LogicCyanDark
import com.logicart.sakinah.core.design.MutedGrayDark
import com.logicart.sakinah.core.design.MutedGrayDarker
import com.logicart.sakinah.core.design.PureWhite
import com.logicart.sakinah.core.design.SakinahGold
import com.logicart.sakinah.core.design.SakinahGoldDark
import com.logicart.sakinah.core.design.SakinahLimeDark
import com.logicart.sakinah.core.design.SakinahOrangeDark
import com.logicart.sakinah.core.design.SignalLimeDark
import com.logicart.sakinah.core.design.SurfaceLight
import com.logicart.sakinah.core.notifications.PrayerColors
import com.logicart.sakinah.core.prayer.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase61AudioAndContrastTest {

    private val projectRoot: File by lazy {
        var dir: File? = File(System.getProperty("user.dir") ?: ".")
        while (dir != null && !File(dir, "app/src/main").exists()) {
            dir = dir.parentFile
        }
        dir ?: File(".")
    }

    private fun readProjectFile(relativePath: String): String =
        File(projectRoot, relativePath).readText()

    // ─── WCAG 2.1 Contrast Math Helpers ───

    private fun relativeLuminance(c: Color): Double {
        fun channel(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        val bright = max(l1, l2)
        val dark = min(l1, l2)
        return (bright + 0.05) / (dark + 0.05)
    }

    // ─── Part 1: Exclusive Headset Routing Tests ───

    @Test
    fun buildAttributesSwitchesToUsageMediaWhenHeadsetConnectedAndUsageAlarmWhenDisconnected() {
        assertEquals(
            AudioAttributes.USAGE_MEDIA,
            AudioOutputRouter.computeUsageForPlayback(hasHeadset = true, forceMedia = false)
        )
        assertEquals(
            AudioAttributes.USAGE_ALARM,
            AudioOutputRouter.computeUsageForPlayback(hasHeadset = false, forceMedia = false)
        )
        assertEquals(
            AudioAttributes.USAGE_MEDIA,
            AudioOutputRouter.computeUsageForPlayback(hasHeadset = false, forceMedia = true)
        )

        val headsetAttrs = AudioOutputRouter.buildAttributesForPlayback(
            hasHeadset = true,
            contentType = AudioAttributes.CONTENT_TYPE_MUSIC,
            forceMedia = false
        )
        assertEquals(AudioAttributes.USAGE_MEDIA, headsetAttrs.usage)
        assertEquals(AudioAttributes.CONTENT_TYPE_MUSIC, headsetAttrs.contentType)

        val speakerAttrs = AudioOutputRouter.buildAttributesForPlayback(
            hasHeadset = false,
            contentType = AudioAttributes.CONTENT_TYPE_SPEECH,
            forceMedia = false
        )
        assertEquals(AudioAttributes.USAGE_ALARM, speakerAttrs.usage)
        assertEquals(AudioAttributes.CONTENT_TYPE_SPEECH, speakerAttrs.contentType)
    }

    @Test
    fun allAudioPlayersWireExclusiveRoutingAndAudioModeNormalization() {
        val adhan = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/AdhanPlayerService.kt")
        val video = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/video/VideoAlarmActivity.kt")
        val ruqyah = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/RuqyahPlayerService.kt")
        val reminder = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/ReminderAudioService.kt")
        val shortPlayer = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/ShortAudioPlayer.kt")

        for ((name, src) in listOf(
            "AdhanPlayerService" to adhan,
            "VideoAlarmActivity" to video,
            "RuqyahPlayerService" to ruqyah,
            "ReminderAudioService" to reminder,
            "ShortAudioPlayer" to shortPlayer
        )) {
            assertTrue("$name missing normalizeAudioMode", src.contains("normalizeAudioMode"))
            assertTrue("$name missing buildAttributes", src.contains("buildAttributes"))
            assertTrue("$name missing applyRouting", src.contains("applyRouting"))
        }

        // Verify hot-swap device listeners in foreground/activity players
        assertTrue(adhan.contains("registerListener"))
        assertTrue(adhan.contains("handleAudioRouteChanged"))
        assertTrue(video.contains("registerListener"))
        assertTrue(ruqyah.contains("registerListener"))
        assertTrue(reminder.contains("registerListener"))

        // Verify speaker fallback priority still works cleanly
        assertNull(AudioOutputRouter.selectPreferredDeviceType(listOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)))
    }

    // ─── Part 2: Hardware Volume Key Sync Tests ───

    @Test
    fun volumeKeySyncComputesProportionalAlarmVolumeWithinBounds() {
        assertEquals(0, VolumeKeySync.computeTargetAlarmVolume(0, mediaMax = 15, alarmMax = 7))
        assertEquals(7, VolumeKeySync.computeTargetAlarmVolume(15, mediaMax = 15, alarmMax = 7))
        assertEquals(4, VolumeKeySync.computeTargetAlarmVolume(8, mediaMax = 15, alarmMax = 7))
        assertEquals(7, VolumeKeySync.computeTargetAlarmVolume(99, mediaMax = 15, alarmMax = 7))
        assertEquals(0, VolumeKeySync.computeTargetAlarmVolume(-3, mediaMax = 15, alarmMax = 7))
        assertEquals(0, VolumeKeySync.computeTargetAlarmVolume(5, mediaMax = 0, alarmMax = 7))
    }

    @Test
    fun volumeKeySyncIsWiredAndCleanedUpInAllAlarmPlayers() {
        val syncSrc = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/VolumeKeySync.kt")
        val adhan = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/AdhanPlayerService.kt")
        val video = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/video/VideoAlarmActivity.kt")
        val reminder = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/ReminderAudioService.kt")
        val shortPlayer = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/ShortAudioPlayer.kt")

        assertTrue(syncSrc.contains("ContentObserver"))
        assertTrue(syncSrc.contains("Settings.System.CONTENT_URI"))
        assertTrue(syncSrc.contains("AudioManager.STREAM_MUSIC"))
        assertTrue(syncSrc.contains("AudioManager.STREAM_ALARM"))

        assertTrue(adhan.contains("volumeKeySync.start()"))
        assertTrue(adhan.contains("volumeKeySync.stop()"))
        assertTrue(video.contains("volumeKeySync.start()"))
        assertTrue(video.contains("volumeKeySync.stop()"))
        assertTrue(video.contains("volumeControlStream = AudioManager.STREAM_MUSIC"))
        assertTrue(video.contains("volumeControlStream = AudioManager.STREAM_ALARM"))
        assertTrue(reminder.contains("volumeKeySync.start()"))
        assertTrue(reminder.contains("volumeKeySync.stop()"))
        assertTrue(shortPlayer.contains("VolumeKeySync.getShared(appContext).start()"))
        assertTrue(shortPlayer.contains("VolumeKeySync.getShared(appContext).stop()"))
    }

    // ─── Part 3: Logic Mode Contrast (WCAG AA) & Art Mode Preservation Tests ───

    @Test
    fun allLogicModeDarkAccentsAndTokensMeetWcagAaOnPureWhite() {
        val bg = LogicColors.background
        assertEquals(PureWhite, bg)

        val mustPass45 = listOf(
            "textPrimary" to LogicColors.textPrimary,
            "textSecondary" to LogicColors.textSecondary,
            "textTertiary" to LogicColors.textTertiary,
            "accentPrimary" to LogicColors.accentPrimary,
            "accentSecondary" to LogicColors.accentSecondary,
            "accentWarm" to LogicColors.accentWarm,
            "accentGold" to LogicColors.accentGold,
            "accentViolet" to LogicColors.accentViolet,
            "accentSuccess" to LogicColors.accentSuccess,
            "accentMagenta" to LogicColors.accentMagenta,
            "accentCyan" to LogicColors.accentCyan,
            "accentLime" to LogicColors.accentLime,
            "dailyNameAccent" to LogicColors.dailyNameAccent,
            "LogicCyanDark" to LogicCyanDark,
            "SakinahOrangeDark" to SakinahOrangeDark,
            "SakinahGoldDark" to SakinahGoldDark,
            "SakinahLimeDark" to SakinahLimeDark,
            "SignalLimeDark" to SignalLimeDark,
            "CreativeVioletDark" to CreativeVioletDark,
            "ArtMagentaDark" to ArtMagentaDark,
            "MutedGrayDark" to MutedGrayDark,
            "MutedGrayDarker" to MutedGrayDarker,
            "ErrorLogicDark" to ErrorLogicDark
        )
        for ((label, color) in mustPass45) {
            val ratio = contrastRatio(color, bg)
            assertTrue(
                "$label contrast on PureWhite was %.2f:1 (expected >= 4.5:1)".format(ratio),
                ratio >= 4.5
            )
        }

        // Secondary text and all accents must also pass 4.5:1 on SurfaceLight cards
        for ((label, color) in listOf(
            "textSecondary on SurfaceLight" to LogicColors.textSecondary,
            "accentPrimary on SurfaceLight" to LogicColors.accentPrimary,
            "accentGold on SurfaceLight" to LogicColors.accentGold,
            "accentWarm on SurfaceLight" to LogicColors.accentWarm,
            "accentSuccess on SurfaceLight" to LogicColors.accentSuccess,
            "ErrorLogicDark on SurfaceLight" to ErrorLogicDark
        )) {
            val ratio = contrastRatio(color, SurfaceLight)
            assertTrue(
                "$label contrast was %.2f:1 (expected >= 4.5:1)".format(ratio),
                ratio >= 4.5
            )
        }

        // Button text on accentPrimary (PureWhite on LogicCyanDark) must pass 4.5:1
        val onAccentRatio = contrastRatio(LogicColors.onAccentPrimary, LogicColors.accentPrimary)
        assertTrue(
            "onAccentPrimary on accentPrimary was %.2f:1 (expected >= 4.5:1)".format(onAccentRatio),
            onAccentRatio >= 4.5
        )
    }

    @Test
    fun prayerColorsInLogicModeMeetWcagAaAndArtModeTokensAreUnchanged() {
        for (prayer in PrayerName.entries) {
            val logicColor = PrayerColors.colorFor(prayer, isArtMode = false)
            val ratio = contrastRatio(logicColor, PureWhite)
            assertTrue(
                "Prayer $prayer Logic Mode contrast was %.2f:1 (expected >= 4.5:1)".format(ratio),
                ratio >= 4.5
            )
        }

        // Verify Art Mode visual identity was NOT altered
        assertTrue(ArtColors.isArtMode)
        assertEquals(LogicBlack, ArtColors.background)
        assertEquals(ArtMagenta, ArtColors.accentPrimary)
        assertEquals(SakinahGold, ArtColors.accentGold)
        assertEquals(LogicCyan, ArtColors.accentCyan)
        assertEquals(PureWhite, ArtColors.onAccentPrimary)
    }

    @Test
    fun lightModeScreensDoNotUseNeonAccentsDirectlyForTextOrIcons() {
        val themeSrc = readProjectFile("app/src/main/java/com/logicart/sakinah/core/design/Theme.kt")
        val helpersSrc = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/knowledge/KnowledgeUiHelpers.kt")
        val tahqiqSrc = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/knowledge/TahqiqScreens.kt")
        val journeySrc = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/knowledge/JourneyScreens.kt")
        val qiblaSrc = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/qibla/QiblaScreen.kt")
        val qiblaCanvasSrc = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/qibla/QiblaCompassCanvas.kt")

        val logicSchemeSection = themeSrc.substringAfter("private val LogicColorScheme").substringBefore("private val LogicExtendedColors")
        assertTrue(logicSchemeSection.contains("primary = LogicCyanDark"))
        assertTrue(logicSchemeSection.contains("secondary = SignalLimeDark"))
        assertTrue(logicSchemeSection.contains("tertiary = SakinahOrangeDark"))
        assertTrue(logicSchemeSection.contains("error = ErrorLogicDark"))
        assertFalse(logicSchemeSection.contains("primary = LogicCyan\n"))

        assertFalse(helpersSrc.contains("import com.logicart.sakinah.core.design.SakinahGold"))
        assertFalse(helpersSrc.contains("import com.logicart.sakinah.core.design.LogicCyan"))
        assertFalse(tahqiqSrc.contains("import com.logicart.sakinah.core.design.SignalLime"))
        assertFalse(journeySrc.contains("import com.logicart.sakinah.core.design.SignalLime"))
        assertFalse(qiblaSrc.contains("import com.logicart.sakinah.core.design.SakinahGold"))
        assertFalse(qiblaCanvasSrc.contains("import com.logicart.sakinah.core.design.SakinahGold"))
    }
}
