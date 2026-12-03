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
class GoogleAuthSessionLifecycleTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val activity: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val authorizer = FakeGoogleAuthorizer()
    private val accountInfo = FakeAccountInfoSource()
    private val store = InMemoryActiveAccountStore()
    private val session = GoogleAuthSession(authorizer, accountInfo, store)
    private val allScopes: Set<String> =
        GoogleScopes.IDENTITY + GoogleScopes.TASKS + GoogleScopes.CALENDAR + GoogleScopes.YOUTUBE

    private fun pendingIntent(): PendingIntent =
        PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)

    private suspend fun signIn() {
        authorizer.authorizeOutcome =
            AuthorizationOutcome.Granted(TEST_TOKEN, setOf(TEST_FEATURE_SCOPE))
        session.requestAccess(activity, setOf(TEST_FEATURE_SCOPE))
    }

    @Test
    fun completeConsentSignsInAfterResolution() = runTest {
        authorizer.consentOutcome =
            AuthorizationOutcome.Granted(TEST_TOKEN, GoogleScopes.TASKS)

        val state = session.completeConsent(activity, Intent(), GoogleScopes.IDENTITY + GoogleScopes.TASKS)

        assertEquals(GoogleAuthState.SignedIn(accountInfo.account, GoogleScopes.TASKS), state)
        assertEquals(TEST_SUBJECT, session.activeAccountSubject())
        assertTrue(session.isActiveAccount(TEST_SUBJECT))
        assertEquals(TEST_TOKEN, session.accessToken())
    }

    @Test
    fun completeConsentRequestsConsentAgainWhenResolutionRepeats() = runTest {
        val intent = pendingIntent()
        authorizer.consentOutcome = AuthorizationOutcome.ResolutionRequired(intent)

        val state = session.completeConsent(activity, Intent(), GoogleScopes.IDENTITY + GoogleScopes.TASKS)

        assertTrue(state is GoogleAuthState.ConsentRequired)
        val consent = state as GoogleAuthState.ConsentRequired
        assertSame(intent, consent.pendingIntent)
        assertEquals(GoogleScopes.IDENTITY + GoogleScopes.TASKS, consent.requestedScopes)
    }

    @Test
    fun completeConsentMapsDenied() = runTest {
        authorizer.consentOutcome = AuthorizationOutcome.Denied

        val state = session.completeConsent(activity, Intent(), GoogleScopes.IDENTITY)

        assertEquals(GoogleAuthState.Failed(GoogleAuthFailure.DENIED), state)
    }

    @Test
    fun completeConsentMapsFailure() = runTest {
        authorizer.consentOutcome = AuthorizationOutcome.Failed

        val state = session.completeConsent(activity, Intent(), GoogleScopes.IDENTITY)

        assertEquals(GoogleAuthState.Failed(GoogleAuthFailure.AUTHORIZATION_ERROR), state)
    }

    @Test
    fun completeConsentMapsUnregisteredClientToAppNotRegistered() = runTest {
        authorizer.consentOutcome = AuthorizationOutcome.NotRegistered

        val state = session.completeConsent(activity, Intent(), GoogleScopes.IDENTITY)

        assertEquals(GoogleAuthState.Failed(GoogleAuthFailure.APP_NOT_REGISTERED), state)
        assertNull(session.accessToken())
    }

    @Test
    fun invalidateTokenClearsCachedTokenAndNotifiesAuthorizer() = runTest {
        signIn()

        session.invalidateToken()

        assertNull(session.accessToken())
        assertEquals(listOf(TEST_TOKEN), authorizer.clearedTokens)
    }

    @Test
    fun invalidateTokenIsIgnoredWithoutCachedToken() = runTest {
        session.invalidateToken()

        assertTrue(authorizer.clearedTokens.isEmpty())
    }

    @Test
    fun signOutClearsTokenAccountAndRevokesAllScopes() = runTest {
        signIn()

        val state = session.signOut()

        assertEquals(GoogleAuthState.SignedOut, state)
        assertNull(session.accessToken())
        assertNull(session.activeAccount.value)
        assertNull(store.load())
        assertEquals(listOf(TEST_TOKEN), authorizer.clearedTokens)
        assertEquals(listOf(TEST_EMAIL to allScopes), authorizer.revokedAccounts)
    }

    @Test
    fun signOutWithoutEmailSkipsRevocation() = runTest {
        accountInfo.account = GoogleAccount(subject = TEST_SUBJECT)
        signIn()

        session.signOut()

        assertTrue(authorizer.revokedAccounts.isEmpty())
        assertNull(store.load())
    }

    @Test
    fun signOutWithoutCachedTokenStillClearsPersistedAccount() = runTest {
        store.save(GoogleAccount(TEST_SUBJECT, TEST_EMAIL))
        val restored = GoogleAuthSession(authorizer, accountInfo, store)

        val state = restored.signOut()

        assertEquals(GoogleAuthState.SignedOut, state)
        assertNull(restored.activeAccount.value)
        assertNull(store.load())
        assertTrue(authorizer.clearedTokens.isEmpty())
        assertEquals(listOf(TEST_EMAIL to allScopes), authorizer.revokedAccounts)
    }
}
