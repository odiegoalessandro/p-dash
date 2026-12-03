package dev.personaldashboard.core.authentication

import dev.personaldashboard.core.network.NetworkModule
import dev.personaldashboard.core.network.RetrofitFactory
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test

class GoogleUserInfoSourceTest {

    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    private val client = OkHttpClient.Builder().build()

    @Test
    fun fetchAccountParsesIdentityAndSendsBearerToken() {
        enqueueJson("""{"sub":"subject-123","email":"person@example.com","name":"Person"}""")

        val account = runBlocking { source().fetchAccount(TEST_TOKEN) }

        assertEquals(GoogleAccount(TEST_SUBJECT, TEST_EMAIL, "Person"), account)
        val request = serverRule.server.takeRequest()
        assertEquals("/oauth2/v3/userinfo", request.url.encodedPath)
        assertEquals("Bearer $TEST_TOKEN", request.headers["Authorization"])
    }

    @Test
    fun missingSubjectFailsWithMissingSubject() {
        enqueueJson("""{"email":"person@example.com"}""")

        assertEquals(AccountIdentityFailure.MISSING_SUBJECT, failureOf().failure)
    }

    @Test
    fun blankSubjectFailsWithMissingSubject() {
        enqueueJson("""{"sub":"   ","email":"person@example.com"}""")

        assertEquals(AccountIdentityFailure.MISSING_SUBJECT, failureOf().failure)
    }

    @Test
    fun httpErrorMapsToRequestFailed() {
        enqueueJson("""{"error":"boom"}""", code = 500)

        assertEquals(AccountIdentityFailure.REQUEST_FAILED, failureOf().failure)
    }

    @Test
    fun malformedJsonMapsToMalformedResponse() {
        enqueueJson("not-json")

        assertEquals(AccountIdentityFailure.MALFORMED_RESPONSE, failureOf().failure)
    }

    @Test
    fun ioFailureMapsToRequestFailed() {
        serverRule.server.close()

        assertEquals(AccountIdentityFailure.REQUEST_FAILED, failureOf().failure)
    }

    private fun source(): GoogleUserInfoSource {
        val factory: RetrofitFactory = NetworkModule.provideRetrofitFactory(client, NetworkModule.provideJson())
        return GoogleUserInfoSource(factory, serverRule.server.url("/").toString())
    }

    private fun enqueueJson(body: String, code: Int = 200) {
        serverRule.server.enqueue(
            MockResponse.Builder()
                .code(code)
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .body(body)
                .build(),
        )
    }

    private fun failureOf(): AccountIdentityException =
        assertThrows(AccountIdentityException::class.java) {
            runBlocking { source().fetchAccount(TEST_TOKEN) }
        }
}
