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

/** Editable alert thresholds; a field that does not parse is never persisted. */
data class WeatherSettingsUiState(
    val rainThreshold: String = "",
    val rainWindow: String = "",
    val tempLow: String = "",
    val tempHigh: String = "",
)

/**
 * Bridges the weather alert settings to text fields. Each edit keeps the raw
 * text so partially typed values survive, while only a valid conversion is
 * written back to the repository.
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
                rainThreshold = current.rainProbabilityThresholdPct.toString(),
                rainWindow = current.rainWindowHours.toString(),
                tempLow = current.tempLowC.toString(),
                tempHigh = current.tempHighC.toString(),
            )
        }
    }

    fun onRainThresholdChange(text: String) {
        state.update { it.copy(rainThreshold = text) }
        persist { current -> text.toIntOrNull()?.let { current.copy(rainProbabilityThresholdPct = it) } }
    }

    fun onRainWindowChange(text: String) {
        state.update { it.copy(rainWindow = text) }
        persist { current -> text.toIntOrNull()?.let { current.copy(rainWindowHours = it) } }
    }

    fun onTempLowChange(text: String) {
        state.update { it.copy(tempLow = text) }
        persist { current -> text.toDoubleOrNull()?.let { current.copy(tempLowC = it) } }
    }

    fun onTempHighChange(text: String) {
        state.update { it.copy(tempHigh = text) }
        persist { current -> text.toDoubleOrNull()?.let { current.copy(tempHighC = it) } }
    }

    private fun persist(transform: (WeatherAlertSettings) -> WeatherAlertSettings?) {
        viewModelScope.launch {
            val updated = transform(repository.current()) ?: return@launch
            repository.update(updated)
        }
    }
}
