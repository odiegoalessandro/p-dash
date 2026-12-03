package dev.personaldashboard.core.authentication

import android.app.Activity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Account keying is explicit: only the active `sub` may own local outbox work. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GoogleAuthSessionAccountSwitchTest {

    private val activity: Activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val authorizer = FakeGoogleAuthorizer()
    private val accountInfo = FakeAccountInfoSource()
    private val store = InMemoryActiveAccountStore()
    private val session = GoogleAuthSession(authorizer, accountInfo, store)

    @Test
    fun switchingAccountsDeactivatesThePreviousSubject() = runTest {
        authorizer.authorizeOutcome = AuthorizationOutcome.Granted(TEST_TOKEN, GoogleScopes.TASKS)
        session.requestAccess(activity, GoogleScopes.TASKS)

        val otherSubject = "subject-other"
        accountInfo.account = GoogleAccount(otherSubject, "other@example.com")
        authorizer.authorizeOutcome = AuthorizationOutcome.Granted("other-token", GoogleScopes.TASKS)
        session.requestAccess(activity, GoogleScopes.TASKS, forceAccountSelection = true)

        assertEquals(otherSubject, session.activeAccountSubject())
        assertFalse(session.isActiveAccount(TEST_SUBJECT))
        assertEquals("other-token", session.accessToken())
        assertEquals(otherSubject, store.load()?.subject)
        assertEquals(listOf(false, true), authorizer.forceSelections)
    }

    @Test
    fun logoutBlocksThePreviousSubject() = runTest {
        authorizer.authorizeOutcome = AuthorizationOutcome.Granted(TEST_TOKEN, GoogleScopes.TASKS)
        session.requestAccess(activity, GoogleScopes.TASKS)

        session.signOut()

        assertNull(session.activeAccountSubject())
        assertFalse(session.isActiveAccount(TEST_SUBJECT))
    }

    @Test
    fun isActiveAccountAcceptsTheSignedInSubject() = runTest {
        authorizer.authorizeOutcome = AuthorizationOutcome.Granted(TEST_TOKEN, GoogleScopes.TASKS)
        session.requestAccess(activity, GoogleScopes.TASKS)

        assertTrue(session.isActiveAccount(TEST_SUBJECT))
        assertFalse(session.isActiveAccount("unknown-subject"))
    }
}
