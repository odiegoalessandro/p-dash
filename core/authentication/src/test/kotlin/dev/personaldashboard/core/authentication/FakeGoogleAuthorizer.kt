package dev.personaldashboard.core.authentication

import android.app.Activity
import android.content.Intent

internal const val TEST_SUBJECT = "subject-123"
internal const val TEST_EMAIL = "person@example.com"
internal const val TEST_TOKEN = "access-token"
internal const val TEST_FEATURE_SCOPE = "https://www.googleapis.com/auth/tasks"

internal class FakeGoogleAuthorizer : GoogleAuthorizer {

    var authorizeOutcome: AuthorizationOutcome = AuthorizationOutcome.Denied
    var consentOutcome: AuthorizationOutcome = AuthorizationOutcome.Denied
    var clearTokenResult: Boolean = true
    var revokeAccessResult: Boolean = true

    val authorizedScopes = mutableListOf<Set<String>>()
    val forceSelections = mutableListOf<Boolean>()
    val clearedTokens = mutableListOf<String>()
    val revokedAccounts = mutableListOf<Pair<String, Set<String>>>()

    override suspend fun authorize(
        activity: Activity,
        scopes: Set<String>,
        forceAccountSelection: Boolean,
    ): AuthorizationOutcome {
        authorizedScopes += scopes
        forceSelections += forceAccountSelection
        return authorizeOutcome
    }

    override suspend fun consentResult(activity: Activity, consentIntent: Intent): AuthorizationOutcome =
        consentOutcome

    override suspend fun clearToken(accessToken: String): Boolean {
        clearedTokens += accessToken
        return clearTokenResult
    }

    override suspend fun revokeAccess(accountName: String, scopes: Set<String>): Boolean {
        revokedAccounts += accountName to scopes
        return revokeAccessResult
    }
}
