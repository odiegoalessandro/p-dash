package dev.personaldashboard.core.authentication

/**
 * Stable identity of the authorized Google account. [subject] is the OpenID
 * Connect `sub` claim, which never changes for a given Google account; local
 * rows and outbox operations are keyed by it to keep accounts isolated.
 */
data class GoogleAccount(
    val subject: String,
    val email: String? = null,
    val displayName: String? = null,
)
