package dev.personaldashboard.feature.youtube

/** YouTube interactions, grouped so the screen composable stays readable. */
class YouTubeActions(
    val onRefresh: () -> Unit,
    val onSelectChannel: (String?) -> Unit,
)
