package dev.personaldashboard.core.youtube

/**
 * Least-privilege OAuth scopes for the YouTube integration. The read-only scope is
 * declared locally so this module never depends on the authentication module; the
 * app adds it incrementally when the user enables the YouTube section.
 */
object YouTubeScopes {
    const val READ_ONLY = "https://www.googleapis.com/auth/youtube.readonly"
}
