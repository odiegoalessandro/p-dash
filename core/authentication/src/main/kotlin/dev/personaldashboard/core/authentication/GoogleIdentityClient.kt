package dev.personaldashboard.core.authentication

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent

/**
 * A resolution-free view of an authorization response, mirroring the fields the
 * session needs from Play Services. Keeping this neutral lets the session and
 * its adapter be unit-tested without GmsCore.
 */
internal data class IdentityAuthorization(
    val accessToken: String?,
    val grantedScopes: List<String>,
    val hasResolution: Boolean,
    val pendingIntent: PendingIntent?,
)

/**
 * Seam over `AuthorizationClient`. The Play Services implementation is a thin,
 * untestable boundary; every decision lives in the caller.
 */
internal interface GoogleIdentityClient {
    suspend fun authorize(
        activity: Activity,
        scopes: Set<String>,
        forceAccountSelection: Boolean,
    ): IdentityAuthorization

    suspend fun consentResult(activity: Activity, consentIntent: Intent): IdentityAuthorization

    suspend fun clearToken(accessToken: String): Boolean

    suspend fun revokeAccess(accountName: String, scopes: Set<String>): Boolean
}
