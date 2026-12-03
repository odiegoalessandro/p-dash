package dev.personaldashboard.feature.news

import dev.personaldashboard.core.model.NewsCategory

/** News interactions, grouped so the screen composable stays readable. */
class NewsActions(
    val onRefresh: () -> Unit,
    val onSelectCategory: (NewsCategory) -> Unit,
    val onToggleSource: (sourceId: String, enabled: Boolean) -> Unit,
)
