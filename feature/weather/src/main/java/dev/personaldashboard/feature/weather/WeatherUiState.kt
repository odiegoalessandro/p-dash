package dev.personaldashboard.feature.weather

import dev.personaldashboard.core.weather.freshness.ForecastFreshness
import dev.personaldashboard.core.weather.repository.WeatherFailure

/**
 * Render-ready weather state. [loading] is only true before Room emits its first
 * cache read; everything else renders from cached data, so an offline refresh
 * failure never hides the last forecast.
 */
data class WeatherUiState(
    val loading: Boolean = true,
    val locations: List<WeatherLocationUi> = emptyList(),
    val refreshing: Boolean = false,
    val failure: WeatherFailure? = null,
)

/** One fixed location and the latest cached forecast for it, formatted for display. */
data class WeatherLocationUi(
    val id: String,
    val name: String,
    val hasData: Boolean,
    val temperatureC: Double? = null,
    val condition: String? = null,
    val minC: Double? = null,
    val maxC: Double? = null,
    val updatedAtLabel: String? = null,
    val freshness: ForecastFreshness? = null,
)
