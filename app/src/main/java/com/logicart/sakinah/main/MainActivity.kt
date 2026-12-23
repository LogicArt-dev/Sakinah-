package com.logicart.sakinah.main

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.logicart.sakinah.R
import com.logicart.sakinah.core.design.SakinahTheme
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.security.AppLockState
import com.logicart.sakinah.core.security.BiometricAuthManager
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import com.logicart.sakinah.feature.onboarding.OnboardingScreen
import com.logicart.sakinah.navigation.SakinahBottomBar
import com.logicart.sakinah.navigation.SakinahNavHost
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    @Inject
    lateinit var biometricAuthManager: BiometricAuthManager

    @Inject
    lateinit var appLockState: AppLockState

    private var isPromptShowing: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition {
            mainViewModel.onboardingCompleted.value == null ||
                mainViewModel.biometricEnabled.value == null
        }
        super.onCreate(savedInstanceState)
        NextPrayerWidgetProvider.requestUpdate(this)
        enableEdgeToEdge()
        setContent {
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val onboardingDone by mainViewModel.onboardingCompleted.collectAsStateWithLifecycle()
            val biometricEnabled by mainViewModel.biometricEnabled.collectAsStateWithLifecycle()
            val isUnlocked by appLockState.isUnlocked.collectAsStateWithLifecycle()
            val view = LocalView.current

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                val useDarkIcons = themeMode == ThemeMode.LOGIC
                controller.isAppearanceLightStatusBars = useDarkIcons
                controller.isAppearanceLightNavigationBars = useDarkIcons
            }

            val isLocked = onboardingDone == true && biometricEnabled == true && !isUnlocked

            LaunchedEffect(isLocked) {
                if (isLocked && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    triggerBiometricPrompt()
                }
            }

            SakinahTheme(mode = themeMode) {
                val gateReady = onboardingDone != null && biometricEnabled != null
                val gateState = when {
                    !gateReady -> GateState.LOADING
                    onboardingDone == false -> GateState.ONBOARDING
                    isLocked -> GateState.LOCKED
                    else -> GateState.MAIN
                }

                Crossfade(
                    targetState = gateState,
                    label = "app_entry_gate"
                ) { state ->
                    when (state) {
                        GateState.LOADING -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(SakinahThemeExt.colors.background)
                        )
                        GateState.ONBOARDING -> OnboardingScreen(
                            onOnboardingComplete = { /* State update drives transition */ }
                        )
                        GateState.LOCKED -> LockedScreen(
                            onUnlockClick = { triggerBiometricPrompt() }
                        )
                        GateState.MAIN -> {
                            val navController = rememberNavController()
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentRoute = navBackStackEntry?.destination?.route
                            val showBottomBar = currentRoute?.startsWith("coming_soon") != true &&
                                currentRoute?.startsWith("athkar_detail") != true &&
                                currentRoute?.startsWith("quran_surah") != true &&
                                currentRoute?.startsWith("quran_page") != true &&
                                currentRoute?.startsWith("quran_bookmarks") != true &&
                                currentRoute?.startsWith("quran_juz_list") != true &&
                                currentRoute?.startsWith("share_image") != true &&
                                currentRoute?.startsWith("qibla") != true

                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                containerColor = SakinahThemeExt.colors.background,
                                bottomBar = {
                                    if (showBottomBar) {
                                        SakinahBottomBar(navController)
                                    }
                                }
                            ) { padding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(padding)
                                ) {
                                    SakinahNavHost(navController)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val shouldLock = mainViewModel.onboardingCompleted.value == true &&
            mainViewModel.biometricEnabled.value == true &&
            !appLockState.isUnlocked.value
        if (shouldLock) {
            triggerBiometricPrompt()
        }
    }

    private fun triggerBiometricPrompt() {
        if (isPromptShowing || isFinishing || isDestroyed) return
        if (biometricAuthManager.checkAvailability() != BiometricAuthManager.Availability.AVAILABLE) {
            return
        }
        isPromptShowing = true
        biometricAuthManager.authenticate(
            activity = this,
            title = getString(R.string.biometric_prompt_title),
            subtitle = getString(R.string.biometric_prompt_subtitle),
            negativeButtonText = getString(R.string.biometric_prompt_cancel),
            onSuccess = {
                isPromptShowing = false
                appLockState.markUnlocked()
            },
            onError = { errorCode, _ ->
                isPromptShowing = false
                if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED
                ) {
                    finishAffinity()
                }
            }
        )
    }
}

private enum class GateState {
    LOADING,
    ONBOARDING,
    LOCKED,
    MAIN
}

@Composable
private fun LockedScreen(
    onUnlockClick: () -> Unit
) {
    val colors = SakinahThemeExt.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Fingerprint,
                contentDescription = stringResource(R.string.locked_screen_title),
                tint = colors.primaryAccent,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.locked_screen_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.locked_screen_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onUnlockClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryAccent,
                    contentColor = colors.background
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("locked_screen_unlock_button")
            ) {
                Text(text = stringResource(R.string.locked_screen_unlock))
            }
        }
    }
}
