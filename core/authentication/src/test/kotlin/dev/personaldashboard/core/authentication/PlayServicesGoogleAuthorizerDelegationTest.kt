package dev.personaldashboard.core.authentication

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlayServicesGoogleAuthorizerDelegationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val client = FakeGoogleIdentityClient()
    private val authorizer = PlayServicesGoogleAuthorizer(client)
    private lateinit var activity: Activity

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    }

    @Test
    fun authorizeDelegatesScopesAndMapsGrantedToken() = runBlocking {
        client.authorizeOutcome = IdentityAuthorization(TEST_TOKEN, listOf(TEST_FEATURE_SCOPE), false, null)

        val outcome = authorizer.authorize(activity, setOf(TEST_FEATURE_SCOPE), forceAccountSelection = true)

        assertEquals(AuthorizationOutcome.Granted(TEST_TOKEN, setOf(TEST_FEATURE_SCOPE)), outcome)
        assertEquals(setOf(TEST_FEATURE_SCOPE), client.authorizedScopes.single())
        assertEquals(true, client.forcedSelections.single())
    }

    @Test
    fun authorizeMapsResolutionToConsentRequirement() = runBlocking {
        val intent = pendingIntent()
        client.authorizeOutcome = IdentityAuthorization(null, emptyList(), true, intent)

        val outcome = authorizer.authorize(activity, setOf(TEST_FEATURE_SCOPE), false)

        assertSame(intent, (outcome as AuthorizationOutcome.ResolutionRequired).pendingIntent)
    }

    @Test
    fun authorizeMapsApiExceptionToFailure() = runBlocking {
        client.authorizeFailure = ApiException(Status(STATUS_INTERNAL_ERROR))

        assertEquals(
            AuthorizationOutcome.Failed,
            authorizer.authorize(activity, setOf(TEST_FEATURE_SCOPE), false),
        )
    }

    @Test
    fun consentMapsDenialAndFailure() = runBlocking {
        assertEquals(AuthorizationOutcome.Denied, authorizer.consentResult(activity, Intent()))

        client.consentFailure = ApiException(Status(STATUS_INTERNAL_ERROR))

        assertEquals(AuthorizationOutcome.Failed, authorizer.consentResult(activity, Intent()))
    }

    @Test
    fun authorizeMapsUnregisteredClientToNotRegistered() = runBlocking {
        client.authorizeFailure = unregisteredClient()

        assertEquals(
            AuthorizationOutcome.NotRegistered,
            authorizer.authorize(activity, setOf(TEST_FEATURE_SCOPE), false),
        )
    }

    @Test
    fun consentMapsUnregisteredClientToNotRegistered() = runBlocking {
        client.consentFailure = unregisteredClient()

        assertEquals(AuthorizationOutcome.NotRegistered, authorizer.consentResult(activity, Intent()))
    }

    @Test
    fun clearTokenReturnsTheClientResult() = runBlocking {
        client.clearTokenResult = false

        assertFalse(authorizer.clearToken(TEST_TOKEN))
        assertEquals(TEST_TOKEN, client.clearedTokens.single())
    }

    @Test
    fun clearTokenSwallowsApiException() = runBlocking {
        client.clearTokenFailure = ApiException(Status(STATUS_INTERNAL_ERROR))

        assertFalse(authorizer.clearToken(TEST_TOKEN))
    }

    @Test
    fun revokeAccessReturnsTheClientResult() = runBlocking {
        assertTrue(authorizer.revokeAccess(TEST_EMAIL, GoogleScopes.IDENTITY + GoogleScopes.TASKS))
        assertEquals(TEST_EMAIL, client.revokedAccounts.single())
    }

    @Test
    fun revokeAccessSwallowsApiException() = runBlocking {
        client.revokeAccessFailure = ApiException(Status(STATUS_INTERNAL_ERROR))

        assertFalse(authorizer.revokeAccess(TEST_EMAIL, GoogleScopes.IDENTITY + GoogleScopes.TASKS))
    }

    private fun pendingIntent(): PendingIntent =
        PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)

    private fun unregisteredClient(): ApiException =
        ApiException(
            Status(STATUS_INTERNAL_ERROR, "8: [8] Unknown error [status=UNREGISTERED_ON_API_CONSOLE]"),
        )

    private companion object {
        const val STATUS_INTERNAL_ERROR = 8
    }
}
