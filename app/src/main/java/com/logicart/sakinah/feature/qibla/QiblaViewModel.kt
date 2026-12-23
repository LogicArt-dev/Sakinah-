package com.logicart.sakinah.feature.qibla

import android.content.Context
import android.hardware.SensorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.qibla.CompassReading
import com.logicart.sakinah.core.qibla.CompassSensorManager
import com.logicart.sakinah.core.qibla.QiblaCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class QiblaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    settingsRepository: SettingsRepository
) : ViewModel() {

    private val compassManager = CompassSensorManager(context)

    data class UiState(
        val userLat: Double? = null,
        val userLng: Double? = null,
        val locationName: String = "",
        val hasSavedLocation: Boolean = false,
        val qiblaBearing: Double? = null,
        val deviceAzimuth: Double = 0.0,
        val angularDiff: Double = 0.0,
        val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
        val hasCompass: Boolean = true,
        val manualMode: Boolean = false
    )

    private val _manualMode = MutableStateFlow(false)
    private val _manualLat = MutableStateFlow<Double?>(null)
    private val _manualLng = MutableStateFlow<Double?>(null)

    private val initialCompassStatus = if (compassManager.hasCompass()) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH
    } else {
        SensorManager.SENSOR_STATUS_UNRELIABLE
    }

    val state: StateFlow<UiState> = combine(
        settingsRepository.userLocation,
        _manualMode,
        _manualLat,
        _manualLng,
        compassManager.readings()
            .onStart { emit(CompassReading(0.0, initialCompassStatus)) }
            .catch { emit(CompassReading(0.0, SensorManager.SENSOR_STATUS_UNRELIABLE)) }
    ) { loc, manual, mLat, mLng, reading ->
        val lat = if (manual && mLat != null) mLat else loc?.latitude
        val lng = if (manual && mLng != null) mLng else loc?.longitude
        val locName = if (manual && mLat != null && mLng != null) "" else loc?.name.orEmpty()

        val qibla = if (lat != null && lng != null) {
            QiblaCalculator.qiblaBearing(lat, lng)
        } else {
            null
        }

        val diff = qibla?.let {
            QiblaCalculator.angularDifference(reading.azimuthDegrees, it)
        } ?: 0.0

        UiState(
            userLat = lat,
            userLng = lng,
            locationName = locName,
            hasSavedLocation = loc != null,
            qiblaBearing = qibla,
            deviceAzimuth = reading.azimuthDegrees,
            angularDiff = diff,
            accuracy = reading.accuracy,
            hasCompass = compassManager.hasCompass(),
            manualMode = manual && mLat != null && mLng != null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState(hasCompass = compassManager.hasCompass(), accuracy = initialCompassStatus)
    )

    fun setManualMode(enabled: Boolean) {
        _manualMode.value = enabled
    }

    fun setManualCoordinates(lat: Double, lng: Double) {
        _manualLat.value = lat
        _manualLng.value = lng
        _manualMode.value = true
    }
}
