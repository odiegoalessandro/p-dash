package dev.personaldashboard.core.weather.api

import dev.personaldashboard.core.network.NetworkModule
import dev.personaldashboard.core.weather.repository.WeatherFailure
import dev.personaldashboard.core.weather.repository.toWeatherFailure
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class OpenMeteoContractTest {
    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    @Test
    fun sendsTheDocumentedQueryParameters() {
        enqueue(okBody("{}"))

        runBlocking { call() }

        val request = serverRule.server.takeRequest()
        val url = request.url
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("-23.5015", url.queryParameter("latitude"))
        assertEquals("-47.4526", url.queryParameter("longitude"))
        assertEquals("America/Sao_Paulo", url.queryParameter("timezone"))
        assertEquals("7", url.queryParameter("forecast_days"))
        assertEquals("celsius", url.queryParameter("temperature_unit"))
        assertEquals("kmh", url.queryParameter("wind_speed_unit"))
        assertEquals("mm", url.queryParameter("precipitation_unit"))
        assertEquals(OpenMeteoParameters.CURRENT_FIELDS, url.queryParameter("current"))
        assertEquals(OpenMeteoParameters.HOURLY_FIELDS, url.queryParameter("hourly"))
        assertEquals(OpenMeteoParameters.DAILY_FIELDS, url.queryParameter("daily"))
    }

    @Test
    fun decodesTheForecastPayload() {
        enqueue(
            okBody(
                """
                {
                  "timezone": "America/Sao_Paulo",
                  "utc_offset_seconds": -10800,
                  "current": {"time": "2026-01-02T12:00", "temperature_2m": 24.5, "weather_code": 2},
                  "hourly": {
                    "time": ["2026-01-02T12:00"],
                    "temperature_2m": [24.0],
                    "precipitation_probability": [10],
                    "weather_code": [2],
                    "precipitation": [0.0]
                  },
                  "daily": {
                    "time": ["2026-01-02"],
                    "weather_code": [3],
                    "temperature_2m_max": [28.0],
                    "temperature_2m_min": [17.0],
                    "precipitation_probability_max": [40]
                  }
                }
                """.trimIndent(),
            ),
        )

        val response = runBlocking { call() }

        assertEquals("America/Sao_Paulo", response.timezone)
        assertEquals(-10_800, response.utcOffsetSeconds)
        assertEquals(24.5, response.current?.temperatureC)
        assertEquals(listOf("2026-01-02T12:00"), response.hourly?.time)
        assertEquals(28.0, response.daily?.temperatureMaxC?.single())
    }

    @Test
    fun malformedJsonMapsToMalformedResponse() {
        enqueue(okBody("not-json"))

        assertEquals(WeatherFailure.MALFORMED_RESPONSE, failure())
    }

    @Test
    fun serverErrorsMapToServerError() {
        enqueue(MockResponse.Builder().code(503).build())

        assertEquals(WeatherFailure.SERVER_ERROR, failure())
    }

    @Test
    fun notFoundMapsToNotFound() {
        enqueue(MockResponse.Builder().code(404).build())

        assertEquals(WeatherFailure.NOT_FOUND, failure())
    }

    @Test
    fun forbiddenMapsToForbidden() {
        enqueue(MockResponse.Builder().code(403).build())

        assertEquals(WeatherFailure.FORBIDDEN, failure())
    }

    @Test
    fun rateLimitMapsToRateLimited() {
        enqueue(MockResponse.Builder().code(429).build())

        assertEquals(WeatherFailure.RATE_LIMITED, failure())
    }

    @Test
    fun unexpectedStatusMapsToUnexpected() {
        enqueue(MockResponse.Builder().code(418).build())

        assertEquals(WeatherFailure.UNEXPECTED, failure())
    }

    @Test
    fun emptyHourlySectionDecodesToEmptyLists() {
        enqueue(okBody("""{"hourly":{}}"""))

        val response = runBlocking { call() }

        assertEquals(emptyList<String>(), response.hourly?.time)
        assertNull(response.daily)
    }

    private fun api(): OpenMeteoApi =
        NetworkModule.provideRetrofitFactory(OkHttpClient(), NetworkModule.provideJson())
            .create(serverRule.server.url("/").toString(), OpenMeteoApi::class.java)

    private suspend fun call(): OpenMeteoResponse = api().forecast(
        OpenMeteoParameters.forecastQuery(
            latitude = -23.5015,
            longitude = -47.4526,
            timezone = "America/Sao_Paulo",
        ),
    )

    private fun failure(): WeatherFailure {
        val thrown = runCatching { runBlocking { call() } }.exceptionOrNull()
        return checkNotNull(thrown) { "expected the call to fail" }.toWeatherFailure()
    }

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String): MockResponse = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .body(body)
        .build()
}
