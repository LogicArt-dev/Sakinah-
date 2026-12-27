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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.logicart.sakinah.core.design.ThemeMode
import com.logicart.sakinah.core.notifications.PrayerNotifier
import com.logicart.sakinah.core.notifications.PrePrayerContentLoader
import com.logicart.sakinah.core.notifications.PrePrayerEntry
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
                        prayerName = args.prayerName,
                        isFriday = args.isFriday,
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
    prayerName: String,
    isFriday: Boolean,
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
    var remainingMs by remember(targetPrayerTimeMs) {
        mutableLongStateOf((targetPrayerTimeMs - System.currentTimeMillis()).coerceAtLeast(0L))
    }
    var selectedTarget by remember(entry.defaultTarget) {
        mutableIntStateOf(entry.defaultTarget)
    }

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

    val titleText = when {
        prayerName.equals("DHUHR", ignoreCase = true) && isFriday ->
            stringResource(R.string.pre_prayer_title_jumuah)
        prayerName.equals("QIYAM", ignoreCase = true) ->
            stringResource(R.string.settings_prep_qiyam)
        else ->
            stringResource(R.string.pre_prayer_title, entry.prayerAr)
    }
    val (hoursLeft, minutesLeft) = PrePrayerContentLoader.formatCountdown(remainingMs)
    val isTimeNow = remainingMs <= 0L

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .testTag("pre_prayer_screen")
    ) {
        // Subtle geometric Islamic ornaments
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawStarOutline(
                center = Offset(w * 0.14f, h * 0.16f),
                outerRadius = w * 0.11f,
                innerRadius = w * 0.055f,
                color = ornamentTint.copy(alpha = 0.08f)
            )
            drawStarOutline(
                center = Offset(w * 0.88f, h * 0.24f),
                outerRadius = w * 0.14f,
                innerRadius = w * 0.07f,
                color = ornamentTint.copy(alpha = 0.07f)
            )
            drawStarOutline(
                center = Offset(w * 0.50f, h * 0.88f),
                outerRadius = w * 0.22f,
                innerRadius = w * 0.11f,
                color = accentColor.copy(alpha = 0.06f)
            )
            val archPath = Path().apply {
                moveTo(0f, h * 0.30f)
                quadraticTo(w * 0.5f, h * 0.14f, w, h * 0.30f)
            }
            drawPath(
                path = archPath,
                color = ornamentTint.copy(alpha = 0.09f),
                style = Stroke(width = 2.dp.toPx())
            )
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
            // Top bar with Close & Stop Audio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = LogicBlack.copy(alpha = 0.32f),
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

                Surface(
                    shape = CircleShape,
                    color = LogicBlack.copy(alpha = 0.32f),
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

            // Main Title (Cairo Bold 32sp white)
            Text(
                text = titleText,
                fontFamily = CairoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                lineHeight = 42.sp,
                color = PureWhite,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("pre_prayer_title")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Countdown Pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = LogicBlack.copy(alpha = 0.42f),
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.85f)),
                modifier = Modifier.testTag("pre_prayer_countdown_pill")
            ) {
                Text(
                    text = if (isTimeNow) {
                        stringResource(R.string.pre_prayer_time_now)
                    } else {
                        String.format(
                            Locale.US,
                            "%02d %s : %02d %s",
                            hoursLeft,
                            stringResource(R.string.pre_prayer_countdown_h),
                            minutesLeft,
                            stringResource(R.string.pre_prayer_countdown_m)
                        )
                    },
                    fontFamily = CairoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = if (isTimeNow) SakinahGold else PureWhite,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Card 1: Previous prayer check + authentic verse + authentic hadith
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CyberNavy.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pre_prayer_check_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = entry.resolvedQuestion(isArabic),
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = accentColor,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = entry.verseText,
                        fontFamily = QuranFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 36.sp,
                        color = PureWhite,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = entry.verseRef,
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )
                    HorizontalDivider(
                        color = PureWhite.copy(alpha = 0.14f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Text(
                        text = entry.hadithText,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 24.sp,
                        color = PureWhite.copy(alpha = 0.94f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = entry.hadithRef,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Card 2: Istighfar reminder + interactive counter
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CyberNavy.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, SakinahGold.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pre_prayer_istighfar_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.pre_prayer_istighfar_header),
                        fontFamily = CairoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = SakinahGold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = entry.istighfarHadithText,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 24.sp,
                        color = PureWhite.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = entry.istighfarHadithRef,
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        entry.dhikrTargets.forEach { target ->
                            val selected = selectedTarget == target
                            FilterChip(
                                selected = selected,
                                onClick = { selectedTarget = target },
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

                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onIncrementIstighfar()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SakinahGold,
                            contentColor = LogicBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("pre_prayer_istighfar_button")
                    ) {
                        Text(
                            text = "${entry.dhikrText} ($dailyIstighfarCount / $selectedTarget)",
                            fontFamily = CairoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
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

            Spacer(modifier = Modifier.height(12.dp))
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
