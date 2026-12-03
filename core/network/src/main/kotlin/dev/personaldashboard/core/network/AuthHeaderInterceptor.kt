package dev.personaldashboard.core.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Provider

/**
 * Adds the bearer token when one is available. The provider is resolved per
 * request so constructing the HTTP client never instantiates the authentication
 * session, which depends on this client for its user-info calls. The token is
 * never logged or included in failure messages; only the header is written.
 */
class AuthHeaderInterceptor(
    private val tokenProvider: Provider<AccessTokenProvider>?,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider?.get()?.accessToken()
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header(AUTHORIZATION_HEADER, "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }

    private companion object {
        const val AUTHORIZATION_HEADER = "Authorization"
    }
}
