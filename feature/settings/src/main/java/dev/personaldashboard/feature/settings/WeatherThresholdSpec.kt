package dev.personaldashboard.feature.settings

import kotlin.math.floor

internal const val RAIN_THRESHOLD_MIN_PCT = 0.0
internal const val RAIN_THRESHOLD_MAX_PCT = 100.0
internal const val RAIN_THRESHOLD_STEP_PCT = 5.0
internal const val RAIN_WINDOW_MIN_HOURS = 1.0
internal const val RAIN_WINDOW_MAX_HOURS = 24.0
internal const val RAIN_WINDOW_STEP_HOURS = 1.0
internal const val TEMPERATURE_MIN_C = -20.0
internal const val TEMPERATURE_MAX_C = 50.0
internal const val TEMPERATURE_STEP_C = 1.0

/**
 * Valid domain of one editable weather threshold. The stepper controls and the
 * view model share it so the value can never be stepped outside the range.
 */
internal data class WeatherThresholdSpec(
    val min: Double,
    val max: Double,
    val step: Double,
) {
    fun clamp(value: Double): Double = value.coerceIn(minimumValue = min, maximumValue = max)

    /** Moves [current] by [delta] steps, stopping at the nearest bound. */
    fun steppedBy(current: Double, delta: Int): Double = clamp(value = current + step * delta)

    fun canDecrease(current: Double): Boolean = current > min

    fun canIncrease(current: Double): Boolean = current < max
}

internal val RAIN_THRESHOLD_SPEC = WeatherThresholdSpec(
    min = RAIN_THRESHOLD_MIN_PCT,
    max = RAIN_THRESHOLD_MAX_PCT,
    step = RAIN_THRESHOLD_STEP_PCT,
)

internal val RAIN_WINDOW_SPEC = WeatherThresholdSpec(
    min = RAIN_WINDOW_MIN_HOURS,
    max = RAIN_WINDOW_MAX_HOURS,
    step = RAIN_WINDOW_STEP_HOURS,
)

internal val TEMPERATURE_SPEC = WeatherThresholdSpec(
    min = TEMPERATURE_MIN_C,
    max = TEMPERATURE_MAX_C,
    step = TEMPERATURE_STEP_C,
)

/** Renders a temperature without a trailing zero so "10 °C" stays readable. */
internal fun formatTemperature(value: Double): String =
    if (value == floor(x = value)) value.toInt().toString() else value.toString()
