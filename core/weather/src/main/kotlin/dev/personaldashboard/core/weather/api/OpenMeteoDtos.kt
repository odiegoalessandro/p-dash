package dev.personaldashboard.core.weather.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Open-Meteo forecast response for a single location. Every field is optional
 * because the API may omit sections, return nulls or change shape without
 * notice; the mapper treats missing values as "unknown" and never crashes.
 */
@Serializable
data class OpenMeteoResponse(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String? = null,
    @SerialName("utc_offset_seconds") val utcOffsetSeconds: Int? = null,
    val current: OpenMeteoCurrent? = null,
    val hourly: OpenMeteoHourlyDto? = null,
    val daily: OpenMeteoDailyDto? = null,
)

@Serializable
data class OpenMeteoCurrent(
    val time: String? = null,
    @SerialName("temperature_2m") val temperatureC: Double? = null,
    @SerialName("weather_code") val weatherCode: Int? = null,
    val precipitation: Double? = null,
)

@Serializable
data class OpenMeteoHourlyDto(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperatureC: List<Double?> = emptyList(),
    @SerialName("precipitation_probability") val precipitationProbabilityPct: List<Int?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
)

@Serializable
data class OpenMeteoDailyDto(
    val time: List<String> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max") val temperatureMaxC: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val temperatureMinC: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max") val precipitationProbabilityMaxPct: List<Int?> = emptyList(),
)
