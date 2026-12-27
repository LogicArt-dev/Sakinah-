package com.logicart.sakinah.feature.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logicart.sakinah.R
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.design.ArtMagenta
import com.logicart.sakinah.core.design.CairoFamily
import com.logicart.sakinah.core.design.CircuitGray
import com.logicart.sakinah.core.design.CreativeViolet
import com.logicart.sakinah.core.design.CyberNavy
import com.logicart.sakinah.core.design.LogicBlack
import com.logicart.sakinah.core.design.LogicCyan
import com.logicart.sakinah.core.design.PureWhite
import com.logicart.sakinah.core.design.QuranFontFamily
import com.logicart.sakinah.core.design.SakinahGold
import com.logicart.sakinah.core.design.SakinahTheme
import com.logicart.sakinah.core.design.SignalLime
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.notifications.PrayerNotifier
import com.logicart.sakinah.core.notifications.PrePrayerContentLoader
import com.logicart.sakinah.core.notifications.PrePrayerEntry
import com.logicart.sakinah.core.notifications.PrePrayerSelection
import com.logicart.sakinah.core.ui.isArabicLocale
import com.logicart.sakinah.main.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import kotlin.math.cos
import kotlin.math.sin

@AndroidEntryPoint
class PrePrayerReminderActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private var stopReceiverRegistered = false
    private val launchArgsState = mutableStateOf<PrePrayerLaunchArgs?>(null)

    private val stopBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ReminderAudioService.ACTION_PRE_PRAYER_STOP_REQUESTED) {
                Timber.d("PrePrayerReminderActivity received stop broadcast; finishing")
                cancelNotificationOnly()
                if (!isFinishing) {
                    finish()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        configureLockscreenFlags()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        registerStopReceiver()

        launchArgsState.value = parseExtras(intent)

        setContent {
            val args = launchArgsState.value ?: parseExtras(intent)
            val entry = remember(args.prayerName, args.isFriday) {
                PrePrayerContentLoader.getEntry(this, args.prayerName, args.isFriday)
            }
            var selection by remember(args.prayerName, args.isFriday, args.targetPrayerTimeMs) {
                mutableStateOf<PrePrayerSelection?>(null)
            }
            LaunchedEffect(args.prayerName, args.isFriday, args.targetPrayerTimeMs) {
                selection = settingsRepository.nextPrePrayerSelection(entry.prayerKey, entry)
            }

            val themeMode by settingsRepository.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.ART
            )
            val dailyIstighfarCount by settingsRepository.istighfarDailyCount.collectAsStateWithLifecycle(
                initialValue = 0
            )
            val scope = rememberCoroutineScope()
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }

            SakinahTheme(mode = themeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PrePrayerReminderScreen(
                        themeMode = themeMode,
                        entry = entry,
                        selection = selection ?: PrePrayerSelection(),
                        prayerName = args.prayerName,
                        isFriday = args.isFriday,
                        minutesBefore = args.minutesBefore,
                        targetPrayerTimeMs = args.targetPrayerTimeMs,
                        accentColor = if (args.accentColorArgb != 0) Color(args.accentColorArgb) else SakinahGold,
                        dailyIstighfarCount = dailyIstighfarCount,
                        onIncrementIstighfar = {
                            scope.launch {
                                settingsRepository.incrementIstighfarDailyCount()
                            }
                        },
                        onStopAudio = {
                            runCatching { stopService(Intent(this, ReminderAudioService::class.java)) }
                            cancelNotificationOnly()
                        },
                        onOpenApp = {
                            stopServiceAndCancelNotification()
                            val openIntent = Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                            startActivity(openIntent)
                            finish()
                        },
                        onClose = {
                            stopServiceAndCancelNotification()
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureLockscreenFlags()
        launchArgsState.value = parseExtras(intent)
    }

    override fun onDestroy() {
        if (stopReceiverRegistered) {
            runCatching { unregisterReceiver(stopBroadcastReceiver) }
            stopReceiverRegistered = false
        }
        super.onDestroy()
    }

    private fun registerStopReceiver() {
        if (stopReceiverRegistered) return
        val filter = IntentFilter(ReminderAudioService.ACTION_PRE_PRAYER_STOP_REQUESTED)
        ContextCompat.registerReceiver(
            this,
            stopBroadcastReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        stopReceiverRegistered = true
    }

    private fun cancelNotificationOnly() {
        val args = launchArgsState.value ?: parseExtras(intent)
        val notifId = if (args.notificationId > 0) {
            args.notificationId
        } else {
            PrayerNotifier.prePrayerNotificationId(args.prayerName)
        }
        runCatching { NotificationManagerCompat.from(this).cancel(notifId) }
    }

    private fun stopServiceAndCancelNotification() {
        runCatching { stopService(Intent(this, ReminderAudioService::class.java)) }
        cancelNotificationOnly()
    }

    private fun configureLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    data class PrePrayerLaunchArgs(
        val prayerName: String,
        val previousPrayerName: String,
        val minutesBefore: Int,
        val targetPrayerTimeMs: Long,
        val assetPath: String,
        val accentColorArgb: Int,
        val isFriday: Boolean,
        val notificationId: Int
    )

    companion object {
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PREVIOUS_PRAYER_NAME = "extra_previous_prayer_name"
        const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
        const val EXTRA_TARGET_TIME_MS = "extra_target_time_ms"
        const val EXTRA_ASSET_PATH = "extra_asset_path"
        const val EXTRA_COLOR = "extra_color"
        const val EXTRA_IS_FRIDAY = "extra_is_friday"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

        fun parseExtras(
            intent: Intent?,
            nowMs: Long = System.currentTimeMillis()
        ): PrePrayerLaunchArgs {
            val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME)
                ?.takeIf { it.isNotBlank() } ?: "FAJR"
            val isFriday = intent?.getBooleanExtra(EXTRA_IS_FRIDAY, false) ?: false
            val previousPrayerName = intent?.getStringExtra(EXTRA_PREVIOUS_PRAYER_NAME)
                ?.takeIf { it.isNotBlank() }
                ?: PrePrayerContentLoader.previousPrayerName(prayerName, isFriday)
            val minutesBefore = (intent?.getIntExtra(EXTRA_MINUTES_BEFORE, 15) ?: 15).coerceAtLeast(1)
            val targetPrayerTimeMs = intent?.getLongExtra(
                EXTRA_TARGET_TIME_MS,
                nowMs + minutesBefore * 60_000L
            ) ?: (nowMs + minutesBefore * 60_000L)
            val assetPath = intent?.getStringExtra(EXTRA_ASSET_PATH).orEmpty()
            val accentColorArgb = intent?.getIntExtra(EXTRA_COLOR, 0) ?: 0
            val notificationId = intent?.getIntExtra(EXTRA_NOTIFICATION_ID, -1) ?: -1
            return PrePrayerLaunchArgs(
                prayerName = prayerName,
                previousPrayerName = previousPrayerName,
                minutesBefore = minutesBefore,
                targetPrayerTimeMs = targetPrayerTimeMs,
                assetPath = assetPath,
                accentColorArgb = accentColorArgb,
                isFriday = isFriday,
                notificationId = notificationId
            )
        }

        fun createIntent(
            context: Context,
            prayerName: String,
            previousPrayerName: String,
            minutesBefore: Int,
            targetPrayerTimeMs: Long,
            assetPath: String,
            colorArgb: Int,
            isFriday: Boolean,
            notificationId: Int = -1
        ): Intent {
            return Intent(context, PrePrayerReminderActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_PRAYER_NAME, prayerName)
                putExtra(EXTRA_PREVIOUS_PRAYER_NAME, previousPrayerName)
                putExtra(EXTRA_MINUTES_BEFORE, minutesBefore)
                putExtra(EXTRA_TARGET_TIME_MS, targetPrayerTimeMs)
                putExtra(EXTRA_ASSET_PATH, assetPath)
                putExtra(EXTRA_COLOR, colorArgb)
                putExtra(EXTRA_IS_FRIDAY, isFriday)
                if (notificationId > 0) {
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                }
            }
        }
    }
}

@Composable
private fun PrePrayerReminderScreen(
    themeMode: ThemeMode,
    entry: PrePrayerEntry,
    selection: PrePrayerSelection,
    prayerName: String,
    isFriday: Boolean,
    minutesBefore: Int,
    targetPrayerTimeMs: Long,
    accentColor: Color,
    dailyIstighfarCount: Int,
    onIncrementIstighfar: () -> Unit,
    onStopAudio: () -> Unit,
    onOpenApp: () -> Unit,
    onClose: () -> Unit
) {
    val view = LocalView.current
    val isArabic = isArabicLocale()

    val verses = remember(entry) { entry.effectiveVerses() }
    val hadiths = remember(entry) { entry.effectiveHadiths() }
    val duas = remember(entry) { entry.effectiveDuas() }
    val adhkar = remember(entry) { entry.effectiveAdhkar() }
    val nudges = remember(entry) { entry.effectiveNudges() }

    val activeVerse = verses.getOrNull(selection.verseIndex % verses.size.coerceAtLeast(1))
    val activeHadith = hadiths.getOrNull(selection.hadithIndex % hadiths.size.coerceAtLeast(1))
    val activeDua = duas.getOrNull(selection.duaIndex % duas.size.coerceAtLeast(1))

    var dhikrIndex by remember(selection.dhikrIndex, adhkar.size) {
        mutableIntStateOf(if (adhkar.isNotEmpty()) selection.dhikrIndex % adhkar.size else 0)
    }
    val activeDhikr = adhkar.getOrNull(dhikrIndex)

    var sessionDhikrCount by remember(dhikrIndex) { mutableIntStateOf(0) }
    var selectedTarget by remember(activeDhikr) {
        mutableIntStateOf((activeDhikr?.count ?: entry.defaultTarget).coerceAtLeast(1))
    }

    var nudgeIndex by remember(selection.nudgeIndex, nudges.size) {
        mutableIntStateOf(if (nudges.isNotEmpty()) selection.nudgeIndex % nudges.size else 0)
    }

    var remainingMs by remember(targetPrayerTimeMs) {
        mutableLongStateOf((targetPrayerTimeMs - System.currentTimeMillis()).coerceAtLeast(0L))
    }
    var showCountdownRing by remember { mutableStateOf(false) }

    // Staggered card reveal
    var revealStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        for (step in 1..5) {
            revealStep = step
            delay(95L)
        }
    }

    // Rotate subtle nudge line every 9 seconds
    LaunchedEffect(nudges.size) {
        if (nudges.size > 1) {
            while (true) {
                delay(9_000L)
                nudgeIndex = (nudgeIndex + 1) % nudges.size
            }
        }
    }

    // Live 1-second countdown
    LaunchedEffect(targetPrayerTimeMs) {
        while (true) {
            val nextRemaining = (targetPrayerTimeMs - System.currentTimeMillis()).coerceAtLeast(0L)
            remainingMs = nextRemaining
            if (nextRemaining <= 0L) {
                delay(3_000L)
                onClose()
                break
            }
            delay(1_000L)
        }
    }

    // Ambient calm breathing & twinkling animations
    val infiniteTransition = rememberInfiniteTransition(label = "pre_prayer_ambient")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "countdown_pulse"
    )
    val twinklePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_twinkle"
    )

    val backgroundBrush = if (themeMode == ThemeMode.ART) {
        Brush.verticalGradient(
            colors = listOf(ArtMagenta, CreativeViolet, LogicBlack)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(CyberNavy, CircuitGray, LogicBlack)
        )
    }
    val ornamentTint = if (themeMode == ThemeMode.ART) PureWhite else LogicCyan
    val brandAccent = if (themeMode == ThemeMode.ART) SakinahGold else LogicCyan

    val titleText = when {
        prayerName.equals("DHUHR", ignoreCase = true) && isFriday ->
            stringResource(R.string.pre_prayer_title_jumuah)
        prayerName.equals("QIYAM", ignoreCase = true) ->
            entry.resolvedTitle(isArabic)
        else ->
            entry.resolvedTitle(isArabic)
    }

    val (hoursLeft, minutesLeft, secondsLeft) = PrePrayerContentLoader.formatCountdownFull(remainingMs)
    val isTimeNow = remainingMs <= 0L
    val totalWindowMs = (minutesBefore.coerceAtLeast(1) * 60_000L).toFloat()
    val countdownProgress = (1f - (remainingMs / totalWindowMs)).coerceIn(0f, 1f)
    val animatedRingProgress by animateFloatAsState(
        targetValue = countdownProgress,
        animationSpec = tween(durationMillis = 600),
        label = "ring_progress"
    )

    val dhikrReached = sessionDhikrCount >= selectedTarget
    val dhikrProgress = (sessionDhikrCount.toFloat() / selectedTarget.toFloat()).coerceIn(0f, 1f)
    val animatedDhikrProgress by animateFloatAsState(
        targetValue = dhikrProgress,
        animationSpec = tween(durationMillis = 250),
        label = "dhikr_progress"
    )

    val countdownText = when {
        isTimeNow -> stringResource(R.string.pre_prayer_time_now)
        hoursLeft > 0L -> String.format(Locale.US, "%02d:%02d:%02d", hoursLeft, minutesLeft, secondsLeft)
        else -> String.format(Locale.US, "%02d:%02d", minutesLeft, secondsLeft)
    }

    val activeNudge = nudges.getOrNull(nudgeIndex)
    val nudgeText = if (isArabic) {
        activeNudge?.textAr.orEmpty()
    } else {
        activeNudge?.textEn?.ifBlank { activeNudge.textAr }.orEmpty()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .testTag("pre_prayer_screen")
    ) {
        // Subtle ambient Islamic geometry & twinkling stars
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val alphaA = 0.05f + 0.05f * twinklePhase
            val alphaB = 0.09f - 0.04f * twinklePhase

            drawStarOutline(
                center = Offset(w * 0.14f, h * 0.14f),
                outerRadius = w * 0.10f,
                innerRadius = w * 0.05f,
                color = ornamentTint.copy(alpha = alphaA)
            )
            drawStarOutline(
                center = Offset(w * 0.87f, h * 0.22f),
                outerRadius = w * 0.13f,
                innerRadius = w * 0.065f,
                color = ornamentTint.copy(alpha = alphaB)
            )
            drawStarOutline(
                center = Offset(w * 0.50f, h * 0.90f),
                outerRadius = w * 0.22f,
                innerRadius = w * 0.11f,
                color = accentColor.copy(alpha = 0.05f)
            )
            val archPath = Path().apply {
                moveTo(0f, h * 0.28f)
                quadraticTo(w * 0.5f, h * 0.12f, w, h * 0.28f)
            }
            drawPath(
                path = archPath,
                color = ornamentTint.copy(alpha = 0.08f),
                style = Stroke(width = 2.dp.toPx())
            )
            // Soft twinkling star dots
            val stars = listOf(
                Triple(0.18f, 0.08f, 2.2f),
                Triple(0.76f, 0.10f, 1.8f),
                Triple(0.32f, 0.19f, 1.6f),
                Triple(0.65f, 0.16f, 2.4f),
                Triple(0.10f, 0.36f, 1.8f),
                Triple(0.92f, 0.44f, 2.0f),
                Triple(0.22f, 0.72f, 1.5f),
                Triple(0.82f, 0.80f, 2.1f)
            )
            stars.forEachIndexed { idx, (fx, fy, radius) ->
                val a = if (idx % 2 == 0) 0.12f + 0.18f * twinklePhase else 0.28f - 0.16f * twinklePhase
                drawCircle(
                    color = PureWhite.copy(alpha = a),
                    radius = radius.dp.toPx(),
                    center = Offset(w * fx, h * fy)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Close & Stop Audio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = LogicBlack.copy(alpha = 0.34f),
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.18f))
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("pre_prayer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.dialog_close),
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Sakinah Wordmark pill
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.pre_prayer_brand_name),
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = brandAccent
                    )
                    Text(
                        text = stringResource(R.string.pre_prayer_brand_slogan),
                        fontFamily = CairoFamily,
                        fontSize = 11.sp,
                        color = PureWhite.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = LogicBlack.copy(alpha = 0.34f),
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.18f))
                ) {
                    IconButton(
                        onClick = onStopAudio,
                        modifier = Modifier.testTag("pre_prayer_mute_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeOff,
                            contentDescription = stringResource(R.string.pre_prayer_stop_audio),
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Title
            Text(
                text = titleText,
                fontFamily = CairoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                lineHeight = 36.sp,
                color = PureWhite,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("pre_prayer_title")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Breathing Countdown Pill (tap toggles circular progress ring)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = LogicBlack.copy(alpha = 0.44f),
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.85f)),
                modifier = Modifier
                    .scale(if (isTimeNow) 1f else pulseScale)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        showCountdownRing = !showCountdownRing
                    }
                    .heightIn(min = 48.dp)
                    .testTag("pre_prayer_countdown_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = countdownText,
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = if (isTimeNow) SignalLime else PureWhite
                    )
                    if (!isTimeNow) {
                        Text(
                            text = stringResource(R.string.pre_prayer_until_adhan, entry.prayerAr),
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showCountdownRing && !isTimeNow) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .testTag("pre_prayer_countdown_ring"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 6.dp.toPx()
                            drawArc(
                                color = PureWhite.copy(alpha = 0.16f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(stroke / 2f, stroke / 2f),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = accentColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedRingProgress,
                                useCenter = false,
                                topLeft = Offset(stroke / 2f, stroke / 2f),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${(animatedRingProgress * 100f).toInt()}%",
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = PureWhite
                        )
                    }
                    Text(
                        text = stringResource(R.string.pre_prayer_ring_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Auto-rotating warm nudge line
            if (nudgeText.isNotBlank()) {
                AnimatedContent(
                    targetState = nudgeText,
                    transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(500)) },
                    label = "nudge_rotation"
                ) { text ->
                    Text(
                        text = text,
                        fontFamily = CairoFamily,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = PureWhite.copy(alpha = 0.86f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .testTag("pre_prayer_nudge_line")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Card 1: Previous prayer check-in question
            StaggeredCard(visible = revealStep >= 1) {
                PrePrayerGlassCard(
                    borderColor = accentColor.copy(alpha = 0.42f),
                    testTag = "pre_prayer_check_card"
                ) {
                    Text(
                        text = entry.resolvedQuestion(isArabic),
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = accentColor,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Card 2: Verse from Quran
            if (activeVerse != null) {
                StaggeredCard(visible = revealStep >= 2) {
                    PrePrayerGlassCard(
                        borderColor = ornamentTint.copy(alpha = 0.30f),
                        testTag = "pre_prayer_verse_card"
                    ) {
                        SectionPill(
                            label = stringResource(R.string.pre_prayer_section_verse),
                            color = brandAccent
                        )
                        Text(
                            text = activeVerse.textAr,
                            fontFamily = QuranFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 38.sp,
                            color = PureWhite,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isArabic) activeVerse.refAr else activeVerse.refEn.ifBlank { activeVerse.refAr },
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Card 3: Prophetic Hadith with narrator & source
            if (activeHadith != null) {
                StaggeredCard(visible = revealStep >= 3) {
                    PrePrayerGlassCard(
                        borderColor = accentColor.copy(alpha = 0.32f),
                        testTag = "pre_prayer_hadith_card"
                    ) {
                        SectionPill(
                            label = stringResource(R.string.pre_prayer_section_hadith),
                            color = accentColor
                        )
                        Text(
                            text = activeHadith.textAr,
                            style = MaterialTheme.typography.bodyLarge,
                            lineHeight = 27.sp,
                            color = PureWhite.copy(alpha = 0.95f),
                            textAlign = TextAlign.Center
                        )
                        if (activeHadith.narratorAr.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.pre_prayer_narrator_prefix, activeHadith.narratorAr),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = activeHadith.refAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Card 4: Authentic Dua
            if (activeDua != null) {
                StaggeredCard(visible = revealStep >= 4) {
                    PrePrayerGlassCard(
                        borderColor = SignalLime.copy(alpha = 0.30f),
                        testTag = "pre_prayer_dua_card"
                    ) {
                        SectionPill(
                            label = stringResource(R.string.pre_prayer_section_dua),
                            color = SignalLime
                        )
                        Text(
                            text = activeDua.textAr,
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 17.sp,
                            lineHeight = 28.sp,
                            color = PureWhite,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = activeDua.refAr,
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Card 5: Interactive Dhikr Counter
            StaggeredCard(visible = revealStep >= 5) {
                PrePrayerGlassCard(
                    borderColor = if (dhikrReached) SignalLime.copy(alpha = 0.72f) else SakinahGold.copy(alpha = 0.38f),
                    testTag = "pre_prayer_istighfar_card"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionPill(
                            label = stringResource(R.string.pre_prayer_section_dhikr),
                            color = if (dhikrReached) SignalLime else SakinahGold
                        )
                        if (adhkar.size > 1) {
                            TextButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    dhikrIndex = (dhikrIndex + 1) % adhkar.size
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pre_prayer_next_dhikr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    tint = PureWhite.copy(alpha = 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.pre_prayer_next_dhikr),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Text(
                        text = activeDhikr?.textAr ?: entry.dhikrText,
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 29.sp,
                        color = PureWhite,
                        textAlign = TextAlign.Center
                    )

                    if (!activeDhikr?.refAr.isNullOrBlank()) {
                        Text(
                            text = activeDhikr?.refAr.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.70f),
                            textAlign = TextAlign.Center
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        entry.dhikrTargets.forEach { target ->
                            val selected = selectedTarget == target
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    selectedTarget = target
                                },
                                label = { Text(text = target.toString()) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SakinahGold.copy(alpha = 0.25f),
                                    selectedLabelColor = SakinahGold,
                                    labelColor = PureWhite.copy(alpha = 0.85f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pre_prayer_target_$target")
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { animatedDhikrProgress },
                        color = if (dhikrReached) SignalLime else SakinahGold,
                        trackColor = PureWhite.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            sessionDhikrCount++
                            onIncrementIstighfar()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (dhikrReached) SignalLime else SakinahGold,
                            contentColor = LogicBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("pre_prayer_istighfar_button")
                    ) {
                        if (dhikrReached) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = stringResource(R.string.pre_prayer_dhikr_done),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (dhikrReached) {
                                stringResource(R.string.pre_prayer_dhikr_completed, sessionDhikrCount, selectedTarget)
                            } else {
                                "$sessionDhikrCount / $selectedTarget"
                            },
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }

                    Text(
                        text = stringResource(R.string.pre_prayer_daily_total, dailyIstighfarCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite.copy(alpha = 0.68f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Footer Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onOpenApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = LogicBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("pre_prayer_open_app_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pre_prayer_open_app),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onStopAudio,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 50.dp)
                        .testTag("pre_prayer_stop_audio_button")
                ) {
                    Text(text = stringResource(R.string.pre_prayer_stop_audio))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.pre_prayer_brand_footer),
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.56f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun StaggeredCard(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(350)) +
            slideInVertically(animationSpec = tween(350)) { it / 5 }
    ) {
        content()
    }
}

@Composable
private fun PrePrayerGlassCard(
    borderColor: Color,
    testTag: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CyberNavy.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

@Composable
private fun SectionPill(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.75.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (color == SignalLime) Icons.Outlined.AutoAwesome else Icons.Outlined.MenuBook,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStarOutline(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    val points = 8
    for (i in 0 until points * 2) {
        val angle = i * Math.PI / points
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color, style = Stroke(width = 1.5.dp.toPx()))
}
