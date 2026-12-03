package dev.personaldashboard.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.weather.alerts.WeatherAlertSettings
import dev.personaldashboard.core.weather.settings.WeatherSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private val DEFAULT_ALERTS = WeatherAlertSettings()

/** Editable alert thresholds; every value stays inside the domain of its control. */
data class WeatherSettingsUiState(
    val rainThreshold: Int = DEFAULT_ALERTS.rainProbabilityThresholdPct,
    val rainWindow: Int = DEFAULT_ALERTS.rainWindowHours,
    val tempLow: Double = DEFAULT_ALERTS.tempLowC,
    val tempHigh: Double = DEFAULT_ALERTS.tempHighC,
)

/**
 * Bridges the weather alert settings to the threshold steppers. Every step is
 * clamped to the control's range and persisted as the same stored field the
 * alert evaluator already reads.
 */
@HiltViewModel
class WeatherSettingsViewModel @Inject constructor(
    private val repository: WeatherSettingsRepository,
) : ViewModel() {

    private val state = MutableStateFlow(WeatherSettingsUiState())
    val uiState: StateFlow<WeatherSettingsUiState> = state.asStateFlow()

    init {
        viewModelScope.launch {
            val current = repository.current()
            state.value = WeatherSettingsUiState(
                rainThreshold = current.rainProbabilityThresholdPct,
                rainWindow = current.rainWindowHours,
                tempLow = current.tempLowC,
                tempHigh = current.tempHighC,
            )
        }
    }

    fun onRainThresholdStep(delta: Int) {
        val current = state.value.rainThreshold.toDouble()
        val next = RAIN_THRESHOLD_SPEC.steppedBy(current = current, delta = delta).toInt()
        state.update { it.copy(rainThreshold = next) }
        persist { it.copy(rainProbabilityThresholdPct = next) }
    }

    fun onRainWindowStep(delta: Int) {
        val current = state.value.rainWindow.toDouble()
        val next = RAIN_WINDOW_SPEC.steppedBy(current = current, delta = delta).toInt()
        state.update { it.copy(rainWindow = next) }
        persist { it.copy(rainWindowHours = next) }
    }

    fun onTempLowStep(delta: Int) {
        val next = TEMPERATURE_SPEC.steppedBy(current = state.value.tempLow, delta = delta)
        state.update { it.copy(tempLow = next) }
        persist { it.copy(tempLowC = next) }
    }

    fun onTempHighStep(delta: Int) {
        val next = TEMPERATURE_SPEC.steppedBy(current = state.value.tempHigh, delta = delta)
        state.update { it.copy(tempHigh = next) }
        persist { it.copy(tempHighC = next) }
    }

    private fun persist(transform: (WeatherAlertSettings) -> WeatherAlertSettings) {
        viewModelScope.launch {
            repository.update(transform(repository.current()))
        }
    }
}
