package dev.personaldashboard.core.authentication

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GoogleAuthSessionTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val activity: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val authorizer = FakeGoogleAuthorizer()
    private val accountInfo = FakeAccountInfoSource()
    private val store = InMemoryActiveAccountStore()
    private val session = GoogleAuthSession(authorizer, accountInfo, store)

    private fun pendingIntent(): PendingIntent =
        PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)

    @Test
    fun startsSignedOutWithoutActiveAccount() {
        assertEquals(GoogleAuthState.SignedOut, session.state.value)
        assertNull(session.activeAccount.value)
        assertNull(session.accessToken())
    }

    @Test
    fun restoresPersistedAccountWithoutSigningIn() {
        val account = GoogleAccount(TEST_SUBJECT, TEST_EMAIL)
        store.save(account)

        val restored = GoogleAuthSession(authorizer, accountInfo, store)

        assertEquals(account, restored.activeAccount.value)
        assertEquals(GoogleAuthState.SignedOut, restored.state.value)
        assertNull(restored.accessToken())
    }

    @Test
    fun requestAccessSignsInWithMergedIdentityScopes() = runTest {
        authorizer.authorizeOutcome =
            AuthorizationOutcome.Granted(TEST_TOKEN, setOf(TEST_FEATURE_SCOPE))

        val state = session.requestAccess(activity, setOf(TEST_FEATURE_SCOPE))

        val expectedScopes = GoogleScopes.IDENTITY + TEST_FEATURE_SCOPE
        assertEquals(expectedScopes, authorizer.authorizedScopes.single())
        assertEquals(listOf(TEST_TOKEN), accountInfo.requestedTokens)
        assertEquals(TEST_TOKEN, session.accessToken())
        assertEquals(accountInfo.account, store.load())
        assertEquals(GoogleAuthState.SignedIn(accountInfo.account, setOf(TEST_FEATURE_SCOPE)), state)
        assertEquals(state, session.state.value)
    }

    @Test
    fun requestAccessPassesForcedAccountSelection() = runTest {
        authorizer.authorizeOutcome = AuthorizationOutcome.Denied

        session.requestAccess(activity, setOf(TEST_FEATURE_SCOPE), forceAccountSelection = true)

        assertEquals(listOf(true), authorizer.forceSelections)
    }

    @Test
    fun requestAccessSurfacesConsentRequiredWhenResolutionIsNeeded() = runTest {
        val intent = pendingIntent()
        authorizer.authorizeOutcome = AuthorizationOutcome.ResolutionRequired(intent)

        val state = session.requestAccess(activity, GoogleScopes.TASKS)

        assertTrue(state is GoogleAuthState.ConsentRequired)
        val consent = state as GoogleAuthState.ConsentRequired
        assertSame(intent, consent.pendingIntent)
        assertEquals(GoogleScopes.IDENTITY + GoogleScopes.TASKS, consent.requestedScopes)
        assertNull(session.accessToken())
    }

    @Test
    fun requestAccessMapsDeniedToDeniedFailure() = runTest {
        authorizer.authorizeOutcome = AuthorizationOutcome.Denied

        val state = session.requestAccess(activity, setOf(TEST_FEATURE_SCOPE))

        assertEquals(GoogleAuthState.Failed(GoogleAuthFailure.DENIED), state)
        assertEquals(state, session.state.value)
    }

    @Test
    fun requestAccessMapsAuthorizerFailureToAuthorizationError() = runTest {
        authorizer.authorizeOutcome = AuthorizationOutcome.Failed

        val state = session.requestAccess(activity, setOf(TEST_FEATURE_SCOPE))

        assertEquals(GoogleAuthState.Failed(GoogleAuthFailure.AUTHORIZATION_ERROR), state)
    }

    @Test
    fun requestAccessMapsUnregisteredClientToAppNotRegistered() = runTest {
        authorizer.authorizeOutcome = AuthorizationOutcome.NotRegistered

        val state = session.requestAccess(activity, setOf(TEST_FEATURE_SCOPE))

        assertEquals(GoogleAuthState.Failed(GoogleAuthFailure.APP_NOT_REGISTERED), state)
        assertNull(session.accessToken())
    }

    @Test
    fun requestAccessFailsWithMissingIdentityWhenSubjectIsAbsent() = runTest {
        authorizer.authorizeOutcome =
            AuthorizationOutcome.Granted(TEST_TOKEN, setOf(TEST_FEATURE_SCOPE))
        accountInfo.failure = AccountIdentityException(AccountIdentityFailure.MISSING_SUBJECT)

        val state = session.requestAccess(activity, setOf(TEST_FEATURE_SCOPE))

        assertEquals(GoogleAuthState.Failed(GoogleAuthFailure.MISSING_IDENTITY), state)
        assertNull(session.accessToken())
        assertNull(store.load())
    }

    @Test
    fun requestAccessMapsIdentityTransportFailureToAuthorizationError() = runTest {
        authorizer.authorizeOutcome =
            AuthorizationOutcome.Granted(TEST_TOKEN, setOf(TEST_FEATURE_SCOPE))
        accountInfo.failure = AccountIdentityException(AccountIdentityFailure.REQUEST_FAILED)

        val state = session.requestAccess(activity, setOf(TEST_FEATURE_SCOPE))

        assertEquals(GoogleAuthState.Failed(GoogleAuthFailure.AUTHORIZATION_ERROR), state)
        assertNull(session.accessToken())
        assertNull(store.load())
    }

    @Test
    fun requestAccessMapsMalformedIdentityToAuthorizationError() = runTest {
        authorizer.authorizeOutcome =
            AuthorizationOutcome.Granted(TEST_TOKEN, setOf(TEST_FEATURE_SCOPE))
        accountInfo.failure = AccountIdentityException(AccountIdentityFailure.MALFORMED_RESPONSE)

        val state = session.requestAccess(activity, setOf(TEST_FEATURE_SCOPE))

        assertEquals(GoogleAuthState.Failed(GoogleAuthFailure.AUTHORIZATION_ERROR), state)
    }
}
