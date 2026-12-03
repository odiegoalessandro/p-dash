package dev.personaldashboard.core.authentication

/** Minimal OAuth scopes, requested incrementally as features are enabled. */
object GoogleScopes {
    const val OPEN_ID = "openid"
    const val EMAIL = "email"

    val IDENTITY: Set<String> = setOf(OPEN_ID, EMAIL)
    val TASKS: Set<String> = setOf("https://www.googleapis.com/auth/tasks")
    val CALENDAR: Set<String> = setOf(
        "https://www.googleapis.com/auth/calendar.calendarlist.readonly",
        "https://www.googleapis.com/auth/calendar.events",
    )
    val YOUTUBE: Set<String> = setOf("https://www.googleapis.com/auth/youtube.readonly")
}
