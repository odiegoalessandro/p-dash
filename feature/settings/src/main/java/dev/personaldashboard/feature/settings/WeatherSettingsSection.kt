package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionCard

/** Configurable rain/temperature alert thresholds (R2.02). */
@Composable
fun WeatherSettingsSection(viewModel: WeatherSettingsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SectionCard(title = stringResource(R.string.settings_weather_title)) {
        NumericField(
            label = stringResource(R.string.settings_weather_rain_threshold),
            value = state.rainThreshold,
            onValueChange = viewModel::onRainThresholdChange,
        )
        NumericField(
            label = stringResource(R.string.settings_weather_rain_window),
            value = state.rainWindow,
            onValueChange = viewModel::onRainWindowChange,
        )
        NumericField(
            label = stringResource(R.string.settings_weather_temp_low),
            value = state.tempLow,
            onValueChange = viewModel::onTempLowChange,
        )
        NumericField(
            label = stringResource(R.string.settings_weather_temp_high),
            value = state.tempHigh,
            onValueChange = viewModel::onTempHighChange,
        )
    }
}

@Composable
private fun NumericField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
