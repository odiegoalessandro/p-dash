package dev.personaldashboard.core.authentication

import android.app.Activity
import android.content.Intent
import com.google.android.gms.common.api.ApiException

internal class FakeGoogleIdentityClient : GoogleIdentityClient {
    var authorizeOutcome: IdentityAuthorization = defaultAuthorization()
    var consentOutcome: IdentityAuthorization = defaultAuthorization()
    var clearTokenResult: Boolean = true
    var revokeAccessResult: Boolean = true
    var authorizeFailure: ApiException? = null
    var consentFailure: ApiException? = null
    var clearTokenFailure: ApiException? = null
    var revokeAccessFailure: ApiException? = null

    val authorizedScopes = mutableListOf<Set<String>>()
    val forcedSelections = mutableListOf<Boolean>()
    val clearedTokens = mutableListOf<String>()
    val revokedAccounts = mutableListOf<String>()

    override suspend fun authorize(
        activity: Activity,
        scopes: Set<String>,
        forceAccountSelection: Boolean,
    ): IdentityAuthorization {
        authorizeFailure?.let { throw it }
        authorizedScopes += scopes
        forcedSelections += forceAccountSelection
        return authorizeOutcome
    }

    override suspend fun consentResult(activity: Activity, consentIntent: Intent): IdentityAuthorization {
        consentFailure?.let { throw it }
        return consentOutcome
    }

    override suspend fun clearToken(accessToken: String): Boolean {
        clearTokenFailure?.let { throw it }
        clearedTokens += accessToken
        return clearTokenResult
    }

    override suspend fun revokeAccess(accountName: String, scopes: Set<String>): Boolean {
        revokeAccessFailure?.let { throw it }
        revokedAccounts += accountName
        return revokeAccessResult
    }

    private fun defaultAuthorization(): IdentityAuthorization =
        IdentityAuthorization(
            accessToken = null,
            grantedScopes = emptyList(),
            hasResolution = false,
            pendingIntent = null,
        )
}
