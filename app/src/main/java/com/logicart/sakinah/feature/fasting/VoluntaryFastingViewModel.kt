package com.logicart.sakinah.feature.fasting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logicart.sakinah.core.data.db.FastingLogDao
import com.logicart.sakinah.core.data.db.FastingLogEntity
import com.logicart.sakinah.core.data.prefs.SettingsRepository
import com.logicart.sakinah.core.data.prefs.VoluntaryFastType
import com.logicart.sakinah.core.data.prefs.VoluntaryFastingSettings
import com.logicart.sakinah.core.fasting.UpcomingFastDay
import com.logicart.sakinah.core.fasting.VoluntaryFastingEngine
import com.logicart.sakinah.core.notifications.VoluntaryFastingScheduler
import com.logicart.sakinah.core.utils.IslamicDateHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class VoluntaryFastingUiState(
    val settings: VoluntaryFastingSettings = VoluntaryFastingSettings(),
    val hijriOffset: Int = 0,
    val isRamadanNow: Boolean = false,
    val upcomingFasts: List<UpcomingFastDay> = emptyList(),
    val currentHijriYear: Int = 1447,
    val selectedQadaYear: Int = 1447,
    val qadaOwedByYear: Map<Int, Int> = emptyMap(),
    val qadaCompletedByYear: Map<Int, Int> = emptyMap(),
    val qadaReminderEnabled: Boolean = false,
    val qadaReminderDayOfWeek: Int = SettingsRepository.DEFAULT_QADA_REMINDER_DAY_OF_WEEK,
    val allLogs: List<FastingLogEntity> = emptyList(),
    val todayVoluntaryLogged: Boolean = false,
    val todayQadaLogged: Boolean = false,
    val voluntaryCount: Int = 0,
    val qadaCount: Int = 0
)

@HiltViewModel
class VoluntaryFastingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val voluntaryFastingScheduler: VoluntaryFastingScheduler,
    private val fastingLogDao: FastingLogDao
) : ViewModel() {

    private val _selectedQadaYear = MutableStateFlow<Int?>(null)

    private val baseFlow = combine(
        settingsRepository.voluntaryFastingSettings,
        settingsRepository.hijriDayOffset,
        fastingLogDao.observeAll()
    ) { settings, offset, logs ->
        Triple(settings, offset, logs)
    }

    private val qadaFlow = combine(
        settingsRepository.qadaOwedByYear,
        settingsRepository.qadaReminderEnabled,
        settingsRepository.qadaReminderDayOfWeek,
        _selectedQadaYear
    ) { owedMap, reminderEnabled, reminderDow, chosenYear ->
        Quad(owedMap, reminderEnabled, reminderDow, chosenYear)
    }

    val uiState: StateFlow<VoluntaryFastingUiState> = combine(baseFlow, qadaFlow) { base, qada ->
        val (settings, offset, logs) = base
        val (owedMap, reminderEnabled, reminderDow, chosenYear) = qada

        val today = LocalDate.now()
        val todayIso = today.toString()
        val currentHijriYear = IslamicDateHelper.hijriYear(today, offset)
        val isRamadan = IslamicDateHelper.isRamadan(today, offset)
        val filterTypes = settings.enabledTypes.ifEmpty { VoluntaryFastType.entries.toSet() }
        val upcoming = VoluntaryFastingEngine.upcomingFastsInMonth(
            fromDate = today,
            hijriOffset = offset,
            filterTypes = filterTypes
        )

        val qadaCompletedByYear = logs
            .filter { it.type == FastingLogEntity.TYPE_QADA && it.hijriYear > 0 }
            .groupingBy { it.hijriYear }
            .eachCount()

        val selectedYear = chosenYear ?: currentHijriYear
        val todayVoluntary = logs.any { it.date == todayIso && it.type == FastingLogEntity.TYPE_VOLUNTARY }
        val todayQada = logs.any { it.date == todayIso && it.type == FastingLogEntity.TYPE_QADA }

        VoluntaryFastingUiState(
            settings = settings,
            hijriOffset = offset,
            isRamadanNow = isRamadan,
            upcomingFasts = upcoming,
            currentHijriYear = currentHijriYear,
            selectedQadaYear = selectedYear,
            qadaOwedByYear = owedMap,
            qadaCompletedByYear = qadaCompletedByYear,
            qadaReminderEnabled = reminderEnabled,
            qadaReminderDayOfWeek = reminderDow,
            allLogs = logs,
            todayVoluntaryLogged = todayVoluntary,
            todayQadaLogged = todayQada,
            voluntaryCount = logs.count { it.type == FastingLogEntity.TYPE_VOLUNTARY },
            qadaCount = logs.count { it.type == FastingLogEntity.TYPE_QADA }
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, VoluntaryFastingUiState())

    fun setFastEnabled(type: VoluntaryFastType, enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setVoluntaryFastEnabled(type, enabled)
            voluntaryFastingScheduler.rescheduleAll()
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setVoluntaryFastReminderTime(hour, minute)
            voluntaryFastingScheduler.rescheduleAll()
        }
    }

    fun toggleTodayVoluntaryFast() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val todayIso = today.toString()
            val existing = fastingLogDao.getOne(todayIso, FastingLogEntity.TYPE_VOLUNTARY)
            if (existing != null) {
                fastingLogDao.delete(todayIso, FastingLogEntity.TYPE_VOLUNTARY)
            } else {
                val offset = uiState.value.hijriOffset
                val hijri = IslamicDateHelper.hijriDateFor(today, offset)
                fastingLogDao.upsert(
                    FastingLogEntity(
                        date = todayIso,
                        hijriDate = IslamicDateHelper.formatHijri(today, offset, isArabic = true),
                        hijriYear = IslamicDateHelper.hijriYear(today, offset),
                        hijriMonth = hijri.get(java.time.temporal.ChronoField.MONTH_OF_YEAR),
                        type = FastingLogEntity.TYPE_VOLUNTARY,
                        note = ""
                    )
                )
            }
        }
    }

    fun selectQadaYear(hijriYear: Int) {
        _selectedQadaYear.value = hijriYear
    }

    fun adjustQadaOwed(hijriYear: Int, delta: Int) {
        viewModelScope.launch {
            val current = settingsRepository.getQadaOwedByYear()[hijriYear] ?: 0
            settingsRepository.setQadaOwedForYear(hijriYear, (current + delta).coerceIn(0, 60))
        }
    }

    fun logTodayQadaFast(hijriYear: Int = uiState.value.selectedQadaYear) {
        viewModelScope.launch {
            val today = LocalDate.now()
            val todayIso = today.toString()
            val offset = uiState.value.hijriOffset
            val hijri = IslamicDateHelper.hijriDateFor(today, offset)
            val existing = fastingLogDao.getOne(todayIso, FastingLogEntity.TYPE_QADA)
            if (existing != null) {
                fastingLogDao.delete(todayIso, FastingLogEntity.TYPE_QADA)
            } else {
                fastingLogDao.upsert(
                    FastingLogEntity(
                        date = todayIso,
                        hijriDate = IslamicDateHelper.formatHijri(today, offset, isArabic = true),
                        hijriYear = hijriYear,
                        hijriMonth = hijri.get(java.time.temporal.ChronoField.MONTH_OF_YEAR),
                        type = FastingLogEntity.TYPE_QADA,
                        note = ""
                    )
                )
            }
        }
    }

    fun setQadaReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setQadaReminderEnabled(enabled)
            voluntaryFastingScheduler.rescheduleAll()
        }
    }

    fun setQadaReminderDayOfWeek(dayOfWeek: Int) {
        viewModelScope.launch {
            settingsRepository.setQadaReminderDayOfWeek(dayOfWeek)
            voluntaryFastingScheduler.rescheduleAll()
        }
    }

    fun deleteLog(log: FastingLogEntity) {
        viewModelScope.launch {
            fastingLogDao.delete(log.date, log.type)
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
