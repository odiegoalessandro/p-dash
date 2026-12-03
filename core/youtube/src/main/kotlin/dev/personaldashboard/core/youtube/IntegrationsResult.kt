package dev.personaldashboard.core.youtube

/** Result of a remote refresh: either a value or a typed, log-safe failure. */
sealed interface IntegrationsResult<out T> {
    data class Success<T>(val value: T) : IntegrationsResult<T>

    data class Failure(val failure: YouTubeFailure) : IntegrationsResult<Nothing>
}
