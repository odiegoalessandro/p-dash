package dev.personaldashboard.core.youtube.work

import dev.personaldashboard.core.youtube.YouTubeFailure
import dev.personaldashboard.core.youtube.isTransient

/** What the worker should do with a classified refresh failure. */
internal enum class YouTubeWorkDecision {
    /** Refresh succeeded; cached metadata is up to date. */
    SUCCESS,

    /** Transient failure: ask WorkManager for another run with backoff. */
    RETRY,

    /** Permanent failure: leave cached data alone and wait for the user. */
    STOP,

    /** Daily quota exhausted: stop retrying and pause until the quota resets. */
    QUOTA_PAUSE,
}

/**
 * Maps a failure to a worker decision. Quota exhaustion outranks the transient
 * classification because retrying within the same day cannot succeed; 401 and
 * 403 need the user, so neither retries.
 */
internal fun YouTubeFailure.workDecision(): YouTubeWorkDecision = when {
    this == YouTubeFailure.QuotaExceeded -> YouTubeWorkDecision.QUOTA_PAUSE
    isTransient() -> YouTubeWorkDecision.RETRY
    else -> YouTubeWorkDecision.STOP
}
