package dev.personaldashboard.core.weather

import dev.personaldashboard.core.model.WeatherLocation

/**
 * Fixed, GPS-free forecast locations approved in R2.01. Coordinates are
 * configured data; the app never requests a location permission.
 */
object WeatherDefaults {
    const val TIMEZONE = "America/Sao_Paulo"
    const val SOROCABA_ID = "sorocaba"
    const val SANTO_AMARO_ID = "santo_amaro"
    const val REFRESH_INTERVAL_MINUTES = 30

    val locations: List<WeatherLocation> = listOf(
        WeatherLocation(
            id = SOROCABA_ID,
            name = "Sorocaba",
            latitude = -23.5015,
            longitude = -47.4526,
            timezone = TIMEZONE,
            enabled = true,
            sortOrder = 0,
        ),
        WeatherLocation(
            id = SANTO_AMARO_ID,
            name = "Santo Amaro",
            latitude = -23.6558,
            longitude = -46.7081,
            timezone = TIMEZONE,
            enabled = true,
            sortOrder = 1,
        ),
    )

    val locationIds: List<String> = locations.map { it.id }
}
