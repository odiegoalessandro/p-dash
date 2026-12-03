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

class RetrofitFactoryTest {

    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    @Test
    fun decodesJsonWhileIgnoringUnknownKeys() {
        serverRule.server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .body("""{"temperature":21.5,"humidity":80}""")
                .build(),
        )
        val factory = NetworkModule.provideRetrofitFactory(
            OkHttpClient.Builder().build(),
            NetworkModule.provideJson(),
        )
        val api = factory.create(serverRule.server.url("/").toString(), WeatherApi::class.java)

        val snapshot = runBlocking { api.current() }

        assertEquals(21.5, snapshot.temperature, 0.0)
    }
}

@Serializable
internal data class WeatherSnapshot(val temperature: Double)

internal interface WeatherApi {
    @GET("weather")
    suspend fun current(): WeatherSnapshot
}
