package dev.personaldashboard.core.weather.alerts

import dev.personaldashboard.core.model.WeatherAlertEvent
import dev.personaldashboard.core.model.WeatherAlertType
import dev.personaldashboard.core.model.WeatherHourly
import dev.personaldashboard.core.model.WeatherSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class WeatherAlertEvaluatorTest {
    private val evaluator = WeatherAlertEvaluator()
    private val settings = WeatherAlertSettings()

    @Test
    fun rainAlertFiresWhenTheWindowReachesTheThreshold() {
        val rain = rainEvent(
            listOf(
                hourly(at(0), precipitationProbabilityPct = 10),
                hourly(at(1), precipitationProbabilityPct = 70),
            ),
        )

        assertNotNull(rain)
        assertEquals("RAIN|sorocaba|2026-01-02T13", rain!!.dedupKey)
        assertEquals(rain.dedupKey.hashCode(), rain.notificationId)
        assertEquals(WeatherAlertType.RAIN, rain.alertType)
    }

    @Test
    fun rainAlertDoesNotFireBelowTheThreshold() {
        assertNull(rainEvent(listOf(hourly(at(1), precipitationProbabilityPct = 69))))
    }

    @Test
    fun rainAlertIgnoresHoursOutsideTheConfiguredWindow() {
        val slots = listOf(
            hourly(at(0), precipitationProbabilityPct = 5),
            hourly(at(1), precipitationProbabilityPct = 5),
            hourly(at(2), precipitationProbabilityPct = 5),
            hourly(at(3), precipitationProbabilityPct = 95),
        )

        assertNull(rainEvent(slots))

        val widened = settings.copy(rainWindowHours = 4)
        val event = evaluator.evaluate(snapshot(), slots, widened, NOW)
            .singleOrNull { it.alertType == WeatherAlertType.RAIN }
        assertNotNull(event)
    }

    @Test
    fun rainAlertIsDisabledWhenTheWindowIsZero() {
        val disabled = settings.copy(rainWindowHours = 0)

        assertTrue(
            evaluator.evaluate(
                snapshot(),
                listOf(hourly(at(1), precipitationProbabilityPct = 99)),
                disabled,
                NOW,
            ).isEmpty(),
        )
    }

    @Test
    fun rainAlertSkipsSlotsWithoutAProbability() {
        assertNull(rainEvent(listOf(hourly(at(0)), hourly(at(1)))))
    }

    @Test
    fun thunderstormFiresForEveryStormCodeWithinTheHorizon() {
        listOf(95, 96, 99).forEach { code ->
            val storm = evaluator.evaluate(
                snapshot(),
                listOf(hourly(at(2), weatherCode = code)),
                settings,
                NOW,
            ).singleOrNull { it.alertType == WeatherAlertType.THUNDERSTORM }

            assertNotNull("code $code must alert", storm)
            assertEquals("THUNDERSTORM|sorocaba|2026-01-02", storm!!.dedupKey)
        }
    }

    @Test
    fun thunderstormOutsideTheHorizonIsIgnored() {
        val later = settings.thunderstormHorizonHours + 1L

        assertTrue(
            evaluator.evaluate(
                snapshot(),
                listOf(hourly(at(later), weatherCode = 95)),
                settings,
                NOW,
            ).isEmpty(),
        )
    }

    @Test
    fun nonStormCodesDoNotFireThunderstorm() {
        assertNull(
            evaluator.evaluate(snapshot(), listOf(hourly(at(2), weatherCode = 61)), settings, NOW)
                .singleOrNull { it.alertType == WeatherAlertType.THUNDERSTORM },
        )
    }

    @Test
    fun lowTemperatureFiresAtTheThreshold() {
        val event = evaluator.evaluate(snapshot(), listOf(hourly(at(1), temperatureC = 10.0)), settings, NOW)
            .singleOrNull { it.alertType == WeatherAlertType.TEMP_LOW }

        assertNotNull(event)
        assertEquals("TEMP_LOW|sorocaba|2026-01-02", event!!.dedupKey)
    }

    @Test
    fun highTemperatureFiresAtTheThreshold() {
        val event = evaluator.evaluate(snapshot(), listOf(hourly(at(1), temperatureC = 35.0)), settings, NOW)
            .singleOrNull { it.alertType == WeatherAlertType.TEMP_HIGH }

        assertNotNull(event)
        assertEquals("TEMP_HIGH|sorocaba|2026-01-02", event!!.dedupKey)
    }

    @Test
    fun comfortableTemperaturesDoNotFire() {
        assertTrue(
            evaluator.evaluate(snapshot(), listOf(hourly(at(1), temperatureC = 22.0)), settings, NOW)
                .isEmpty(),
        )
    }

    @Test
    fun nullTemperatureIsIgnored() {
        assertTrue(evaluator.evaluate(snapshot(), listOf(hourly(at(1))), settings, NOW).isEmpty())
    }

    @Test
    fun staleForecastIsSuppressed() {
        val stale = snapshot(fetchedAt = NOW.minusSeconds(91L * 60L))

        assertTrue(
            evaluator.evaluate(
                stale,
                listOf(hourly(at(1), precipitationProbabilityPct = 99, weatherCode = 95, temperatureC = 5.0)),
                settings,
                NOW,
            ).isEmpty(),
        )
    }

    @Test
    fun forecastAtTheAgeLimitIsStillEvaluated() {
        val atLimit = snapshot(fetchedAt = NOW.minusSeconds(90L * 60L))

        val events = evaluator.evaluate(
            atLimit,
            listOf(hourly(at(1), precipitationProbabilityPct = 99)),
            settings,
            NOW,
        )

        assertTrue(events.any { it.alertType == WeatherAlertType.RAIN })
    }

    @Test
    fun independentRulesProduceIndependentEvents() {
        val events = evaluator.evaluate(
            snapshot(),
            listOf(hourly(at(1), precipitationProbabilityPct = 90, weatherCode = 95, temperatureC = 5.0)),
            settings,
            NOW,
        )

        assertEquals(
            setOf(
                WeatherAlertType.RAIN,
                WeatherAlertType.THUNDERSTORM,
                WeatherAlertType.TEMP_LOW,
            ),
            events.map { it.alertType }.toSet(),
        )
    }

    @Test
    fun locationsProduceDistinctDeduplicationKeys() {
        val slots = listOf(hourly(at(1), precipitationProbabilityPct = 90))
        val sorocaba = evaluator.evaluate(snapshot(locationId = "sorocaba"), slots, settings, NOW).single()
        val santoAmaro = evaluator.evaluate(snapshot(locationId = "santo_amaro"), slots, settings, NOW).single()

        assertEquals("RAIN|sorocaba|2026-01-02T13", sorocaba.dedupKey)
        assertEquals("RAIN|santo_amaro|2026-01-02T13", santoAmaro.dedupKey)
    }

    private fun rainEvent(slots: List<WeatherHourly>): WeatherAlertEvent? =
        evaluator.evaluate(snapshot(), slots, settings, NOW)
            .singleOrNull { it.alertType == WeatherAlertType.RAIN }

    private fun snapshot(
        fetchedAt: Instant = NOW,
        locationId: String = LOCATION_ID,
    ): WeatherSnapshot = WeatherSnapshot(
        locationId = locationId,
        fetchedAt = fetchedAt,
        timezone = TIMEZONE,
        utcOffsetSeconds = -10_800,
        attribution = "Open-Meteo.com (CC BY 4.0)",
    )

    private fun hourly(
        validAt: Instant,
        temperatureC: Double? = null,
        precipitationProbabilityPct: Int? = null,
        weatherCode: Int? = null,
    ): WeatherHourly = WeatherHourly(
        locationId = LOCATION_ID,
        validAt = validAt,
        temperatureC = temperatureC,
        precipitationProbabilityPct = precipitationProbabilityPct,
        weatherCode = weatherCode,
    )

    private fun at(hoursFromNow: Long): Instant = NOW.plusSeconds(hoursFromNow * 3_600L)

    private companion object {
        const val LOCATION_ID = "sorocaba"
        const val TIMEZONE = "America/Sao_Paulo"

        /** 15:00 UTC == 12:00 in São Paulo (UTC-3). */
        val NOW: Instant = Instant.parse("2026-01-02T15:00:00Z")
    }
}
