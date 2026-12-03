package dev.personaldashboard.core.weather.alerts

import dev.personaldashboard.core.model.WeatherAlertEvent
import dev.personaldashboard.core.model.WeatherAlertType
import dev.personaldashboard.core.model.WeatherHourly
import dev.personaldashboard.core.model.WeatherSnapshot
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val HOUR_BUCKET_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH")
private val DAY_BUCKET_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private const val ONE_HOUR = 1L
private const val ONE_DAY = 1L
private const val NO_SLOT = -1

private data class TemperatureRule(
    val type: WeatherAlertType,
    val thresholdC: Double,
    val matches: (Double, Double) -> Boolean,
)

/**
 * Applies the approved alert rules from the weather specification. Pure: the
 * caller supplies `now`, so identical inputs always yield identical alerts.
 *
 * Alerting is suppressed whenever the snapshot is older than
 * [WeatherAlertSettings.maxForecastAgeMinutes]; expired cache never alerts.
 * The returned events already carry the `type|locationId|bucket` dedup key and
 * a stable notification id derived from it.
 */
class WeatherAlertEvaluator {
    fun evaluate(
        snapshot: WeatherSnapshot,
        hourly: List<WeatherHourly>,
        settings: WeatherAlertSettings,
        now: Instant,
    ): List<WeatherAlertEvent> {
        if (isForecastTooOld(snapshot, settings, now)) return emptyList()
        val zone = ZoneId.of(snapshot.timezone)
        val events = mutableListOf<WeatherAlertEvent>()
        rainAlert(snapshot, hourly, settings, now, zone)?.let(events::add)
        thunderstormAlert(snapshot, hourly, settings, now, zone)?.let(events::add)
        val forward = forwardSlots(hourly, now, settings)
        temperatureRules(settings)
            .mapNotNull { rule -> temperatureAlert(snapshot, forward, rule, now, zone) }
            .forEach(events::add)
        return events
    }

    private fun isForecastTooOld(
        snapshot: WeatherSnapshot,
        settings: WeatherAlertSettings,
        now: Instant,
    ): Boolean {
        val ageMinutes = Duration.between(snapshot.fetchedAt, now).toMinutes()
        return ageMinutes > settings.maxForecastAgeMinutes
    }

    private fun rainAlert(
        snapshot: WeatherSnapshot,
        hourly: List<WeatherHourly>,
        settings: WeatherAlertSettings,
        now: Instant,
        zone: ZoneId,
    ): WeatherAlertEvent? {
        if (settings.rainWindowHours <= 0) return null
        val windowStart = now.atZone(zone).truncatedTo(ChronoUnit.HOURS).toInstant()
        val firstIndex = hourly.indexOfFirst { !it.validAt.isBefore(windowStart) }
        val qualifying = if (firstIndex == NO_SLOT) {
            null
        } else {
            val windowEnd = minOf(firstIndex + settings.rainWindowHours, hourly.size)
            (firstIndex until windowEnd)
                .map(hourly::get)
                .firstOrNull { slot ->
                    slot.precipitationProbabilityPct?.let { it >= settings.rainProbabilityThresholdPct } == true
                }
        }
        return qualifying
            ?.takeIf { it.validAt.plus(ONE_HOUR, ChronoUnit.HOURS).isAfter(now) }
            ?.let { event(snapshot, WeatherAlertType.RAIN, it.validAt.atZone(zone).format(HOUR_BUCKET_FORMATTER)) }
    }

    private fun thunderstormAlert(
        snapshot: WeatherSnapshot,
        hourly: List<WeatherHourly>,
        settings: WeatherAlertSettings,
        now: Instant,
        zone: ZoneId,
    ): WeatherAlertEvent? = forwardSlots(hourly, now, settings)
        .firstOrNull { WmoWeatherCodes.isThunderstorm(it.weatherCode) }
        ?.takeIf { eventDayStillRunning(it.validAt, zone, now) }
        ?.let {
            event(
                snapshot,
                WeatherAlertType.THUNDERSTORM,
                it.validAt.atZone(zone).toLocalDate().format(DAY_BUCKET_FORMATTER),
            )
        }

    private fun temperatureAlert(
        snapshot: WeatherSnapshot,
        slots: List<WeatherHourly>,
        rule: TemperatureRule,
        now: Instant,
        zone: ZoneId,
    ): WeatherAlertEvent? {
        val qualifying = slots.firstOrNull { slot ->
            slot.temperatureC?.let { temperature -> rule.matches(temperature, rule.thresholdC) } == true
        }
        return qualifying
            ?.takeIf { eventDayStillRunning(it.validAt, zone, now) }
            ?.let {
                event(
                    snapshot,
                    rule.type,
                    it.validAt.atZone(zone).toLocalDate().format(DAY_BUCKET_FORMATTER),
                )
            }
    }

    private fun temperatureRules(settings: WeatherAlertSettings): List<TemperatureRule> = listOf(
        TemperatureRule(WeatherAlertType.TEMP_LOW, settings.tempLowC) { temperature, limit ->
            temperature <= limit
        },
        TemperatureRule(WeatherAlertType.TEMP_HIGH, settings.tempHighC) { temperature, limit ->
            temperature >= limit
        },
    )

    private fun forwardSlots(
        hourly: List<WeatherHourly>,
        now: Instant,
        settings: WeatherAlertSettings,
    ): List<WeatherHourly> {
        val horizonEnd = now.plus(settings.thunderstormHorizonHours.toLong(), ChronoUnit.HOURS)
        return hourly.filter { !it.validAt.isBefore(now) && !it.validAt.isAfter(horizonEnd) }
    }

    private fun eventDayStillRunning(instant: Instant, zone: ZoneId, now: Instant): Boolean {
        val endOfDay = instant.atZone(zone).toLocalDate().plusDays(ONE_DAY).atStartOfDay(zone).toInstant()
        return endOfDay.isAfter(now)
    }

    private fun event(
        snapshot: WeatherSnapshot,
        alertType: WeatherAlertType,
        bucket: String,
    ): WeatherAlertEvent {
        val dedupKey = "${alertType.name}|${snapshot.locationId}|$bucket"
        return WeatherAlertEvent(
            dedupKey = dedupKey,
            locationId = snapshot.locationId,
            alertType = alertType,
            eventBucket = bucket,
            forecastFetchedAt = snapshot.fetchedAt,
            notificationId = dedupKey.hashCode(),
        )
    }
}
