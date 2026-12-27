package com.logicart.sakinah

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.logicart.sakinah.core.audio.AdhanCompletionAction
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.AudioKind
import com.logicart.sakinah.core.audio.SakinahAudioCoordinator
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.audio.StartDecision
import com.logicart.sakinah.core.data.prefs.PerPrayerSettings
import com.logicart.sakinah.core.data.prefs.PreferenceKeys
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.PrayerNotifier
import com.logicart.sakinah.core.notifications.SalawatRandomScheduler
import com.logicart.sakinah.core.prayer.PrayerEngine
import com.logicart.sakinah.core.prayer.PrayerName
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase44DuaAfterAdhanTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun readProjectFile(path: String): String {
        val candidates = listOf(File(path), File("../$path"))
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Project file not found: $path (cwd=${File(".").absolutePath})")
        return file.readText()
    }

    private fun projectFile(path: String): File {
        val candidates = listOf(File(path), File("../$path"))
        return candidates.firstOrNull { it.exists() }
            ?: File(path)
    }

    private fun createDataStoreAndRepo(scope: TestScope): Pair<DataStore<Preferences>, SettingsRepository> {
        val file = tempFolder.newFile("phase44_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { file }
        )
        return dataStore to SettingsRepository(dataStore)
    }

    private class FakeBridge : SakinahAudioCoordinator.CoordinatorBridge {
        var pauseRuqyahCount = 0
        var resumeRuqyahCount = 0
        var stopShortsCount = 0
        var salawatTriggeredCount = 0

        override fun pauseRuqyah() { pauseRuqyahCount++ }
        override fun resumeRuqyah() { resumeRuqyahCount++ }
        override fun stopShorts() { stopShortsCount++ }
        override fun triggerSalawatNow() { salawatTriggeredCount++ }
    }

    @Test
    fun `bundled dua_after_adhan asset exists and is valid non-empty MP3`() {
        val asset = projectFile("app/src/main/assets/${AdhanPlayerService.DUA_AFTER_ADHAN_ASSET_PATH}")
        assertTrue("Missing asset: ${asset.path}", asset.exists())
        assertTrue("Asset unexpectedly small: ${asset.length()} bytes", asset.length() > 500_000L)
        val header = asset.inputStream().use { input ->
            val buf = ByteArray(3)
            input.read(buf)
            buf
        }
        val isId3 = header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() &&
            header[2] == '3'.code.toByte()
        val isMpegSync = (header[0].toInt() and 0xFF) == 0xFF &&
            (header[1].toInt() and 0xE0) == 0xE0
        assertTrue("File does not start with valid MP3/ID3 header", isId3 || isMpegSync)
    }

    @Test
    fun `duaAfterAdhanEnabled defaults to false and decodes legacy JSON safely`() =
        runTest(UnconfinedTestDispatcher()) {
            val json = Json { ignoreUnknownKeys = true }
            val legacyJson = """{"adhan_enabled":true,"muezzin_id":"warda","notification_enabled":true}"""
            val decoded = json.decodeFromString<PerPrayerSettings>(legacyJson)
            assertTrue(decoded.adhanEnabled)
            assertEquals("warda", decoded.muezzinId)
            assertFalse("Legacy JSON without field must default to false", decoded.duaAfterAdhanEnabled)

            val (dataStore, repo) = createDataStoreAndRepo(this)
            dataStore.edit { prefs ->
                prefs[PreferenceKeys.PRAYER_SETTINGS_MIGRATED] = true
                prefs[PreferenceKeys.PRAYER_SETTINGS_FAJR] = legacyJson
            }
            assertFalse(repo.getPerPrayerSettings(PrayerName.FAJR).duaAfterAdhanEnabled)
        }

    @Test
    fun `duaAfterAdhanEnabled persists independently per prayer`() =
        runTest(UnconfinedTestDispatcher()) {
            val (_, repo) = createDataStoreAndRepo(this)
            repo.setPerPrayerSettings(
                PrayerName.FAJR,
                PerPrayerSettings(adhanEnabled = true, duaAfterAdhanEnabled = true)
            )
            repo.setPerPrayerSettings(
                PrayerName.DHUHR,
                PerPrayerSettings(adhanEnabled = true, duaAfterAdhanEnabled = false)
            )
            assertTrue(repo.getPerPrayerSettings(PrayerName.FAJR).duaAfterAdhanEnabled)
            assertFalse(repo.getPerPrayerSettings(PrayerName.DHUHR).duaAfterAdhanEnabled)
            assertFalse(repo.getPerPrayerSettings(PrayerName.ASR).duaAfterAdhanEnabled)
            assertFalse(repo.getPerPrayerSettings(PrayerName.MAGHRIB).duaAfterAdhanEnabled)
            assertFalse(repo.getPerPrayerSettings(PrayerName.ISHA).duaAfterAdhanEnabled)
        }

    @Test
    fun `resolveCompletionAction chains seamlessly only when enabled, asset available, non-preview, and not already played`() {
        assertEquals(
            AdhanCompletionAction.PLAY_DUA,
            AdhanPlayerService.resolveCompletionAction(
                previewMode = false,
                duaAfterAdhanEnabled = true,
                duaAssetAvailable = true,
                duaAlreadyPlayed = false
            )
        )
        assertEquals(
            AdhanCompletionAction.STOP,
            AdhanPlayerService.resolveCompletionAction(
                previewMode = true,
                duaAfterAdhanEnabled = true,
                duaAssetAvailable = true,
                duaAlreadyPlayed = false
            )
        )
        assertEquals(
            AdhanCompletionAction.STOP,
            AdhanPlayerService.resolveCompletionAction(
                previewMode = false,
                duaAfterAdhanEnabled = false,
                duaAssetAvailable = true,
                duaAlreadyPlayed = false
            )
        )
        assertEquals(
            AdhanCompletionAction.STOP,
            AdhanPlayerService.resolveCompletionAction(
                previewMode = false,
                duaAfterAdhanEnabled = true,
                duaAssetAvailable = false,
                duaAlreadyPlayed = false
            )
        )
        assertEquals(
            AdhanCompletionAction.STOP,
            AdhanPlayerService.resolveCompletionAction(
                previewMode = false,
                duaAfterAdhanEnabled = true,
                duaAssetAvailable = true,
                duaAlreadyPlayed = true
            )
        )
    }

    @Test
    fun `computeDuaSafetyTimeoutMs adds 10s buffer and falls back safely for non-positive duration`() {
        assertEquals(40_192L, AdhanPlayerService.computeDuaSafetyTimeoutMs(30_192L))
        assertEquals(
            AdhanPlayerService.DEFAULT_DUA_FALLBACK_DURATION_MS + AdhanPlayerService.DUA_SAFETY_BUFFER_MS,
            AdhanPlayerService.computeDuaSafetyTimeoutMs(0L)
        )
    }

    @Test
    fun `coordinator keeps ADHAN active during video-to-dua handoff and resumes Ruqyah only after dua finishes`() =
        runTest(UnconfinedTestDispatcher()) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val (_, repo) = createDataStoreAndRepo(this)
            val bridge = FakeBridge()
            val coordinator = SakinahAudioCoordinator(
                context = context,
                settingsRepository = repo,
                salawatRandomScheduler = SalawatRandomScheduler(context, repo, PrayerEngine()),
                prayerNotifier = PrayerNotifier(context),
                bridge = bridge,
                salawatEligibilityCheck = { true },
                dispatcher = UnconfinedTestDispatcher()
            )

            // 1. Ruqyah is playing
            assertEquals(
                StartDecision.START,
                coordinator.requestStart(AudioKind.RUQYAH, owner = SakinahAudioCoordinator.OWNER_RUQYAH)
            )
            // 2. Video Adhan preempts Ruqyah
            assertEquals(
                StartDecision.PAUSE_CURRENT,
                coordinator.requestStart(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_VIDEO_ADHAN)
            )
            assertEquals(1, bridge.pauseRuqyahCount)
            assertTrue(coordinator.isPausedByAdhan)

            // 3. Salawat arrives during Adhan -> suppressed & deferred
            assertFalse(coordinator.preCheckShortStart(ShortKind.SALAWAT))
            assertTrue(coordinator.hasDeferredSalawat)

            // 4. Video finishes and transfers ADHAN ownership to AdhanPlayerService for dua
            assertEquals(
                StartDecision.START,
                coordinator.requestStart(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE)
            )
            // Stale onFinished from VideoAlarmActivity must NOT end ADHAN or resume Ruqyah
            coordinator.onFinished(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_VIDEO_ADHAN)
            assertEquals(AudioKind.ADHAN, coordinator.activeKind.value)
            assertTrue(coordinator.isPausedByAdhan)
            assertEquals(0, bridge.resumeRuqyahCount)
            assertEquals(0, bridge.salawatTriggeredCount)

            // 5. Short reminder during dua is still suppressed
            assertEquals(
                StartDecision.SUPPRESS,
                coordinator.requestStart(AudioKind.SHORT_REMINDER, ShortKind.SALAWAT)
            )
            assertEquals(0, bridge.resumeRuqyahCount)

            // 6. Dua finishes -> Ruqyah resumes once and ADHAN clears
            coordinator.onFinished(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE)
            assertNull(coordinator.activeKind.value)
            assertEquals(1, bridge.resumeRuqyahCount)
        }

    @Test
    fun `coordinator dispatches deferred Salawat only after chained dua finishes`() =
        runTest(UnconfinedTestDispatcher()) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val (_, repo) = createDataStoreAndRepo(this)
            val bridge = FakeBridge()
            val coordinator = SakinahAudioCoordinator(
                context = context,
                settingsRepository = repo,
                salawatRandomScheduler = SalawatRandomScheduler(context, repo, PrayerEngine()),
                prayerNotifier = PrayerNotifier(context),
                bridge = bridge,
                salawatEligibilityCheck = { true },
                dispatcher = UnconfinedTestDispatcher()
            )

            coordinator.requestStart(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE)
            assertEquals(
                StartDecision.SUPPRESS,
                coordinator.requestStart(AudioKind.SHORT_REMINDER, ShortKind.SALAWAT)
            )
            assertTrue(coordinator.hasDeferredSalawat)
            assertEquals(0, bridge.salawatTriggeredCount)

            // While dua plays under same OWNER_ADHAN_SERVICE, still suppressed
            assertFalse(coordinator.preCheckShortStart(ShortKind.SALAWAT))
            assertEquals(0, bridge.salawatTriggeredCount)

            // Once dua completes, onFinished dispatches deferred Salawat exactly once
            coordinator.onFinished(AudioKind.ADHAN, owner = SakinahAudioCoordinator.OWNER_ADHAN_SERVICE)
            assertEquals(1, bridge.salawatTriggeredCount)
        }

    @Test
    fun `EN and AR notification and MediaSession metadata strings match exact Phase 44 spec`() {
        val enStrings = readProjectFile("app/src/main/res/values/strings.xml")
        val arStrings = readProjectFile("app/src/main/res/values-ar/strings.xml")

        assertTrue(enStrings.contains("""<string name="dua_after_adhan_title">Dua after Prayer</string>"""))
        assertTrue(enStrings.contains("""<string name="dua_after_adhan_reciter">Sheikh Muhammad Metwalli Al-Sha\'rawi</string>"""))
        assertTrue(arStrings.contains("""<string name="dua_after_adhan_title">دعاء بعد الصلاة</string>"""))
        assertTrue(arStrings.contains("""<string name="dua_after_adhan_reciter">الشيخ محمد متولي الشعراوي</string>"""))

        listOf(
            "per_prayer_dua_after_adhan_card_title",
            "per_prayer_dua_after_adhan_toggle",
            "per_prayer_dua_after_adhan_subtitle",
            "per_prayer_dua_after_adhan_unavailable"
        ).forEach { key ->
            assertTrue("Missing EN $key", enStrings.contains("""name="$key""""))
            assertTrue("Missing AR $key", arStrings.contains("""name="$key""""))
        }
    }

    @Test
    fun `AdhanPlayerService and VideoAlarmActivity wire seamless dua chaining, in-place notification, and MediaSession`() {
        val adhanService = readProjectFile("app/src/main/java/com/logicart/sakinah/core/audio/AdhanPlayerService.kt")
        val videoActivity = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/video/VideoAlarmActivity.kt")
        val perPrayerScreen = readProjectFile("app/src/main/java/com/logicart/sakinah/feature/settings/PerPrayerSettingsScreen.kt")

        assertTrue(adhanService.contains("ACTION_PLAY_DUA_AFTER_ADHAN"))
        assertTrue(adhanService.contains("MediaSessionCompat"))
        assertTrue(adhanService.contains("METADATA_KEY_TITLE"))
        assertTrue(adhanService.contains("METADATA_KEY_ARTIST"))
        assertTrue(adhanService.contains("setOnlyAlertOnce(true)"))
        assertTrue(adhanService.contains("CONTENT_TYPE_SPEECH"))
        assertTrue(adhanService.contains("USAGE_ALARM"))
        assertTrue(adhanService.contains("setVolume(PLAYBACK_VOLUME, PLAYBACK_VOLUME)"))
        assertTrue(adhanService.contains("updateNotificationInPlace("))
        assertTrue(adhanService.contains("chainToDuaPlayback("))

        assertTrue(videoActivity.contains("handleVideoCompleted("))
        assertTrue(videoActivity.contains("AdhanPlayerService.startDuaIntent("))
        assertTrue(videoActivity.contains("handedOffToDua"))
        assertTrue(videoActivity.contains("completionHandled.compareAndSet(false, true)"))

        assertTrue(perPrayerScreen.contains("per_prayer_dua_after_adhan_switch"))
        assertTrue(perPrayerScreen.contains("per_prayer_dua_after_adhan_unavailable"))
        assertTrue(perPrayerScreen.contains("per_prayer_dua_after_adhan_subtitle"))
    }
}
