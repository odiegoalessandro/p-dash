package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.designsystem.components.SectionCard

internal const val RAIN_THRESHOLD_DECREASE_TAG = "weather_rain_threshold_decrease"
internal const val RAIN_THRESHOLD_INCREASE_TAG = "weather_rain_threshold_increase"
internal const val RAIN_WINDOW_DECREASE_TAG = "weather_rain_window_decrease"
internal const val RAIN_WINDOW_INCREASE_TAG = "weather_rain_window_increase"
internal const val TEMP_LOW_DECREASE_TAG = "weather_temp_low_decrease"
internal const val TEMP_LOW_INCREASE_TAG = "weather_temp_low_increase"
internal const val TEMP_HIGH_DECREASE_TAG = "weather_temp_high_decrease"
internal const val TEMP_HIGH_INCREASE_TAG = "weather_temp_high_increase"

private const val VALUE_WIDTH_DP = 64

/** Step callbacks for the four thresholds, kept apart from the render state. */
internal data class WeatherSettingsActions(
    val onRainThresholdStep: (Int) -> Unit = {},
    val onRainWindowStep: (Int) -> Unit = {},
    val onTempLowStep: (Int) -> Unit = {},
    val onTempHighStep: (Int) -> Unit = {},
)

/** Configurable rain/temperature alert thresholds (R2.02). */
@Composable
fun WeatherSettingsSection(viewModel: WeatherSettingsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WeatherSettingsContent(
        state = state,
        actions = WeatherSettingsActions(
            onRainThresholdStep = viewModel::onRainThresholdStep,
            onRainWindowStep = viewModel::onRainWindowStep,
            onTempLowStep = viewModel::onTempLowStep,
            onTempHighStep = viewModel::onTempHighStep,
        ),
    )
}

@Composable
internal fun WeatherSettingsContent(
    state: WeatherSettingsUiState,
    actions: WeatherSettingsActions,
    modifier: Modifier = Modifier,
) {
    SectionCard(title = stringResource(R.string.settings_weather_title), modifier = modifier) {
        ThresholdStepper(
            state = ThresholdStepperState(
                label = stringResource(R.string.settings_weather_rain_threshold),
                value = stringResource(R.string.settings_weather_percent_value, state.rainThreshold),
                current = state.rainThreshold.toDouble(),
                spec = RAIN_THRESHOLD_SPEC,
                decreaseTag = RAIN_THRESHOLD_DECREASE_TAG,
                increaseTag = RAIN_THRESHOLD_INCREASE_TAG,
            ),
            onStep = actions.onRainThresholdStep,
        )
        ThresholdStepper(
            state = ThresholdStepperState(
                label = stringResource(R.string.settings_weather_rain_window),
                value = stringResource(R.string.settings_weather_hours_value, state.rainWindow),
                current = state.rainWindow.toDouble(),
                spec = RAIN_WINDOW_SPEC,
                decreaseTag = RAIN_WINDOW_DECREASE_TAG,
                increaseTag = RAIN_WINDOW_INCREASE_TAG,
            ),
            onStep = actions.onRainWindowStep,
        )
        ThresholdStepper(
            state = ThresholdStepperState(
                label = stringResource(R.string.settings_weather_temp_low),
                value = stringResource(
                    R.string.settings_weather_temperature_value,
                    formatTemperature(value = state.tempLow),
                ),
                current = state.tempLow,
                spec = TEMPERATURE_SPEC,
                decreaseTag = TEMP_LOW_DECREASE_TAG,
                increaseTag = TEMP_LOW_INCREASE_TAG,
            ),
            onStep = actions.onTempLowStep,
        )
        ThresholdStepper(
            state = ThresholdStepperState(
                label = stringResource(R.string.settings_weather_temp_high),
                value = stringResource(
                    R.string.settings_weather_temperature_value,
                    formatTemperature(value = state.tempHigh),
                ),
                current = state.tempHigh,
                spec = TEMPERATURE_SPEC,
                decreaseTag = TEMP_HIGH_DECREASE_TAG,
                increaseTag = TEMP_HIGH_INCREASE_TAG,
            ),
            onStep = actions.onTempHighStep,
        )
    }
}

private data class ThresholdStepperState(
    val label: String,
    val value: String,
    val current: Double,
    val spec: WeatherThresholdSpec,
    val decreaseTag: String,
    val increaseTag: String,
)

@Composable
private fun ThresholdStepper(state: ThresholdStepperState, onStep: (Int) -> Unit) {
    val decreaseDescription = stringResource(R.string.settings_weather_decrease, state.label)
    val increaseDescription = stringResource(R.string.settings_weather_increase, state.label)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = state.label,
            modifier = Modifier.weight(weight = 1f),
            style = MaterialTheme.typography.bodyMedium,
        )
        IconButton(
            onClick = { onStep(-1) },
            enabled = state.spec.canDecrease(current = state.current),
            modifier = Modifier.testTag(tag = state.decreaseTag),
        ) {
            Text(
                text = "-",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { contentDescription = decreaseDescription },
            )
        }
        Text(
            text = state.value,
            modifier = Modifier.width(width = VALUE_WIDTH_DP.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
        IconButton(
            onClick = { onStep(1) },
            enabled = state.spec.canIncrease(current = state.current),
            modifier = Modifier.testTag(tag = state.increaseTag),
        ) {
            Text(
                text = "+",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { contentDescription = increaseDescription },
            )
        }
    }
}
