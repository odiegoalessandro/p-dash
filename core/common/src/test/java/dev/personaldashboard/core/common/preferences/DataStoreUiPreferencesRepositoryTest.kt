package dev.personaldashboard.core.common.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import dev.personaldashboard.core.model.NewsCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DataStoreUiPreferencesRepositoryTest {
    private lateinit var repository: DataStoreUiPreferencesRepository

    @Before
    fun setUp() {
        repository = DataStoreUiPreferencesRepository(InMemoryPreferencesDataStore())
    }

    @Test
    fun defaultsApplyBeforeAnythingIsWritten() = runTest {
        assertEquals(UiPreferences(), repository.uiPreferences.first())
    }

    @Test
    fun themeModeIsPersisted() = runTest {
        repository.setThemeMode(ThemeMode.LIGHT)

        assertEquals(ThemeMode.LIGHT, repository.uiPreferences.first().themeMode)
    }

    @Test
    fun selectedNewsCategoryIsPersisted() = runTest {
        repository.setSelectedNewsCategory(NewsCategory.BRAZIL)

        assertEquals(NewsCategory.BRAZIL, repository.uiPreferences.first().selectedNewsCategory)
    }

    @Test
    fun collapsingASectionRemovesOnlyThatSection() = runTest {
        repository.setSectionExpanded(DashboardSection.WEATHER, expanded = false)

        assertEquals(
            setOf(DashboardSection.CALENDAR),
            repository.uiPreferences.first().expandedSections,
        )
    }

    @Test
    fun expandingACollapsedSectionAddsItBack() = runTest {
        repository.setSectionExpanded(DashboardSection.WEATHER, expanded = false)
        repository.setSectionExpanded(DashboardSection.WEATHER, expanded = true)

        assertEquals(
            setOf(DashboardSection.WEATHER, DashboardSection.CALENDAR),
            repository.uiPreferences.first().expandedSections,
        )
    }

    @Test
    fun movingSectionUpReordersIt() = runTest {
        repository.moveSectionUp(DashboardSection.NEWS)

        assertEquals(
            listOf(
                DashboardSection.NEWS,
                DashboardSection.WEATHER,
                DashboardSection.YOUTUBE,
                DashboardSection.TASKS,
                DashboardSection.CALENDAR,
            ),
            repository.uiPreferences.first().sectionOrder,
        )
    }

    @Test
    fun movingSectionDownRestoresTheDefaultOrder() = runTest {
        repository.moveSectionUp(DashboardSection.NEWS)
        repository.moveSectionDown(DashboardSection.NEWS)

        assertEquals(DashboardSection.entries.toList(), repository.uiPreferences.first().sectionOrder)
    }

    @Test
    fun movingTheFirstSectionUpIsIgnored() = runTest {
        repository.moveSectionUp(DashboardSection.WEATHER)

        assertEquals(DashboardSection.entries.toList(), repository.uiPreferences.first().sectionOrder)
    }

    @Test
    fun movingTheLastSectionDownIsIgnored() = runTest {
        repository.moveSectionDown(DashboardSection.CALENDAR)

        assertEquals(DashboardSection.entries.toList(), repository.uiPreferences.first().sectionOrder)
    }
}

/** In-memory stand-in for DataStore so repository behaviour is tested without file IO. */
private class InMemoryPreferencesDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}
