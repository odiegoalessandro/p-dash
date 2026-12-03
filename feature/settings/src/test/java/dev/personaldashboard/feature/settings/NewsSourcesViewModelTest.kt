package dev.personaldashboard.feature.settings

import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.ThemeMode
import dev.personaldashboard.core.common.preferences.UiPreferences
import dev.personaldashboard.core.common.preferences.UiPreferencesRepository
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsSource
import dev.personaldashboard.core.news.model.NewsCategoryFeed
import dev.personaldashboard.core.news.model.NewsRefreshSummary
import dev.personaldashboard.core.news.model.NewsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewsSourcesViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun exposesThePersistedCategory() {
        val preferences = FakeUiPreferencesRepository(
            initial = UiPreferences(selectedNewsCategory = NewsCategory.BRAZIL),
        )
        val viewModel = NewsSourcesViewModel(repository = FakeNewsRepository(), preferences = preferences)

        withSubscription(viewModel) {
            assertEquals(NewsCategory.BRAZIL, viewModel.uiState.value.selectedCategory)
        }
    }

    @Test
    fun selectingCategoryPersistsItAndUpdatesTheState() {
        val preferences = FakeUiPreferencesRepository()
        val viewModel = NewsSourcesViewModel(repository = FakeNewsRepository(), preferences = preferences)

        withSubscription(viewModel) {
            viewModel.setCategory(category = NewsCategory.ECONOMY)

            assertEquals(NewsCategory.ECONOMY, preferences.state.value.selectedNewsCategory)
            assertEquals(NewsCategory.ECONOMY, viewModel.uiState.value.selectedCategory)
        }
    }

    @Test
    fun togglingASourceForwardsToTheRepository() {
        val repository = FakeNewsRepository()
        val viewModel = NewsSourcesViewModel(repository = repository, preferences = FakeUiPreferencesRepository())

        viewModel.setEnabled(sourceId = "source-1", enabled = false)

        assertEquals(listOf("source-1" to false), repository.enabledChanges)
    }

    private fun withSubscription(viewModel: NewsSourcesViewModel, block: () -> Unit) {
        val job: Job = CoroutineScope(Dispatchers.Main).launch { viewModel.uiState.collect {} }
        try {
            block()
        } finally {
            job.cancel()
        }
    }

    private class FakeNewsRepository : NewsRepository {
        private val sources = MutableStateFlow<List<NewsSource>>(emptyList())
        val enabledChanges = mutableListOf<Pair<String, Boolean>>()

        override fun observeSources(): Flow<List<NewsSource>> = sources
        override fun observeCategory(category: NewsCategory, limit: Int): Flow<NewsCategoryFeed> = emptyFlow()
        override suspend fun ensureSeeded() = Unit
        override suspend fun refresh(category: NewsCategory?): NewsRefreshSummary =
            NewsRefreshSummary(successCount = 0, failures = emptyList())

        override suspend fun setSourceEnabled(sourceId: String, enabled: Boolean) {
            enabledChanges += sourceId to enabled
        }
    }

    private class FakeUiPreferencesRepository(
        initial: UiPreferences = UiPreferences(),
    ) : UiPreferencesRepository {
        val state = MutableStateFlow(initial)
        override val uiPreferences: Flow<UiPreferences> = state

        override suspend fun setThemeMode(themeMode: ThemeMode) {
            state.value = state.value.copy(themeMode = themeMode)
        }

        override suspend fun setSelectedNewsCategory(category: NewsCategory) {
            state.value = state.value.copy(selectedNewsCategory = category)
        }

        override suspend fun setSectionExpanded(section: DashboardSection, expanded: Boolean) = Unit
        override suspend fun moveSectionUp(section: DashboardSection) = Unit
        override suspend fun moveSectionDown(section: DashboardSection) = Unit
    }
}
