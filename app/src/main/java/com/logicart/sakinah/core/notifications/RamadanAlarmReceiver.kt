package com.logicart.sakinah.core.notifications

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.logicart.sakinah.core.audio.AdhanPlayerService
import com.logicart.sakinah.core.audio.AdhanPostActionHandler
import com.logicart.sakinah.core.audio.ReminderAudioService
import com.logicart.sakinah.core.audio.SakinahAudioCoordinator
import com.logicart.sakinah.core.audio.ShortAudioPlayer
import com.logicart.sakinah.core.audio.ShortKind
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class RamadanAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerNotifier: PrayerNotifier

    @Inject
    lateinit var ramadanScheduler: RamadanScheduler

    @Inject
    lateinit var adhanPostActionHandler: AdhanPostActionHandler

    @Inject
    lateinit var focusModeScheduler: FocusModeScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val eventRaw = intent.getStringExtra(EXTRA_EVENT) ?: return
        val pendingResult = goAsync()
        val finished = AtomicBoolean(false)
        fun finishOnce() {
            if (finished.compareAndSet(false, true)) {
                runCatching { pendingResult.finish() }
            }
        }

        if (eventRaw == RamadanScheduler.EXTRA_QIYAM_DND_END) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    if (settingsRepository.isRamadanQiyamDndActive()) {
                        settingsRepository.setRamadanQiyamDndActive(false)
                        val managedEnd = maxOf(
                            settingsRepository.getFocusModeEndTimeMs(),
                            settingsRepository.getDndManagedEndEpochMs()
                        )
                        val nowMs = System.currentTimeMillis()
                        val otherAppDndActive = settingsRepository.isFocusModeActive() ||
                            settingsRepository.isFridayKhutbahDndActive()
                        if (nowMs >= managedEnd - FocusModeHelper.END_TOLERANCE_MS && !otherAppDndActive) {
                            val prevFilter = settingsRepository.getFocusModePrevFilter()
                            FocusModeHelper.deactivateDnd(context, prevFilter)
                            settingsRepository.clearFocusModeRuntimeState()
                            Timber.d("Ramadan Qiyam DND deactivated and restored filter=%s", prevFilter)
                        } else {
                            Timber.i("Qiyam DND ended, keeping DND active for merged window until %d", managedEnd)
                        }
                    }
                } catch (err: Exception) {
                    Timber.w(err, "Failed ending Ramadan Qiyam DND")
                } finally {
                    finishOnce()
                }
            }
            return
        }

        val event = runCatching { RamadanScheduler.RamadanEventType.valueOf(eventRaw) }.getOrNull() ?: run {
            finishOnce()
            return
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var asyncPlaybackStarted = false
            try {
                if (settingsRepository.isRamadanModeActiveNow()) {
                    ramadanScheduler.rescheduleAll()

                    when (event) {
                        RamadanScheduler.RamadanEventType.IMSAK -> {
                            if (settingsRepository.isRamadanImsakEnabled()) {
                                prayerNotifier.notifyRamadanImsak(settingsRepository.getRamadanImsakMinutesBefore())
                                val asset = ReminderAudioService.resolveAssetPath(
                                    type = ReminderAudioService.TYPE_IMSAK,
                                    prayer = "IMSAK"
                                )
                                if (asset != null) {
                                    asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                                        context = context,
                                        assetPath = asset,
                                        shortKind = ShortKind.OTHER,
                                        onComplete = { finishOnce() }
                                    )
                                }
                            }
                        }

                        RamadanScheduler.RamadanEventType.IFTAR -> {
                            if (settingsRepository.isRamadanIftarNotifEnabled()) {
                                prayerNotifier.notifyRamadanIftar()
                            }
                            if (settingsRepository.isRamadanIftarCannonEnabled()) {
                                val audioAllowed = SakinahAudioCoordinator.getIfInitialized()
                                    ?.preCheckShortStart(ShortKind.OTHER)
                                    ?: !AdhanPlayerService.playbackState.value.isPlaying
                                if (audioAllowed) {
                                    val startedService = startLongAudioServiceSafe(
                                        context = context,
                                        type = ReminderAudioService.TYPE_CANNON,
                                        prayer = "IFTAR"
                                    )
                                    if (!startedService) {
                                        val asset = ReminderAudioService.resolveAssetPath(
                                            type = ReminderAudioService.TYPE_CANNON,
                                            prayer = "IFTAR"
                                        )
                                        if (asset != null) {
                                            asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                                                context = context,
                                                assetPath = asset,
                                                shortKind = ShortKind.OTHER,
                                                onComplete = { finishOnce() }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        RamadanScheduler.RamadanEventType.IFTAR_DUA -> {
                            val todayIso = LocalDate.now().toString()
                            val audioAllowed = SakinahAudioCoordinator.getIfInitialized()
                                ?.preCheckShortStart(ShortKind.OTHER)
                                ?: !AdhanPlayerService.playbackState.value.isPlaying
                            if (audioAllowed &&
                                settingsRepository.isRamadanIftarDuaEnabled() &&
                                settingsRepository.getRamadanIftarDuaPlayedDate() != todayIso
                            ) {
                                settingsRepository.setRamadanIftarDuaPlayedDate(todayIso)
                                if (settingsRepository.areNotificationsEnabled()) {
                                    prayerNotifier.notifyRamadanIftarDua()
                                }
                                val asset = ReminderAudioService.resolveAssetPath(
                                    type = ReminderAudioService.TYPE_IFTAR_DUA,
                                    prayer = "MAGHRIB"
                                )
                                if (asset != null && ShortAudioPlayer.hasAsset(context, asset)) {
                                    asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                                        context = context,
                                        assetPath = asset,
                                        shortKind = ShortKind.OTHER,
                                        onComplete = { finishOnce() }
                                    )
                                }
                            }
                        }

                        RamadanScheduler.RamadanEventType.QIYAM -> {
                            if (settingsRepository.isRamadanQiyamEnabled()) {
                                prayerNotifier.notifyRamadanQiyam()
                                val asset = ReminderAudioService.resolveAssetPath(
                                    type = ReminderAudioService.TYPE_PREP,
                                    prayer = "QIYAM"
                                )
                                if (asset != null) {
                                    asyncPlaybackStarted = ShortAudioPlayer.playShortAudio(
                                        context = context,
                                        assetPath = asset,
                                        shortKind = ShortKind.OTHER,
                                        onComplete = { finishOnce() }
                                    )
                                }
                            }
                        }

                        RamadanScheduler.RamadanEventType.QIYAM_DND_START -> {
                            if (settingsRepository.isRamadanQiyamDndEnabled() &&
                                FocusModeHelper.hasPermission(context)
                            ) {
                                val duration = settingsRepository.getRamadanQiyamDndDurationMinutes()
                                val nowMs = System.currentTimeMillis()
                                val currentManagedEnd = maxOf(
                                    settingsRepository.getFocusModeEndTimeMs(),
                                    settingsRepository.getDndManagedEndEpochMs()
                                )
                                val appDndActive = settingsRepository.isFocusModeActive() ||
                                    settingsRepository.isFridayKhutbahDndActive() ||
                                    settingsRepository.isRamadanQiyamDndActive()
                                val merge = FocusModeHelper.resolveDndMerge(
                                    nowEpochMs = nowMs,
                                    currentManagedEndEpochMs = currentManagedEnd,
                                    requestedDurationMinutes = duration,
                                    isAppDndActive = appDndActive,
                                    isSystemDndActive = FocusModeHelper.isAnyDndActive(context)
                                )
                                if (!appDndActive && settingsRepository.getFocusModePrevFilter() == null) {
                                    settingsRepository.setFocusModePrevFilter(
                                        FocusModeHelper.getCurrentInterruptionFilter(context)
                                    )
                                }
                                val activatedOrKept = if (merge.shouldActivateSystemDnd) {
                                    FocusModeHelper.activateDnd(context)
                                } else true
                                if (activatedOrKept) {
                                    settingsRepository.setFocusModeEndTimeMs(merge.mergedEndEpochMs)
                                    settingsRepository.setDndManagedEndEpochMs(merge.mergedEndEpochMs)
                                    settingsRepository.setRamadanQiyamDndActive(true)
                                    ramadanScheduler.scheduleQiyamDndEnd(duration)
                                    focusModeScheduler.scheduleEndAt(merge.mergedEndEpochMs)
                                    if (merge.wasExtended) {
                                        Timber.i("Qiyam DND merged/extended existing DND until %d", merge.mergedEndEpochMs)
                                    } else {
                                        Timber.d("Ramadan Qiyam DND activated for %d minutes", duration)
                                    }
                                } else if (!appDndActive) {
                                    settingsRepository.setFocusModePrevFilter(null)
                                }
                            }
                        }

                        RamadanScheduler.RamadanEventType.TAWASHIH_FAJR -> {
                            val audioAllowed = SakinahAudioCoordinator.getIfInitialized()
                                ?.preCheckShortStart(ShortKind.OTHER)
                                ?: !AdhanPlayerService.playbackState.value.isPlaying
                            if (settingsRepository.isRamadanTawashihFajrEnabled() && audioAllowed) {
                                adhanPostActionHandler.startTawashihService("FAJR")
                            }
                        }

                        RamadanScheduler.RamadanEventType.TAWASHIH_MAGHRIB -> {
                            val audioAllowed = SakinahAudioCoordinator.getIfInitialized()
                                ?.preCheckShortStart(ShortKind.OTHER)
                                ?: !AdhanPlayerService.playbackState.value.isPlaying
                            if (settingsRepository.isRamadanTawashihMaghribEnabled() && audioAllowed) {
                                adhanPostActionHandler.startTawashihService("MAGHRIB")
                            }
                        }

                        RamadanScheduler.RamadanEventType.SUHOOR_ALERT -> {
                            if (settingsRepository.isSuhoorAlertEnabled() &&
                                settingsRepository.areNotificationsEnabled()
                            ) {
                                prayerNotifier.notifyRamadanSuhoor(settingsRepository.getSuhoorAlertMinutes())
                            }
                        }

                        RamadanScheduler.RamadanEventType.IFTAR_ALERT -> {
                            if (settingsRepository.isIftarAlertEnabled() &&
                                settingsRepository.areNotificationsEnabled()
                            ) {
                                prayerNotifier.notifyRamadanIftarAlert(settingsRepository.getIftarAlertMinutes())
                            }
                        }
                    }
                }
            } catch (err: Exception) {
                Timber.w(err, "Error handling RamadanAlarmReceiver for %s", event)
            } finally {
                if (!asyncPlaybackStarted) {
                    finishOnce()
                }
            }
        }
    }

    private fun startLongAudioServiceSafe(context: Context, type: String, prayer: String?): Boolean {
        return try {
            ContextCompat.startForegroundService(
                context,
                ReminderAudioService.startIntent(
                    context = context,
                    type = type,
                    prayer = prayer,
                    suppressAlertNotification = true
                )
            )
            true
        } catch (err: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                err is ForegroundServiceStartNotAllowedException
            ) {
                Timber.w(err, "Foreground service start blocked for Ramadan %s; falling back to ShortAudioPlayer", type)
            } else {
                Timber.w(err, "Failed to start ReminderAudioService for Ramadan %s; falling back", type)
            }
            false
        }
    }

    companion object {
        const val EXTRA_EVENT = "extra_ramadan_event"
    }
}
