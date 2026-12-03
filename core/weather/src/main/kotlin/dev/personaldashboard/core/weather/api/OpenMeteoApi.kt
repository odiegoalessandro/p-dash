package dev.personaldashboard.core.weather.api

import retrofit2.http.GET
import retrofit2.http.QueryMap

/**
 * The approved Open-Meteo endpoint (HTTPS, no API key). One call per location;
 * `timezone` is mandatory because daily aggregation depends on it. The query is
 * passed as a map because Open-Meteo takes ten flat parameters, which would
 * otherwise exceed the project's parameter-count limit.
 */
interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun forecast(@QueryMap query: Map<String, String>): OpenMeteoResponse
}

/** Exact request parameters documented in the weather specification. */
object OpenMeteoParameters {
    const val FORECAST_DAYS = 7
    const val TEMPERATURE_UNIT = "celsius"
    const val WIND_SPEED_UNIT = "kmh"
    const val PRECIPITATION_UNIT = "mm"
    const val CURRENT_FIELDS = "temperature_2m,weather_code,precipitation"
    const val HOURLY_FIELDS = "temperature_2m,precipitation_probability,weather_code,precipitation"
    const val DAILY_FIELDS =
        "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max"

    fun forecastQuery(
        latitude: Double,
        longitude: Double,
        timezone: String,
    ): Map<String, String> = mapOf(
        "latitude" to latitude.toString(),
        "longitude" to longitude.toString(),
        "timezone" to timezone,
        "forecast_days" to FORECAST_DAYS.toString(),
        "temperature_unit" to TEMPERATURE_UNIT,
        "wind_speed_unit" to WIND_SPEED_UNIT,
        "precipitation_unit" to PRECIPITATION_UNIT,
        "current" to CURRENT_FIELDS,
        "hourly" to HOURLY_FIELDS,
        "daily" to DAILY_FIELDS,
    )
}
