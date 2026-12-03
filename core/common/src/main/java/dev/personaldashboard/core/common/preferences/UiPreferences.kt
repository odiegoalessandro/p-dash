package dev.personaldashboard.core.common.preferences

import dev.personaldashboard.core.model.NewsCategory

/**
 * Persisted dashboard preferences (R3.03). The defaults apply on a first launch
 * and whenever a value is missing, so no DataStore migration is ever required:
 * dark theme, sections in declaration order, a curated set of sections expanded
 * so the first dashboard stays short, and the technology news category.
 * [selectedNewsCategory] lives here because the dashboard card only displays the
 * feed while Settings owns the choice.
 */
data class UiPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val sectionOrder: List<DashboardSection> = DashboardSection.entries.toList(),
    val expandedSections: Set<DashboardSection> = curatedExpandedSections(),
    val selectedNewsCategory: NewsCategory = NewsCategory.TECHNOLOGY,
)
