package dev.personaldashboard.feature.dashboard

import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.ThemeMode
import dev.personaldashboard.core.common.preferences.UiPreferences
import dev.personaldashboard.core.common.preferences.UiPreferencesRepository
import dev.personaldashboard.core.model.NewsCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun exposesPreferencesAndSyncStatusTogether() {
        val preferences = MutableStateFlow(
            UiPreferences(expandedSections = setOf(DashboardSection.WEATHER)),
        )
        val status = MutableStateFlow(SyncStatus(pendingCount = 3, isOnline = false))
        val viewModel = DashboardViewModel(
            preferencesRepository = FakePreferencesRepository(preferences),
            syncStatusProvider = FakeSyncStatusProvider(status),
        )

        assertEquals(preferences.value, viewModel.uiState.value.preferences)
        assertEquals(status.value, viewModel.uiState.value.syncStatus)
    }

    @Test
    fun reflectsSyncStatusChanges() {
        val status = MutableStateFlow(SyncStatus())
        val viewModel = DashboardViewModel(
            preferencesRepository = FakePreferencesRepository(MutableStateFlow(UiPreferences())),
            syncStatusProvider = FakeSyncStatusProvider(status),
        )

        status.value = SyncStatus(pendingCount = 2, isOnline = true)

        assertEquals(SyncStatus(pendingCount = 2, isOnline = true), viewModel.uiState.value.syncStatus)
    }

    @Test
    fun expandsACollapsedSection() {
        val repository = FakePreferencesRepository(
            MutableStateFlow(UiPreferences(expandedSections = emptySet())),
        )
        val viewModel = DashboardViewModel(repository, FakeSyncStatusProvider(MutableStateFlow(SyncStatus())))

        viewModel.toggleSection(DashboardSection.NEWS)

        assertEquals(listOf(DashboardSection.NEWS to true), repository.sectionChanges)
    }

    @Test
    fun collapsesAnExpandedSection() {
        val repository = FakePreferencesRepository(
            MutableStateFlow(UiPreferences(expandedSections = setOf(DashboardSection.NEWS))),
        )
        val viewModel = DashboardViewModel(repository, FakeSyncStatusProvider(MutableStateFlow(SyncStatus())))

        viewModel.toggleSection(DashboardSection.NEWS)

        assertEquals(listOf(DashboardSection.NEWS to false), repository.sectionChanges)
    }

    private class FakePreferencesRepository(
        private val preferences: MutableStateFlow<UiPreferences>,
    ) : UiPreferencesRepository {
        val sectionChanges = mutableListOf<Pair<DashboardSection, Boolean>>()

        override val uiPreferences: Flow<UiPreferences> = preferences

        override suspend fun setThemeMode(themeMode: ThemeMode) = Unit

        override suspend fun setSelectedNewsCategory(category: NewsCategory) = Unit

        override suspend fun setSectionExpanded(section: DashboardSection, expanded: Boolean) {
            sectionChanges += section to expanded
        }

        override suspend fun moveSectionUp(section: DashboardSection) = Unit

        override suspend fun moveSectionDown(section: DashboardSection) = Unit
    }

    private class FakeSyncStatusProvider(
        private val statuses: MutableStateFlow<SyncStatus>,
    ) : SyncStatusProvider {
        override val status: Flow<SyncStatus> = statuses
    }
}
