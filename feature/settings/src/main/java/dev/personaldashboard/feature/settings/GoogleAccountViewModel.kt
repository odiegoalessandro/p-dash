package dev.personaldashboard.feature.settings

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.personaldashboard.core.authentication.GoogleAuthFailure
import dev.personaldashboard.core.authentication.GoogleAuthSession
import dev.personaldashboard.core.authentication.GoogleAuthState
import dev.personaldashboard.core.authentication.GoogleScopes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** What the account panel renders; the raw auth state is never exposed. */
data class GoogleAccountUiState(
    val accountLabel: String? = null,
    val signedIn: Boolean = false,
    val consentPending: Boolean = false,
    val failure: GoogleAuthFailure? = null,
)

/**
 * Owns the incremental Google authorization flow. Consent intents surface as a
 * one-shot [consents] stream because launching them needs the host Activity,
 * which the view model must not hold.
 */
@HiltViewModel
class GoogleAccountViewModel @Inject constructor(
    private val authSession: GoogleAuthSession,
) : ViewModel() {

    private val consentRequests = Channel<PendingIntent>(Channel.BUFFERED)
    private val consentPending = MutableStateFlow(false)
    private var pendingScopes: Set<String> = emptySet()

    /** Pending consents the screen must launch, then hand back to [completeConsent]. */
    val consents: Flow<PendingIntent> = consentRequests.receiveAsFlow()

    val uiState: StateFlow<GoogleAccountUiState> = combine(
        authSession.activeAccount,
        authSession.state,
        consentPending,
    ) { account, authState, pendingConsent ->
        GoogleAccountUiState(
            accountLabel = account?.email ?: account?.displayName,
            signedIn = account != null,
            consentPending = pendingConsent,
            failure = (authState as? GoogleAuthState.Failed)?.reason,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = initialUiState(),
    )

    fun signIn(activity: Activity) = request(activity = activity, featureScopes = emptySet())

    fun authorizeTasks(activity: Activity) = request(activity = activity, featureScopes = GoogleScopes.TASKS)

    fun authorizeCalendar(activity: Activity) =
        request(activity = activity, featureScopes = GoogleScopes.CALENDAR)

    fun authorizeYouTube(activity: Activity) =
        request(activity = activity, featureScopes = GoogleScopes.YOUTUBE)

    fun completeConsent(activity: Activity, consentIntent: Intent) {
        val scopes = pendingScopes
        viewModelScope.launch {
            handle(authSession.completeConsent(activity, consentIntent, scopes))
        }
    }

    fun signOut() {
        viewModelScope.launch { authSession.signOut() }
    }

    private fun request(activity: Activity, featureScopes: Set<String>) {
        viewModelScope.launch { handle(authSession.requestAccess(activity, featureScopes)) }
    }

    private suspend fun handle(state: GoogleAuthState) {
        val consent = state as? GoogleAuthState.ConsentRequired
        if (consent == null) {
            consentPending.value = false
            return
        }
        pendingScopes = consent.requestedScopes
        consentPending.value = true
        consentRequests.send(consent.pendingIntent)
    }

    private fun initialUiState(): GoogleAccountUiState {
        val account = authSession.activeAccount.value ?: return GoogleAccountUiState()
        return GoogleAccountUiState(
            accountLabel = account.email ?: account.displayName,
            signedIn = true,
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
