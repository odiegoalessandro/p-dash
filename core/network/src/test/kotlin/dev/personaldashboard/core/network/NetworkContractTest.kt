package dev.personaldashboard.core.network

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

class NetworkContractTest {

    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private val json = NetworkModule.provideJson()

    @Test
    fun successDecodesTheBody() {
        enqueue(okBody("""{"temperature":19.0}"""))

        assertEquals(19.0, runBlocking { api().current() }.temperature, 0.0)
    }

    @Test
    fun malformedJsonMapsToMalformedResponse() {
        enqueue(okBody("not-json"))

        assertEquals(ApiFailure.MalformedResponse, failure())
    }

    @Test
    fun clientErrorsMapToSpecificFailures() {
        enqueue(MockResponse.Builder().code(401).build())
        assertEquals(ApiFailure.Unauthorized, failure())

        enqueue(MockResponse.Builder().code(403).build())
        assertEquals(ApiFailure.Forbidden, failure())

        enqueue(MockResponse.Builder().code(404).build())
        assertEquals(ApiFailure.NotFound, failure())
    }

    @Test
    fun rateLimitHonoursRetryAfterHeader() {
        enqueue(
            MockResponse.Builder()
                .code(429)
                .addHeader("Retry-After", "90")
                .build(),
        )

        assertEquals(ApiFailure.RateLimited(90_000L), failure())
    }

    @Test
    fun serverErrorsCarryTheStatusCode() {
        enqueue(MockResponse.Builder().code(503).build())

        assertEquals(ApiFailure.ServerError(503), failure())
    }

    @Test
    fun slowResponseMapsToTimeout() {
        enqueue(okBody("""{"temperature":19.0}""").newBuilder().bodyDelay(2, TimeUnit.SECONDS).build())

        val slowClient = OkHttpClient.Builder()
            .readTimeout(400, TimeUnit.MILLISECONDS)
            .build()

        assertEquals(ApiFailure.Timeout, failure(slowClient))
    }

    private fun api(client: OkHttpClient = OkHttpClient.Builder().build()): TemperatureApi =
        NetworkModule.provideRetrofitFactory(client, json)
            .create(serverRule.server.url("/").toString(), TemperatureApi::class.java)

    private fun failure(client: OkHttpClient = OkHttpClient.Builder().build()): ApiFailure {
        val thrown = runCatching { runBlocking { api(client).current() } }.exceptionOrNull()
        return checkNotNull(thrown) { "expected the call to fail" }.toApiFailure()
    }

    private fun enqueue(response: MockResponse) {
        serverRule.server.enqueue(response)
    }

    private fun okBody(body: String) = MockResponse.Builder()
        .code(200)
        .addHeader("Content-Type", "application/json; charset=utf-8")
        .body(body)
        .build()
}

@Serializable
internal data class Temperature(val temperature: Double)

internal interface TemperatureApi {
    @GET("current")
    suspend fun current(): Temperature
}
