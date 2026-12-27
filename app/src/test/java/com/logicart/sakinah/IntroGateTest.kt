package com.logicart.sakinah

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.feature.intro.IntroTextLoader
import com.logicart.sakinah.feature.intro.IntroTypewriterTiming
import com.logicart.sakinah.main.AppLaunchGate
import com.logicart.sakinah.main.AppLaunchGateResolver
import com.logicart.sakinah.main.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IntroGateTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `resolver maps first launch, intro done, and existing user correctly`() {
        assertEquals(
            AppLaunchGate.INTRO,
            AppLaunchGateResolver.resolveInitial(onboardingCompleted = false, introCompleted = false)
        )
        assertEquals(
            AppLaunchGate.ONBOARDING,
            AppLaunchGateResolver.resolveInitial(onboardingCompleted = false, introCompleted = true)
        )
        assertEquals(
            AppLaunchGate.MAIN,
            AppLaunchGateResolver.resolveInitial(onboardingCompleted = true, introCompleted = false)
        )
        assertEquals(
            AppLaunchGate.MAIN,
            AppLaunchGateResolver.resolveInitial(onboardingCompleted = true, introCompleted = true)
        )
    }

    @Test
    fun `existing user skips intro and silently marks introCompleted true`() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("intro_existing.preferences_pb")
        }
        val repo = SettingsRepository(ds)
        repo.setOnboardingCompleted(true)
        assertFalse(repo.isIntroCompleted())

        val vm = MainViewModel(repo)
        val resolved = withTimeout(5_000L) {
            vm.launchGate.first { it != AppLaunchGate.LOADING }
        }

        assertEquals(AppLaunchGate.MAIN, resolved)
        withTimeout(5_000L) {
            repo.introCompleted.first { it }
        }
        assertTrue(repo.isIntroCompleted())
    }

    @Test
    fun `marking introCompleted during intro does not auto-dismiss until callback runs`() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("intro_first.preferences_pb")
        }
        val repo = SettingsRepository(ds)

        val vm = MainViewModel(repo)
        val resolved = withTimeout(5_000L) {
            vm.launchGate.first { it != AppLaunchGate.LOADING }
        }

        assertEquals(AppLaunchGate.INTRO, resolved)
        assertFalse(repo.isIntroCompleted())

        // Simulates full text reveal or tap-to-reveal while staying on IntroScreen.
        vm.markIntroCompleted()
        withTimeout(5_000L) {
            repo.introCompleted.first { it }
        }
        assertTrue(repo.isIntroCompleted())
        assertEquals(AppLaunchGate.INTRO, vm.launchGate.value)

        // Transition happens strictly via explicit callback (Skip / Continue).
        vm.onIntroFinished()
        assertEquals(AppLaunchGate.ONBOARDING, vm.launchGate.value)
    }

    @Test
    fun `after introCompleted is true next launch goes straight to onboarding`() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.newFile("intro_next.preferences_pb")
        }
        val repo = SettingsRepository(ds)
        repo.setIntroCompleted(true)

        val vm = MainViewModel(repo)
        val resolved = withTimeout(5_000L) {
            vm.launchGate.first { it != AppLaunchGate.LOADING }
        }

        assertEquals(AppLaunchGate.ONBOARDING, resolved)
    }

    @Test
    fun `intro assets exist, are non-empty, and typewriter stays within 10 to 14 seconds`() {
        listOf(
            "src/main/assets/${IntroTextLoader.ASSET_AR}",
            "src/main/assets/${IntroTextLoader.ASSET_EN}"
        ).forEach { path ->
            val text = File(path).readText(Charsets.UTF_8).trimEnd('\r', '\n')
            assertTrue("Empty intro asset: $path", text.isNotBlank())
            val charDelay = IntroTypewriterTiming.computeCharDelayMs(text)
            val totalMs = text.indices.sumOf { i ->
                IntroTypewriterTiming.delayAfterIndex(text, i, charDelay)
            }
            assertTrue(
                "Total duration for $path should be 10..14s, was ${totalMs}ms",
                totalMs in 9_500L..14_500L
            )
        }
    }
}
