package dev.personaldashboard.core.weather.api

import dev.personaldashboard.core.model.WeatherLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class OpenMeteoMapperTest {
    private val mapper = OpenMeteoMapper()
    private val location = WeatherLocation(
        id = "sorocaba",
        name = "Sorocaba",
        latitude = -23.5015,
        longitude = -47.4526,
        timezone = "America/Sao_Paulo",
    )

    @Test
    fun mapsCurrentHourlyAndDailyValues() {
        val response = OpenMeteoResponse(
            timezone = "America/Sao_Paulo",
            utcOffsetSeconds = -10_800,
            current = OpenMeteoCurrent(
                time = "2026-01-02T00:00",
                temperatureC = 21.5,
                weatherCode = 2,
                precipitation = 0.1,
            ),
            hourly = OpenMeteoHourlyDto(
                time = listOf("2026-01-02T00:00", "2026-01-02T01:00"),
                temperatureC = listOf(19.0, 20.5),
                precipitationProbabilityPct = listOf(10, 20),
                weatherCode = listOf(1, 2),
                precipitation = listOf(0.0, 0.2),
            ),
            daily = OpenMeteoDailyDto(
                time = listOf("2026-01-02"),
                weatherCode = listOf(3),
                temperatureMaxC = listOf(28.0),
                temperatureMinC = listOf(17.0),
                precipitationProbabilityMaxPct = listOf(40),
            ),
        )

        val bundle = mapper.toBundle(location, response, NOW)

        assertEquals(21.5, bundle.snapshot.currentTempC)
        assertEquals(2, bundle.snapshot.currentWeatherCode)
        assertEquals(17.0, bundle.snapshot.todayMinC)
        assertEquals(28.0, bundle.snapshot.todayMaxC)
        assertEquals(-10_800, bundle.snapshot.utcOffsetSeconds)
        assertEquals("Open-Meteo.com (CC BY 4.0)", bundle.snapshot.attribution)
        assertEquals(2, bundle.hourly.size)
        assertEquals(20.5, bundle.hourly[1].temperatureC)
        assertEquals(20, bundle.hourly[1].precipitationProbabilityPct)
        assertEquals(bundle.hourly.last().validAt, bundle.snapshot.validUntil)
        assertEquals(1, bundle.daily.size)
        assertEquals(40, bundle.daily.first().precipProbMaxPct)
    }

    @Test
    fun shorterParallelArrayYieldsNullsInsteadOfFailing() {
        val response = OpenMeteoResponse(
            hourly = OpenMeteoHourlyDto(
                time = listOf("2026-01-02T00:00", "2026-01-02T01:00"),
                temperatureC = listOf(19.0),
            ),
        )

        val bundle = mapper.toBundle(location, response, NOW)

        assertEquals(2, bundle.hourly.size)
        assertNull(bundle.hourly[1].temperatureC)
        assertNull(bundle.hourly[1].weatherCode)
    }

    @Test
    fun unparseableHourlyTimestampIsSkipped() {
        val response = OpenMeteoResponse(
            hourly = OpenMeteoHourlyDto(
                time = listOf("not-a-time", "2026-01-02T01:00"),
                temperatureC = listOf(19.0, 20.5),
            ),
        )

        val bundle = mapper.toBundle(location, response, NOW)

        assertEquals(1, bundle.hourly.size)
        // "01:00" is local time in America/Sao_Paulo (UTC-3), i.e. 04:00 UTC.
        assertEquals(Instant.parse("2026-01-02T04:00:00Z"), bundle.hourly.single().validAt)
    }

    @Test
    fun missingSectionsProduceAnEmptyButUsableBundle() {
        val bundle = mapper.toBundle(location, OpenMeteoResponse(), NOW)

        assertTrue(bundle.hourly.isEmpty())
        assertTrue(bundle.daily.isEmpty())
        assertNull(bundle.snapshot.currentTempC)
        assertNull(bundle.snapshot.validUntil)
        assertEquals(location.timezone, bundle.snapshot.timezone)
        assertEquals(-10_800, bundle.snapshot.utcOffsetSeconds)
    }

    @Test
    fun unparseableDailyDateIsSkipped() {
        val response = OpenMeteoResponse(
            daily = OpenMeteoDailyDto(
                time = listOf("not-a-date"),
                weatherCode = listOf(2),
            ),
        )

        val bundle = mapper.toBundle(location, response, NOW)

        assertTrue(bundle.daily.isEmpty())
        assertNull(bundle.snapshot.todayMinC)
    }

    private companion object {
        val NOW: Instant = Instant.parse("2026-01-02T03:04:05Z")
    }
}
