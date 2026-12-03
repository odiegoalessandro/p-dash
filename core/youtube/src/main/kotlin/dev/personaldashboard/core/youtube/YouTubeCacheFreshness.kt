package dev.personaldashboard.core.youtube

import dev.personaldashboard.core.model.YouTubeVideo
import java.time.Duration
import java.time.Instant

/** How old the cached YouTube metadata is, used for the UI staleness indicator. */
enum class YouTubeFreshness {
    EMPTY,
    FRESH,
    STALE,
    EXPIRED,
}

private const val STALE_AFTER_HOURS = 6L

/** Cache-lifetime budgets shared by the repository, the DAO pruning and the UI. */
internal object YouTubeCachePolicy {
    val STALE_AFTER: Duration = Duration.ofHours(STALE_AFTER_HOURS)
    val RETENTION: Duration = Duration.ofDays(YouTubeEndpoints.VIDEO_RETENTION_DAYS)
}

/** True when this optional timestamp is young enough to reuse cached metadata. */
internal fun Instant?.isFreshCache(now: Instant): Boolean =
    this != null && Duration.between(this, now) < YouTubeCachePolicy.STALE_AFTER

/**
 * Classifies the cache by the newest `fetchedAt`. Rows older than
 * [YouTubeCachePolicy.RETENTION] are normally already pruned, so EXPIRED only
 * appears when a refresh has not run for longer than the retention window.
 */
fun List<YouTubeVideo>.freshness(now: Instant): YouTubeFreshness =
    maxOfOrNull { it.fetchedAt }?.let { newest ->
        val age = Duration.between(newest, now)
        when {
            age < YouTubeCachePolicy.STALE_AFTER -> YouTubeFreshness.FRESH
            age < YouTubeCachePolicy.RETENTION -> YouTubeFreshness.STALE
            else -> YouTubeFreshness.EXPIRED
        }
    } ?: YouTubeFreshness.EMPTY
