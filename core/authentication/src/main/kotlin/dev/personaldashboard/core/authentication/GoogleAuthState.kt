package dev.personaldashboard.core.authentication

import android.app.PendingIntent

/** Observable authorization state for the single configured Google account. */
sealed interface GoogleAuthState {
    data object SignedOut : GoogleAuthState

    data class SignedIn(
        val account: GoogleAccount,
        val grantedScopes: Set<String>,
    ) : GoogleAuthState

    /**
     * The user must complete consent through [pendingIntent]. Nothing is
     * authorized until [GoogleAuthSession.completeConsent] returns [SignedIn].
     */
    data class ConsentRequired(
        val pendingIntent: PendingIntent,
        val requestedScopes: Set<String>,
    ) : GoogleAuthState

    data class Failed(val reason: GoogleAuthFailure) : GoogleAuthState
}

enum class GoogleAuthFailure {
    DENIED,
    AUTHORIZATION_ERROR,
    MISSING_IDENTITY,
    APP_NOT_REGISTERED,
}
