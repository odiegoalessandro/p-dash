package dev.personaldashboard.core.model

import java.time.Instant
import java.time.LocalDate

/** A fixed forecast location; no GPS is used, so coordinates are configured data. */
data class WeatherLocation(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val enabled: Boolean = true,
    val sortOrder: Int = 0,
)

/**
 * The latest forecast snapshot for one location. [fetchedAt] drives freshness
 * and alert suppression; only one snapshot per location is retained.
 */
data class WeatherSnapshot(
    val locationId: String,
    val fetchedAt: Instant,
    val timezone: String,
    val utcOffsetSeconds: Int,
    val currentTempC: Double? = null,
    val currentWeatherCode: Int? = null,
    val currentPrecipMm: Double? = null,
    val todayMinC: Double? = null,
    val todayMaxC: Double? = null,
    val todayWeatherCode: Int? = null,
    val validUntil: Instant? = null,
    val attribution: String,
)

data class WeatherHourly(
    val locationId: String,
    val validAt: Instant,
    val temperatureC: Double? = null,
    val precipitationProbabilityPct: Int? = null,
    val weatherCode: Int? = null,
    val precipitationMm: Double? = null,
)

data class WeatherDaily(
    val locationId: String,
    val date: LocalDate,
    val weatherCode: Int? = null,
    val tempMaxC: Double? = null,
    val tempMinC: Double? = null,
    val precipProbMaxPct: Int? = null,
)

enum class WeatherAlertType {
    RAIN,
    THUNDERSTORM,
    TEMP_LOW,
    TEMP_HIGH,
}

/**
 * One fired-or-pending alert. [dedupKey] is stable per
 * `type|location|bucket`, so repeated refreshes insert at most once.
 */
data class WeatherAlertEvent(
    val dedupKey: String,
    val locationId: String,
    val alertType: WeatherAlertType,
    val eventBucket: String,
    val forecastFetchedAt: Instant,
    val notifiedAt: Instant? = null,
    val notificationId: Int? = null,
)
