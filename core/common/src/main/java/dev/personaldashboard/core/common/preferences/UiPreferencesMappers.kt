package dev.personaldashboard.core.common.preferences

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
 * A missing value means the first launch: every section starts expanded.
 * A stored value is filtered so unknown names are ignored.
 */
internal fun expandedSectionsFromStorage(raw: Set<String>?): Set<DashboardSection> {
    if (raw == null) {
        return DashboardSection.entries.toSet()
    }
    return DashboardSection.entries.filter { it.name in raw }.toSet()
}

internal fun Set<DashboardSection>.toExpandedSectionsStorage(): Set<String> =
    map { it.name }.toSet()
