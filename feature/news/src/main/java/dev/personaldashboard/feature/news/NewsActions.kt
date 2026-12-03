package dev.personaldashboard.feature.news

/**
 * News interactions, grouped so the screen composable stays readable. Category
 * and source choices moved to Settings, so the card only refreshes and links.
 */
class NewsActions(
    val onRefresh: () -> Unit,
    val onOpenSettings: () -> Unit,
)
