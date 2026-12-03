package dev.personaldashboard.core.model

import java.time.Instant

/**
 * A signed-in Google account. Every persisted domain entity is scoped to an
 * account so data from one account can never leak into another.
 */
data class Account(
    val id: String,
    val email: String,
    val displayName: String?,
    val updatedAt: Instant,
)
