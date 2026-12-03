package dev.personaldashboard.core.news.model

import java.time.Duration
import java.time.Instant

/** How old the cached headlines are, derived from the last successful fetch. */
enum class NewsFreshness {
    FRESH,
    STALE,
    EXPIRED,
}

/**
 * Freshness thresholds from the integration spec: fresh up to 60 minutes old,
 * stale between 60 and 180 minutes, expired after that. A category that has
 * never been fetched is reported as expired so the UI can show an empty state.
 */
object NewsFreshnessPolicy {
    private const val FRESH_MAX_MINUTES = 60L
    private const val STALE_MAX_MINUTES = 180L

    fun classify(fetchedAt: Instant?, now: Instant): NewsFreshness {
        if (fetchedAt == null) return NewsFreshness.EXPIRED
        val ageMinutes = Duration.between(fetchedAt, now).toMinutes()
        return when {
            ageMinutes <= FRESH_MAX_MINUTES -> NewsFreshness.FRESH
            ageMinutes <= STALE_MAX_MINUTES -> NewsFreshness.STALE
            else -> NewsFreshness.EXPIRED
        }
    }
}
