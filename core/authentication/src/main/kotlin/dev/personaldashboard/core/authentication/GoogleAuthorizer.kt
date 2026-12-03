package dev.personaldashboard.core.authentication

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent

/**
 * Seam over Play Services `AuthorizationClient`. Kept behind an interface so the
 * session logic is testable without Play Services or a real Google account.
 */
interface GoogleAuthorizer {
    suspend fun authorize(
        activity: Activity,
        scopes: Set<String>,
        forceAccountSelection: Boolean,
    ): AuthorizationOutcome

    /** Re-reads the result after the user resolves a consent [PendingIntent]. */
    suspend fun consentResult(activity: Activity, consentIntent: Intent): AuthorizationOutcome

    suspend fun clearToken(accessToken: String): Boolean

    suspend fun revokeAccess(accountName: String, scopes: Set<String>): Boolean
}

sealed interface AuthorizationOutcome {
    data class Granted(
        val accessToken: String,
        val grantedScopes: Set<String>,
    ) : AuthorizationOutcome

    data class ResolutionRequired(val pendingIntent: PendingIntent) : AuthorizationOutcome

    data object Denied : AuthorizationOutcome

    /**
     * Play Services rejected the request because this installation is not a
     * registered OAuth client (package + signing certificate SHA-1 missing from
     * the Google Cloud project). Distinct from [Failed] so the UI can explain a
     * configuration problem that retrying will never fix.
     */
    data object NotRegistered : AuthorizationOutcome

    data object Failed : AuthorizationOutcome
}
