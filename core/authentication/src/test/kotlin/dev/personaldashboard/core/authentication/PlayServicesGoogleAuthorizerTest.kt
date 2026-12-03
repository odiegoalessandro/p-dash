package dev.personaldashboard.core.authentication

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Status
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlayServicesGoogleAuthorizerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val authorizer = PlayServicesGoogleAuthorizer(FakeGoogleIdentityClient())

    private fun pendingIntent(): PendingIntent =
        PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)

    @Test
    fun resolutionWithPendingIntentRequiresConsent() {
        val intent = pendingIntent()

        val outcome = authorizer.mapResponse(
            accessToken = null,
            grantedScopes = emptyList(),
            hasResolution = true,
            pendingIntent = intent,
        )

        assertTrue(outcome is AuthorizationOutcome.ResolutionRequired)
        assertSame(intent, (outcome as AuthorizationOutcome.ResolutionRequired).pendingIntent)
    }

    @Test
    fun resolutionWithoutPendingIntentFails() {
        val outcome = authorizer.mapResponse(
            accessToken = null,
            grantedScopes = emptyList(),
            hasResolution = true,
            pendingIntent = null,
        )

        assertEquals(AuthorizationOutcome.Failed, outcome)
    }

    @Test
    fun tokenWithScopesIsGranted() {
        val outcome = authorizer.mapResponse(
            accessToken = TEST_TOKEN,
            grantedScopes = listOf(TEST_FEATURE_SCOPE),
            hasResolution = false,
            pendingIntent = null,
        )

        assertEquals(AuthorizationOutcome.Granted(TEST_TOKEN, setOf(TEST_FEATURE_SCOPE)), outcome)
    }

    @Test
    fun blankTokenIsDenied() {
        val outcome = authorizer.mapResponse(
            accessToken = " ",
            grantedScopes = emptyList(),
            hasResolution = false,
            pendingIntent = null,
        )

        assertEquals(AuthorizationOutcome.Denied, outcome)
    }

    @Test
    fun nullTokenIsDenied() {
        val outcome = authorizer.mapResponse(
            accessToken = null,
            grantedScopes = emptyList(),
            hasResolution = false,
            pendingIntent = null,
        )

        assertEquals(AuthorizationOutcome.Denied, outcome)
    }

    @Test
    fun mapResultReadsEveryFieldFromTheNeutralSnapshot() {
        val intent = pendingIntent()

        val outcome = authorizer.mapResult(
            IdentityAuthorization(
                accessToken = null,
                grantedScopes = emptyList(),
                hasResolution = true,
                pendingIntent = intent,
            ),
        )

        assertSame(intent, (outcome as AuthorizationOutcome.ResolutionRequired).pendingIntent)
    }

    @Test
    fun unregisteredClientMarkerMapsToNotRegistered() {
        val exception = ApiException(
            Status(STATUS_INTERNAL_ERROR, "8: [8] Unknown error [status=UNREGISTERED_ON_API_CONSOLE]"),
        )

        assertEquals(AuthorizationOutcome.NotRegistered, authorizer.mapFailure(exception))
    }

    @Test
    fun unrelatedApiExceptionMapsToFailure() {
        val exception = ApiException(Status(STATUS_INTERNAL_ERROR, "8: [8] Unknown error"))

        assertEquals(AuthorizationOutcome.Failed, authorizer.mapFailure(exception))
    }

    @Test
    fun nullFailureMessageMapsToFailure() {
        assertEquals(AuthorizationOutcome.Failed, authorizer.failureOutcome(null))
    }

    private companion object {
        const val STATUS_INTERNAL_ERROR = 8
    }
}
