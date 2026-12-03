package dev.personaldashboard.core.authentication

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Play Services adapter. This is deliberately thin: all outcome mapping lives in
 * [PlayServicesGoogleAuthorizer], which is unit-tested with a fake. GMS IPC
 * cannot complete in JVM tests, so nothing here is exercised by them.
 */
@Singleton
internal class PlayServicesIdentityClient @Inject constructor(
    @ApplicationContext private val context: Context,
) : GoogleIdentityClient {

    override suspend fun authorize(
        activity: Activity,
        scopes: Set<String>,
        forceAccountSelection: Boolean,
    ): IdentityAuthorization =
        Identity.getAuthorizationClient(activity)
            .authorize(buildRequest(scopes, forceAccountSelection))
            .awaitResult()
            .toIdentityAuthorization()

    override suspend fun consentResult(
        activity: Activity,
        consentIntent: Intent,
    ): IdentityAuthorization =
        Identity.getAuthorizationClient(activity)
            .getAuthorizationResultFromIntent(consentIntent)
            .toIdentityAuthorization()

    override suspend fun clearToken(accessToken: String): Boolean {
        Identity.getAuthorizationClient(context)
            .clearToken(ClearTokenRequest.builder().setToken(accessToken).build())
            .awaitResult()
        return true
    }

    override suspend fun revokeAccess(accountName: String, scopes: Set<String>): Boolean {
        val request = RevokeAccessRequest.builder()
            .setAccount(Account(accountName, GOOGLE_ACCOUNT_TYPE))
            .setScopes(scopes.map(::Scope))
            .build()
        Identity.getAuthorizationClient(context).revokeAccess(request).awaitResult()
        return true
    }

    internal fun buildRequest(scopes: Set<String>, forceAccountSelection: Boolean): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(scopes.map(::Scope))
            .setPrompt(promptFor(forceAccountSelection))
            .build()

    private fun promptFor(forceAccountSelection: Boolean): Int =
        if (forceAccountSelection) {
            AuthorizationRequest.Prompt.SELECT_ACCOUNT
        } else {
            AuthorizationRequest.Prompt.NOT_SET
        }

    private companion object {
        const val GOOGLE_ACCOUNT_TYPE = "com.google"
    }
}

internal fun AuthorizationResult.toIdentityAuthorization(): IdentityAuthorization =
    IdentityAuthorization(
        accessToken = accessToken,
        grantedScopes = grantedScopes,
        hasResolution = hasResolution(),
        pendingIntent = pendingIntent,
    )

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            continuation.resume(task.result)
        } else {
            continuation.resumeWithException(
                task.exception ?: IllegalStateException("Google Play task failed without an exception"),
            )
        }
    }
}
