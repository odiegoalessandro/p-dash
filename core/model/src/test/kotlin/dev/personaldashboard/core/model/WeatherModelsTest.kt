package dev.personaldashboard.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class WeatherModelsTest {
    private val fetchedAt: Instant = Instant.parse("2026-03-01T11:30:00Z")

    @Test
    fun locationKeepsConfiguredCoordinatesAndDefaults() {
        val location = WeatherLocation("sorocaba", "Sorocaba", -23.5, -47.45, "America/Sao_Paulo")

        assertEquals("sorocaba", location.id)
        assertEquals("Sorocaba", location.name)
        assertEquals(-23.5, location.latitude, 0.0)
        assertEquals(-47.45, location.longitude, 0.0)
        assertEquals("America/Sao_Paulo", location.timezone)
        assertTrue(location.enabled)
        assertEquals(0, location.sortOrder)
        assertEquals(location, location.copy())
        assertEquals(location.hashCode(), location.copy().hashCode())
        assertNotEquals(location, location.copy(enabled = false))
    }

    @Test
    fun snapshotExposesEveryForecastField() {
        val snapshot = WeatherSnapshot(
            locationId = "sorocaba",
            fetchedAt = fetchedAt,
            timezone = "America/Sao_Paulo",
            utcOffsetSeconds = -10800,
            currentTempC = 24.0,
            currentWeatherCode = 2,
            currentPrecipMm = 0.0,
            todayMinC = 18.0,
            todayMaxC = 29.0,
            todayWeatherCode = 3,
            validUntil = fetchedAt.plusSeconds(3600),
            attribution = "Open-Meteo",
        )

        assertEquals("sorocaba", snapshot.locationId)
        assertEquals(fetchedAt, snapshot.fetchedAt)
        assertEquals(-10800, snapshot.utcOffsetSeconds)
        assertEquals(24.0, snapshot.currentTempC ?: Double.NaN, 0.0)
        assertEquals(2, snapshot.currentWeatherCode)
        assertEquals(18.0, snapshot.todayMinC ?: Double.NaN, 0.0)
        assertEquals(29.0, snapshot.todayMaxC ?: Double.NaN, 0.0)
        assertEquals("Open-Meteo", snapshot.attribution)
        assertEquals(snapshot, snapshot.copy())
        assertEquals(snapshot.hashCode(), snapshot.copy().hashCode())
        assertNotEquals(snapshot, snapshot.copy(currentTempC = 25.0))
        assertTrue(snapshot.toString().contains("Open-Meteo"))
    }

    @Test
    fun hourlyEntryDefaultsToUnknownValues() {
        val hourly = WeatherHourly("sorocaba", fetchedAt)

        assertEquals("sorocaba", hourly.locationId)
        assertEquals(fetchedAt, hourly.validAt)
        assertNull(hourly.temperatureC)
        assertNull(hourly.precipitationProbabilityPct)
        assertNull(hourly.weatherCode)
        assertNull(hourly.precipitationMm)
        assertEquals(hourly, hourly.copy())
        assertNotEquals(hourly, hourly.copy(temperatureC = 22.0))
    }

    @Test
    fun dailyEntryCarriesTheLocalDate() {
        val date = LocalDate.of(2026, 3, 1)
        val daily = WeatherDaily("sorocaba", date, weatherCode = 61, tempMaxC = 29.0, tempMinC = 18.0)

        assertEquals(date, daily.date)
        assertEquals(61, daily.weatherCode)
        assertEquals(29.0, daily.tempMaxC ?: Double.NaN, 0.0)
        assertEquals(18.0, daily.tempMinC ?: Double.NaN, 0.0)
        assertEquals(daily, daily.copy())
        assertNotEquals(daily, daily.copy(tempMaxC = 30.0))
    }

    @Test
    fun alertEventTracksDeliveryState() {
        val event = WeatherAlertEvent(
            dedupKey = "RAIN|sorocaba|2026-03-01T12",
            locationId = "sorocaba",
            alertType = WeatherAlertType.RAIN,
            eventBucket = "2026-03-01T12",
            forecastFetchedAt = fetchedAt,
        )

        assertNull(event.notifiedAt)
        assertNull(event.notificationId)
        assertEquals(WeatherAlertType.RAIN, event.alertType)
        assertEquals(event, event.copy())
        assertNotEquals(event, event.copy(notificationId = 7))
    }

    @Test
    fun alertTypesAreTheModeledRules() {
        assertEquals(
            listOf(
                WeatherAlertType.RAIN,
                WeatherAlertType.THUNDERSTORM,
                WeatherAlertType.TEMP_LOW,
                WeatherAlertType.TEMP_HIGH,
            ),
            WeatherAlertType.entries.toList(),
        )
    }
}
