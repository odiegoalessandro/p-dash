package dev.personaldashboard.core.weather.api

import dev.personaldashboard.core.model.WeatherDaily
import dev.personaldashboard.core.model.WeatherHourly
import dev.personaldashboard.core.model.WeatherLocation
import dev.personaldashboard.core.model.WeatherSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** One successfully mapped forecast, ready to be written atomically. */
data class WeatherForecastBundle(
    val snapshot: WeatherSnapshot,
    val hourly: List<WeatherHourly>,
    val daily: List<WeatherDaily>,
)

/**
 * Converts the Open-Meteo payload into domain rows. Arrays are joined by the
 * `time` array index, so a shorter parallel array yields nulls instead of an
 * exception, and unparseable timestamps are skipped rather than aborting.
 */
class OpenMeteoMapper {
    fun toBundle(
        location: WeatherLocation,
        response: OpenMeteoResponse,
        fetchedAt: Instant,
    ): WeatherForecastBundle {
        val zone = ZoneId.of(location.timezone)
        val hourly = mapHourly(location.id, response.hourly, zone)
        val daily = mapDaily(location.id, response.daily)
        val today = daily.firstOrNull()
        val snapshot = WeatherSnapshot(
            locationId = location.id,
            fetchedAt = fetchedAt,
            timezone = location.timezone,
            utcOffsetSeconds = response.utcOffsetSeconds ?: zone.rules.getOffset(fetchedAt).totalSeconds,
            currentTempC = response.current?.temperatureC,
            currentWeatherCode = response.current?.weatherCode,
            currentPrecipMm = response.current?.precipitation,
            todayMinC = today?.tempMinC,
            todayMaxC = today?.tempMaxC,
            todayWeatherCode = today?.weatherCode,
            validUntil = hourly.lastOrNull()?.validAt,
            attribution = ATTRIBUTION,
        )
        return WeatherForecastBundle(snapshot = snapshot, hourly = hourly, daily = daily)
    }

    private fun mapHourly(
        locationId: String,
        dto: OpenMeteoHourlyDto?,
        zone: ZoneId,
    ): List<WeatherHourly> {
        val hourly = dto ?: return emptyList()
        return hourly.time.mapIndexedNotNull { index, text ->
            parseInstant(text, zone)?.let { validAt ->
                WeatherHourly(
                    locationId = locationId,
                    validAt = validAt,
                    temperatureC = hourly.temperatureC.valueAt(index),
                    precipitationProbabilityPct = hourly.precipitationProbabilityPct.valueAt(index),
                    weatherCode = hourly.weatherCode.valueAt(index),
                    precipitationMm = hourly.precipitation.valueAt(index),
                )
            }
        }
    }

    private fun mapDaily(locationId: String, dto: OpenMeteoDailyDto?): List<WeatherDaily> {
        val daily = dto ?: return emptyList()
        return daily.time.mapIndexedNotNull { index, text ->
            parseDate(text)?.let { date ->
                WeatherDaily(
                    locationId = locationId,
                    date = date,
                    weatherCode = daily.weatherCode.valueAt(index),
                    tempMaxC = daily.temperatureMaxC.valueAt(index),
                    tempMinC = daily.temperatureMinC.valueAt(index),
                    precipProbMaxPct = daily.precipitationProbabilityMaxPct.valueAt(index),
                )
            }
        }
    }

    private fun parseInstant(text: String, zone: ZoneId): Instant? =
        runCatching { LocalDateTime.parse(text).atZone(zone).toInstant() }.getOrNull()

    private fun parseDate(text: String): LocalDate? =
        runCatching { LocalDate.parse(text) }.getOrNull()

    private companion object {
        const val ATTRIBUTION = "Open-Meteo.com (CC BY 4.0)"
    }
}

private fun <T> List<T>.valueAt(index: Int): T? = getOrNull(index)
