package dev.personaldashboard.core.weather.alerts

private const val DEFAULT_RAIN_PROBABILITY_THRESHOLD_PCT = 70
private const val DEFAULT_RAIN_WINDOW_HOURS = 3
private const val DEFAULT_TEMP_LOW_C = 10.0
private const val DEFAULT_TEMP_HIGH_C = 35.0
private const val DEFAULT_THUNDERSTORM_HORIZON_HOURS = 24
private const val DEFAULT_MAX_FORECAST_AGE_MINUTES = 90
private const val DEFAULT_REFRESH_INTERVAL_MINUTES = 30

/** The model-derived alert disclaimer mandated by R2.02 and AC02. */
const val WEATHER_ALERT_DISCLAIMER =
    "previsão derivada de modelo; não é alerta oficial da Defesa Civil"

/**
 * Approved, configurable thresholds (R2.02). Defaults match the spec: rain at
 * or above 70% over the next 3 hours, storm codes within 24 hours, and
 * temperatures <= 10 C or >= 35 C in the same forward horizon. Refreshes run
 * every 30 minutes. [maxForecastAgeMinutes] gates alerts from stale cache.
 */
data class WeatherAlertSettings(
    val rainProbabilityThresholdPct: Int = DEFAULT_RAIN_PROBABILITY_THRESHOLD_PCT,
    val rainWindowHours: Int = DEFAULT_RAIN_WINDOW_HOURS,
    val tempLowC: Double = DEFAULT_TEMP_LOW_C,
    val tempHighC: Double = DEFAULT_TEMP_HIGH_C,
    val thunderstormHorizonHours: Int = DEFAULT_THUNDERSTORM_HORIZON_HOURS,
    val maxForecastAgeMinutes: Int = DEFAULT_MAX_FORECAST_AGE_MINUTES,
    val refreshIntervalMinutes: Int = DEFAULT_REFRESH_INTERVAL_MINUTES,
)
