package dev.personaldashboard.core.network

import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import javax.inject.Provider

class AuthHeaderInterceptorTest {

    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private val httpClient = OkHttpClient.Builder().build()

    @Test
    fun addsBearerHeaderWhenTokenIsAvailable() {
        serverRule.server.enqueue(okResponse())

        val client = httpClient.newBuilder()
            .addInterceptor(AuthHeaderInterceptor(Provider { AccessTokenProvider { TEST_TOKEN } }))
            .build()
        execute(client, serverRule.server.url("/ping").toString())

        val recorded = serverRule.server.takeRequest()
        assertEquals("Bearer $TEST_TOKEN", recorded.headers[AUTHORIZATION_HEADER])
    }

    @Test
    fun omitsHeaderWhenProviderIsAbsent() {
        serverRule.server.enqueue(okResponse())

        val client = httpClient.newBuilder()
            .addInterceptor(AuthHeaderInterceptor(null))
            .build()
        execute(client, serverRule.server.url("/ping").toString())

        val recorded = serverRule.server.takeRequest()
        assertNull(recorded.headers[AUTHORIZATION_HEADER])
    }

    @Test
    fun omitsHeaderWhenProviderReturnsBlankToken() {
        serverRule.server.enqueue(okResponse())

        val client = httpClient.newBuilder()
            .addInterceptor(AuthHeaderInterceptor(Provider { AccessTokenProvider { "   " } }))
            .build()
        execute(client, serverRule.server.url("/ping").toString())

        val recorded = serverRule.server.takeRequest()
        assertNull(recorded.headers[AUTHORIZATION_HEADER])
    }

    private fun okResponse() = MockResponse.Builder().code(200).body("ok").build()

    private fun execute(client: OkHttpClient, url: String) {
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            assertEquals(200, response.code)
        }
    }

    private companion object {
        const val TEST_TOKEN = "test-token"
        const val AUTHORIZATION_HEADER = "Authorization"
    }
}
