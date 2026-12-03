package dev.personaldashboard.core.common.preferences

import dev.personaldashboard.core.model.NewsCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class UiPreferencesMappersTest {
    @Test
    fun defaultsUseDeclarationOrderAndTheCuratedExpansion() {
        val defaults = UiPreferences()

        assertEquals(ThemeMode.DARK, defaults.themeMode)
        assertEquals(DashboardSection.entries.toList(), defaults.sectionOrder)
        assertEquals(curatedExpandedSections(), defaults.expandedSections)
        assertEquals(
            setOf(DashboardSection.WEATHER, DashboardSection.CALENDAR),
            defaults.expandedSections,
        )
        assertEquals(NewsCategory.TECHNOLOGY, defaults.selectedNewsCategory)
    }

    @Test
    fun storedOrderIsPreserved() {
        val stored = "CALENDAR,WEATHER,TASKS,NEWS,YOUTUBE"

        assertEquals(
            listOf(
                DashboardSection.CALENDAR,
                DashboardSection.WEATHER,
                DashboardSection.TASKS,
                DashboardSection.NEWS,
                DashboardSection.YOUTUBE,
            ),
            sectionOrderFromStorage(raw = stored),
        )
    }

    @Test
    fun unknownAndDuplicateEntriesAreDropped() {
        val stored = "NEWS,SPORT,NEWS,WEATHER"

        assertEquals(
            listOf(
                DashboardSection.NEWS,
                DashboardSection.WEATHER,
                DashboardSection.YOUTUBE,
                DashboardSection.TASKS,
                DashboardSection.CALENDAR,
            ),
            sectionOrderFromStorage(raw = stored),
        )
    }

    @Test
    fun sectionsMissingFromStorageAreAppendedInDeclarationOrder() {
        val stored = "TASKS"

        assertEquals(
            listOf(
                DashboardSection.TASKS,
                DashboardSection.WEATHER,
                DashboardSection.NEWS,
                DashboardSection.YOUTUBE,
                DashboardSection.CALENDAR,
            ),
            sectionOrderFromStorage(raw = stored),
        )
    }

    @Test
    fun emptyOrAbsentOrderFallsBackToDeclarationOrder() {
        assertEquals(DashboardSection.entries.toList(), sectionOrderFromStorage(raw = null))
        assertEquals(DashboardSection.entries.toList(), sectionOrderFromStorage(raw = ""))
    }

    @Test
    fun orderRoundTripsThroughStorage() {
        val order = listOf(
            DashboardSection.YOUTUBE,
            DashboardSection.WEATHER,
            DashboardSection.CALENDAR,
            DashboardSection.NEWS,
            DashboardSection.TASKS,
        )

        assertEquals(order, sectionOrderFromStorage(order.toSectionOrderStorage()))
    }

    @Test
    fun absentExpansionUsesTheCuratedFirstLaunchSet() {
        assertEquals(
            setOf(DashboardSection.WEATHER, DashboardSection.CALENDAR),
            expandedSectionsFromStorage(raw = null),
        )
    }

    @Test
    fun storedExpansionKeepsOnlyKnownSections() {
        val stored = setOf("NEWS", "SPORT")

        assertEquals(setOf(DashboardSection.NEWS), expandedSectionsFromStorage(raw = stored))
    }

    @Test
    fun expansionRoundTripsThroughStorage() {
        val expanded = setOf(DashboardSection.WEATHER, DashboardSection.CALENDAR)

        assertEquals(expanded, expandedSectionsFromStorage(expanded.toExpandedSectionsStorage()))
    }

    @Test
    fun missingOrUnknownNewsCategoryFallsBackToTechnology() {
        assertEquals(NewsCategory.TECHNOLOGY, newsCategoryFromStorage(raw = null))
        assertEquals(NewsCategory.TECHNOLOGY, newsCategoryFromStorage(raw = "SPORTS"))
    }

    @Test
    fun newsCategoryRoundTripsThroughStorage() {
        assertEquals(
            NewsCategory.ECONOMY,
            newsCategoryFromStorage(NewsCategory.ECONOMY.toNewsCategoryStorage()),
        )
    }
}
