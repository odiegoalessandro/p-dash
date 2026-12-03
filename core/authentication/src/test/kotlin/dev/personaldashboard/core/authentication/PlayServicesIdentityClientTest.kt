package dev.personaldashboard.core.authentication

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Covers the request-building and snapshot-mapping halves of the GMS adapter; IPC itself is not reachable. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlayServicesIdentityClientTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val client = PlayServicesIdentityClient(context)

    @Test
    fun buildRequestMapsScopesAndSelectsAccountPrompt() {
        val request = client.buildRequest(setOf(SCOPE_A, SCOPE_B), forceAccountSelection = true)

        assertEquals(setOf(SCOPE_A, SCOPE_B), request.requestedScopes.map { it.scopeUri }.toSet())
        assertEquals(AuthorizationRequest.Prompt.SELECT_ACCOUNT, request.prompt)
    }

    @Test
    fun buildRequestKeepsNotSetPromptWhenSelectionIsNotForced() {
        val request = client.buildRequest(setOf(SCOPE_A), forceAccountSelection = false)

        assertEquals(AuthorizationRequest.Prompt.NOT_SET, request.prompt)
    }

    @Test
    fun toIdentityAuthorizationMapsTokenAndGrantedScopes() {
        val result = authorizationResult(accessToken = TEST_TOKEN, scopes = listOf(SCOPE_A))

        val snapshot = result.toIdentityAuthorization()

        assertEquals(TEST_TOKEN, snapshot.accessToken)
        assertEquals(listOf(SCOPE_A), snapshot.grantedScopes)
        assertFalse(snapshot.hasResolution)
        assertEquals(null, snapshot.pendingIntent)
    }

    @Test
    fun toIdentityAuthorizationMapsConsentResolution() {
        val intent = PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)
        val result = authorizationResult(accessToken = null, scopes = emptyList(), pendingIntent = intent)

        val snapshot = result.toIdentityAuthorization()

        assertEquals(null, snapshot.accessToken)
        assertTrue(snapshot.hasResolution)
        assertSame(intent, snapshot.pendingIntent)
    }

    private fun authorizationResult(
        accessToken: String?,
        scopes: List<String>,
        pendingIntent: PendingIntent? = null,
    ): AuthorizationResult =
        // Constructor order is serverAuthCode, accessToken, hostedDomain, scopes, account, intent.
        AuthorizationResult(null, accessToken, null, scopes, null, pendingIntent, Bundle())

    private companion object {
        const val SCOPE_A = TEST_FEATURE_SCOPE
        const val SCOPE_B = "https://www.googleapis.com/auth/drive.readonly"
    }
}
