package com.logicart.sakinah.core.audio

import android.app.ForegroundServiceStartNotAllowedException
import android.content.Context
import android.os.Build
import androidx.core.content.ContextCompat
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.notifications.PrayerNotifier
import com.logicart.sakinah.core.prayer.PrayerName
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdhanPostActionHandler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val prayerNotifier: PrayerNotifier
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun onAdhanCompleted(prayer: PrayerName?) {
        if (prayer != PrayerName.FAJR && prayer != PrayerName.MAGHRIB) return
        scope.launch {
            runCatching {
                if (!settingsRepository.isRamadanModeActiveNow()) return@launch
                when (prayer) {
                    PrayerName.FAJR -> handlePostFajr()
                    PrayerName.MAGHRIB -> handlePostMaghrib()
                    else -> Unit
                }
            }.onFailure { err ->
                Timber.w(err, "Failed running post-Adhan actions for %s", prayer)
            }
        }
    }

    private suspend fun handlePostFajr() {
        val tawashihEnabled = settingsRepository.isRamadanTawashihFajrEnabled() &&
            settingsRepository.isRamadanTawashihAfterAdhan()
        val tawashihAsset = ReminderAudioService.resolveAssetPath(
            type = ReminderAudioService.TYPE_TAWASHIH,
            prayer = "FAJR"
        )
        if (tawashihEnabled && tawashihAsset != null && ShortAudioPlayer.hasAsset(context, tawashihAsset)) {
            startTawashihService("FAJR")
            return
        }

        val radio = settingsRepository.getRadioSettings()
        if (radio.ramadanFajrEnabled && RadioAssetScanner.scanTracks(context).isNotEmpty()) {
            startRamadanRadio(radio.ramadanDurationMinutes)
        }
    }

    private suspend fun handlePostMaghrib() {
        val todayIso = LocalDate.now().toString()
        val iftarDuaEnabled = settingsRepository.isRamadanIftarDuaEnabled()
        val notPlayedToday = settingsRepository.getRamadanIftarDuaPlayedDate() != todayIso

        val tawashihEnabled = settingsRepository.isRamadanTawashihMaghribEnabled() &&
            settingsRepository.isRamadanTawashihAfterAdhan()
        val tawashihAsset = ReminderAudioService.resolveAssetPath(
            type = ReminderAudioService.TYPE_TAWASHIH,
            prayer = "MAGHRIB"
        )
        val hasTawashih = tawashihEnabled && tawashihAsset != null &&
            ShortAudioPlayer.hasAsset(context, tawashihAsset)

        val radio = settingsRepository.getRadioSettings()
        val playRadio = radio.ramadanMaghribEnabled && RadioAssetScanner.scanTracks(context).isNotEmpty()

        val afterIftarDua: () -> Unit = {
            if (hasTawashih) {
                startTawashihService("MAGHRIB")
            } else if (playRadio) {
                startRamadanRadio(radio.ramadanDurationMinutes)
            }
        }

        if (iftarDuaEnabled && notPlayedToday) {
            settingsRepository.setRamadanIftarDuaPlayedDate(todayIso)
            if (settingsRepository.areNotificationsEnabled()) {
                prayerNotifier.notifyRamadanIftarDua()
            }
            val duaAsset = ReminderAudioService.resolveAssetPath(
                type = ReminderAudioService.TYPE_IFTAR_DUA,
                prayer = "MAGHRIB"
            )
            if (duaAsset != null && ShortAudioPlayer.hasAsset(context, duaAsset)) {
                val volume = settingsRepository.getAdhanVolume()
                val played = ShortAudioPlayer.playShortAudio(
                    context = context,
                    assetPath = duaAsset,
                    volume = volume,
                    onComplete = afterIftarDua
                )
                if (played) return
            }
        }

        afterIftarDua()
    }

    fun startTawashihService(prayerKey: String) {
        val assetPath = ReminderAudioService.resolveAssetPath(
            type = ReminderAudioService.TYPE_TAWASHIH,
            prayer = prayerKey
        ) ?: return
        if (!ShortAudioPlayer.hasAsset(context, assetPath)) {
            Timber.i("Tawashih asset missing (%s); skipping gracefully", assetPath)
            return
        }
        try {
            ContextCompat.startForegroundService(
                context,
                ReminderAudioService.startIntent(
                    context = context,
                    type = ReminderAudioService.TYPE_TAWASHIH,
                    prayer = prayerKey,
                    suppressAlertNotification = false
                )
            )
        } catch (err: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                err is ForegroundServiceStartNotAllowedException
            ) {
                Timber.w(err, "Foreground service blocked for Tawashih %s", prayerKey)
            } else {
                Timber.w(err, "Failed starting Tawashih service for %s", prayerKey)
            }
        }
    }

    fun startRamadanRadio(durationMinutes: Int) {
        if (RadioAssetScanner.scanTracks(context).isEmpty()) return
        try {
            ContextCompat.startForegroundService(
                context,
                RadioPlayerService.playIntent(
                    context = context,
                    trackIndex = 0,
                    sleepMinutes = durationMinutes.coerceIn(10, 60)
                )
            )
        } catch (err: Exception) {
            Timber.w(err, "Failed starting Ramadan Quran Radio")
        }
    }
}
