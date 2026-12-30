package com.logicart.sakinah.main

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.logicart.sakinah.R
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.SakinahTheme
import com.logicart.sakinah.core.design.SakinahThemeExt
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.notifications.SukunDailyNotifier
import com.logicart.sakinah.core.packs.PackAutoDownloader
import com.logicart.sakinah.core.security.AppLockState
import com.logicart.sakinah.core.security.BiometricAuthManager
import com.logicart.sakinah.core.widget.NextPrayerWidgetProvider
import com.logicart.sakinah.feature.intro.IntroScreen
import com.logicart.sakinah.feature.onboarding.OnboardingScreen
import com.logicart.sakinah.navigation.SakinahBottomBar
import com.logicart.sakinah.navigation.SakinahNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    @Inject
    lateinit var biometricAuthManager: BiometricAuthManager

    @Inject
    lateinit var appLockState: AppLockState

    @Inject
    lateinit var packAutoDownloader: PackAutoDownloader

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private var isPromptShowing: Boolean = false
    private var pendingNavRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition {
            mainViewModel.launchGate.value == AppLaunchGate.LOADING ||
                mainViewModel.biometricEnabled.value == null
        }
        super.onCreate(savedInstanceState)
        pendingNavRoute = intent?.getStringExtra(SukunDailyNotifier.EXTRA_NAVIGATE_ROUTE)
        NextPrayerWidgetProvider.requestUpdate(this)
        lifecycleScope.launch {
            if (runCatching { settingsRepository.onboardingCompleted.first() }.getOrDefault(false)) {
                runCatching { packAutoDownloader.checkAndAutoDownload() }
            }
        }
        enableEdgeToEdge()
        setContent {
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val launchGate by mainViewModel.launchGate.collectAsStateWithLifecycle()
            val appLanguage by mainViewModel.appLanguage.collectAsStateWithLifecycle()
            val biometricEnabled by mainViewModel.biometricEnabled.collectAsStateWithLifecycle()
            val isUnlocked by appLockState.isUnlocked.collectAsStateWithLifecycle()
            val view = LocalView.current

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                val useDarkIcons = themeMode == ThemeMode.LOGIC && launchGate != AppLaunchGate.INTRO
                controller.isAppearanceLightStatusBars = useDarkIcons
                controller.isAppearanceLightNavigationBars = useDarkIcons
            }

            val isLocked = launchGate == AppLaunchGate.MAIN && biometricEnabled == true && !isUnlocked

            LaunchedEffect(isLocked) {
                if (isLocked && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    triggerBiometricPrompt()
                }
            }

            SakinahTheme(mode = themeMode) {
                val activeFontFamily = MaterialTheme.typography.headlineLarge.fontFamily
                SideEffect {
                    Log.d("SakinahFont", "Typography: $activeFontFamily")
                }

                // Smooth 300ms theme transition without resetting NavController state
                val themeAlpha = remember { Animatable(1f) }
                LaunchedEffect(themeMode) {
                    themeAlpha.snapTo(0.82f)
                    themeAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                    )
                }
                val animatedBackground by animateColorAsState(
                    targetValue = SakinahThemeExt.tokens.background,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                    label = "theme_bg_crossfade"
                )

                val gateReady = launchGate != AppLaunchGate.LOADING && biometricEnabled != null
                val gateState = when {
                    !gateReady -> GateState.LOADING
                    launchGate == AppLaunchGate.INTRO -> GateState.INTRO
                    launchGate == AppLaunchGate.ONBOARDING -> GateState.ONBOARDING
                    isLocked -> GateState.LOCKED
                    else -> GateState.MAIN
                }

                Crossfade(
                    targetState = gateState,
                    animationSpec = tween(durationMillis = 300),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(animatedBackground)
                        .graphicsLayer { alpha = themeAlpha.value },
                    label = "app_entry_gate"
                ) { state ->
                    when (state) {
                        GateState.LOADING -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(animatedBackground)
                        )
                        GateState.INTRO -> IntroScreen(
                            appLanguage = appLanguage,
                            onMarkCompleted = { mainViewModel.markIntroCompleted() },
                            onComplete = { mainViewModel.onIntroFinished() }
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
                            val targetDeepLink = pendingNavRoute
                            LaunchedEffect(targetDeepLink) {
                                if (!targetDeepLink.isNullOrBlank()) {
                                    navController.navigate(targetDeepLink) {
                                        launchSingleTop = true
                                    }
                                    pendingNavRoute = null
                                }
                            }
                            val showBottomBar = currentRoute?.startsWith("athkar_detail") != true &&
                                currentRoute?.startsWith("quran_surah") != true &&
                                currentRoute?.startsWith("quran_page") != true &&
                                currentRoute?.startsWith("quran_bookmarks") != true &&
                                currentRoute?.startsWith("quran_juz_list") != true &&
                                currentRoute?.startsWith("share_image") != true &&
                                currentRoute?.startsWith("qibla") != true &&
                                currentRoute?.startsWith("hadith_") != true &&
                                currentRoute?.startsWith("stories_list") != true &&
                                currentRoute?.startsWith("story/") != true &&
                                currentRoute?.startsWith("islamic_info") != true &&
                                currentRoute?.startsWith("duas") != true &&
                                currentRoute?.startsWith("dua_detail") != true &&
                                currentRoute?.startsWith("history") != true &&
                                currentRoute?.startsWith("knowledge_hub") != true &&
                                currentRoute?.startsWith("tadabbur_") != true &&
                                currentRoute?.startsWith("tahqiq_") != true &&
                                currentRoute?.startsWith("journey_") != true &&
                                currentRoute?.startsWith("waqfa_") != true &&
                                currentRoute?.startsWith("knowledge_card") != true &&
                                currentRoute?.startsWith("sukun_list") != true &&
                                currentRoute?.startsWith("sukun_detail") != true &&
                                currentRoute?.startsWith("content_management") != true

                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                containerColor = animatedBackground,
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = intent.getStringExtra(SukunDailyNotifier.EXTRA_NAVIGATE_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingNavRoute = route
        }
    }

    override fun onResume() {
        super.onResume()
        val shouldLock = mainViewModel.launchGate.value == AppLaunchGate.MAIN &&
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
    INTRO,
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
