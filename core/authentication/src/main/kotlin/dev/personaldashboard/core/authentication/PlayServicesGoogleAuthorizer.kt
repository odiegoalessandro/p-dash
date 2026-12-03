package dev.personaldashboard.core.authentication

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import com.google.android.gms.common.api.ApiException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class PlayServicesGoogleAuthorizer @Inject constructor(
    private val client: GoogleIdentityClient,
) : GoogleAuthorizer {

    override suspend fun authorize(
        activity: Activity,
        scopes: Set<String>,
        forceAccountSelection: Boolean,
    ): AuthorizationOutcome =
        try {
            mapResult(client.authorize(activity, scopes, forceAccountSelection))
        } catch (ignored: ApiException) {
            AuthorizationOutcome.Failed
        }

    override suspend fun consentResult(activity: Activity, consentIntent: Intent): AuthorizationOutcome =
        try {
            mapResult(client.consentResult(activity, consentIntent))
        } catch (ignored: ApiException) {
            AuthorizationOutcome.Failed
        }

    override suspend fun clearToken(accessToken: String): Boolean =
        try {
            client.clearToken(accessToken)
        } catch (ignored: ApiException) {
            false
        }

    override suspend fun revokeAccess(accountName: String, scopes: Set<String>): Boolean =
        try {
            client.revokeAccess(accountName, scopes)
        } catch (ignored: ApiException) {
            false
        }

    internal fun mapResult(result: IdentityAuthorization): AuthorizationOutcome =
        mapResponse(
            accessToken = result.accessToken,
            grantedScopes = result.grantedScopes,
            hasResolution = result.hasResolution,
            pendingIntent = result.pendingIntent,
        )

    /** Pure mapping so consent/resolution and token outcomes are testable without GmsCore. */
    internal fun mapResponse(
        accessToken: String?,
        grantedScopes: List<String>,
        hasResolution: Boolean,
        pendingIntent: PendingIntent?,
    ): AuthorizationOutcome = when {
        hasResolution && pendingIntent != null -> AuthorizationOutcome.ResolutionRequired(pendingIntent)
        hasResolution -> AuthorizationOutcome.Failed
        !accessToken.isNullOrBlank() -> AuthorizationOutcome.Granted(accessToken, grantedScopes.toSet())
        else -> AuthorizationOutcome.Denied
    }
}
