package dev.personaldashboard.core.common.preferences

import dev.personaldashboard.core.model.NewsCategory

private const val SECTION_SEPARATOR = ","

/**
 * Parses the persisted section order, dropping unknown or duplicated entries and
 * appending any section the stored value does not mention. Appending keeps a
 * future section visible without a migration: stored data stays valid.
 */
internal fun sectionOrderFromStorage(raw: String?): List<DashboardSection> {
    val stored = raw
        ?.split(SECTION_SEPARATOR)
        ?.mapNotNull { name -> DashboardSection.entries.firstOrNull { it.name == name } }
        ?.distinct()
        .orEmpty()
    val missing = DashboardSection.entries.filterNot { it in stored }
    return stored + missing
}

internal fun List<DashboardSection>.toSectionOrderStorage(): String =
    joinToString(separator = SECTION_SEPARATOR) { it.name }

/**
 * The sections that start expanded on a first launch. Keeping the set small
 * makes the dashboard scan quickly; the user can expand the rest from Settings
 * or directly on the dashboard.
 */
internal fun curatedExpandedSections(): Set<DashboardSection> =
    setOf(DashboardSection.WEATHER, DashboardSection.CALENDAR)

/**
 * A missing value means the first launch: only the curated sections start
 * expanded. A stored value is filtered so unknown names are ignored, which
 * preserves whatever an existing user has already chosen.
 */
internal fun expandedSectionsFromStorage(raw: Set<String>?): Set<DashboardSection> {
    if (raw == null) {
        return curatedExpandedSections()
    }
    return DashboardSection.entries.filter { it.name in raw }.toSet()
}

internal fun Set<DashboardSection>.toExpandedSectionsStorage(): Set<String> =
    map { it.name }.toSet()

/**
 * A missing or unknown value falls back to technology, so a removed category
 * never breaks the stored preferences.
 */
internal fun newsCategoryFromStorage(raw: String?): NewsCategory =
    NewsCategory.entries.firstOrNull { it.name == raw } ?: NewsCategory.TECHNOLOGY

internal fun NewsCategory.toNewsCategoryStorage(): String = name
