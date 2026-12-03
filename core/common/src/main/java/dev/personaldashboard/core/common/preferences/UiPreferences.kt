package dev.personaldashboard.core.common.preferences

/**
 * Persisted dashboard preferences (R3.03). The defaults apply on a first launch
 * and whenever a value is missing, so no DataStore migration is ever required:
 * dark theme, sections in declaration order, and a curated set of sections
 * expanded so the first dashboard stays short.
 */
data class UiPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val sectionOrder: List<DashboardSection> = DashboardSection.entries.toList(),
    val expandedSections: Set<DashboardSection> = curatedExpandedSections(),
)
