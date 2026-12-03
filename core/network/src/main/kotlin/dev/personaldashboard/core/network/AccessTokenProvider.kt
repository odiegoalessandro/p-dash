package dev.personaldashboard.core.network

/**
 * Supplies the current bearer token to the shared HTTP client. Implemented by the
 * authentication module; returning null sends the request unauthenticated.
 */
fun interface AccessTokenProvider {
    fun accessToken(): String?
}
