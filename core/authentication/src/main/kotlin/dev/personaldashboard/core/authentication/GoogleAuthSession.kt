package dev.personaldashboard.core.authentication

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import dev.personaldashboard.core.network.AccessTokenProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single-account authorization state machine. Tokens are held in memory only;
 * Play Services owns their storage and renewal. The active [subject] is
 * persisted so outbox work stays isolated per account across restarts.
 */
@Singleton
class GoogleAuthSession @Inject constructor(
    private val authorizer: GoogleAuthorizer,
    private val accountInfoSource: AccountInfoSource,
    private val accountStore: ActiveAccountStore,
) : AccessTokenProvider {

    private val mutex = Mutex()
    private val _state = MutableStateFlow<GoogleAuthState>(GoogleAuthState.SignedOut)
    private val _activeAccount = MutableStateFlow(accountStore.load())

    val state: StateFlow<GoogleAuthState> = _state.asStateFlow()
    val activeAccount: StateFlow<GoogleAccount?> = _activeAccount.asStateFlow()

    @Volatile
    private var token: String? = null

    override fun accessToken(): String? = token

    fun activeAccountSubject(): String? = _activeAccount.value?.subject

    fun isActiveAccount(subject: String): Boolean = _activeAccount.value?.subject == subject

    /** Requests the minimum set for one feature; Play Services skips already-granted scopes. */
    suspend fun requestAccess(
        activity: Activity,
        featureScopes: Set<String>,
        forceAccountSelection: Boolean = false,
    ): GoogleAuthState = mutex.withLock {
        val requestedScopes = GoogleScopes.IDENTITY + featureScopes
        when (val outcome = authorizer.authorize(activity, requestedScopes, forceAccountSelection)) {
            is AuthorizationOutcome.Granted -> completeGrant(outcome)
            is AuthorizationOutcome.ResolutionRequired -> consentRequired(outcome.pendingIntent, requestedScopes)
            AuthorizationOutcome.Denied -> fail(GoogleAuthFailure.DENIED)
            AuthorizationOutcome.NotRegistered -> fail(GoogleAuthFailure.APP_NOT_REGISTERED)
            AuthorizationOutcome.Failed -> fail(GoogleAuthFailure.AUTHORIZATION_ERROR)
        }
    }

    /** Re-reads the outcome after the caller launches the consent [PendingIntent]. */
    suspend fun completeConsent(
        activity: Activity,
        consentIntent: Intent,
        requestedScopes: Set<String>,
    ): GoogleAuthState = mutex.withLock {
        when (val outcome = authorizer.consentResult(activity, consentIntent)) {
            is AuthorizationOutcome.Granted -> completeGrant(outcome)
            is AuthorizationOutcome.ResolutionRequired -> consentRequired(outcome.pendingIntent, requestedScopes)
            AuthorizationOutcome.Denied -> fail(GoogleAuthFailure.DENIED)
            AuthorizationOutcome.NotRegistered -> fail(GoogleAuthFailure.APP_NOT_REGISTERED)
            AuthorizationOutcome.Failed -> fail(GoogleAuthFailure.AUTHORIZATION_ERROR)
        }
    }

    /** Drops the cached token after a 401 so the next access renews silently. */
    suspend fun invalidateToken() {
        val current = token ?: return
        token = null
        authorizer.clearToken(current)
    }

    /** Revokes access and blocks the previous account's outstanding outbox work. */
    suspend fun signOut(): GoogleAuthState = mutex.withLock {
        val currentToken = token
        val account = _activeAccount.value
        token = null
        if (currentToken != null) authorizer.clearToken(currentToken)
        val email = account?.email
        if (email != null) authorizer.revokeAccess(email, ALL_SCOPES)
        accountStore.clear()
        _activeAccount.value = null
        GoogleAuthState.SignedOut.also { _state.value = it }
    }

    private suspend fun completeGrant(outcome: AuthorizationOutcome.Granted): GoogleAuthState {
        val account = try {
            accountInfoSource.fetchAccount(outcome.accessToken)
        } catch (exception: AccountIdentityException) {
            return fail(exception.toAuthFailure())
        }
        token = outcome.accessToken
        accountStore.save(account)
        _activeAccount.value = account
        return GoogleAuthState.SignedIn(account, outcome.grantedScopes).also { _state.value = it }
    }

    private fun consentRequired(pendingIntent: PendingIntent, scopes: Set<String>): GoogleAuthState =
        GoogleAuthState.ConsentRequired(pendingIntent, scopes).also { _state.value = it }

    private fun fail(reason: GoogleAuthFailure): GoogleAuthState =
        GoogleAuthState.Failed(reason).also { _state.value = it }

    private companion object {
        val ALL_SCOPES: Set<String> =
            GoogleScopes.IDENTITY + GoogleScopes.TASKS + GoogleScopes.CALENDAR + GoogleScopes.YOUTUBE
    }
}

internal fun AccountIdentityException.toAuthFailure(): GoogleAuthFailure =
    when (failure) {
        AccountIdentityFailure.MISSING_SUBJECT -> GoogleAuthFailure.MISSING_IDENTITY
        else -> GoogleAuthFailure.AUTHORIZATION_ERROR
    }
