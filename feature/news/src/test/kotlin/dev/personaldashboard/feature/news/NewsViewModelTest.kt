package dev.personaldashboard.feature.news

import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.ThemeMode
import dev.personaldashboard.core.common.preferences.UiPreferences
import dev.personaldashboard.core.common.preferences.UiPreferencesRepository
import dev.personaldashboard.core.model.NewsArticle
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsFeedFormat
import dev.personaldashboard.core.model.NewsSource
import dev.personaldashboard.core.news.model.NewsCategoryFeed
import dev.personaldashboard.core.news.model.NewsFailureKind
import dev.personaldashboard.core.news.model.NewsFreshness
import dev.personaldashboard.core.news.model.NewsRefreshFailure
import dev.personaldashboard.core.news.model.NewsRefreshSummary
import dev.personaldashboard.core.news.model.NewsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
internal class NewsViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun seedsAndRefreshesTheSelectedCategoryOnInit() {
        val repository = FakeNewsRepository()

        NewsViewModel(repository, FakeUiPreferencesRepository(), fixedClock())

        assertEquals(1, repository.ensureSeededCount)
        assertEquals(listOf<NewsCategory?>(NewsCategory.TECHNOLOGY), repository.refreshCategories)
    }

    @Test
    fun rendersCachedArticlesWithSourceNameAndTimestamp() {
        val repository = FakeNewsRepository(
            feeds = mapOf(NewsCategory.TECHNOLOGY to feed(NewsCategory.TECHNOLOGY, listOf(article()))),
        )

        val state = NewsViewModel(repository, FakeUiPreferencesRepository(), fixedClock()).uiState.value

        assertFalse(state.loading)
        val ui = state.articles.single()
        assertEquals("Manchete", ui.title)
        assertEquals("Resumo", ui.summary)
        assertEquals("G1 Tecnologia", ui.sourceName)
        assertEquals("01/03 14:30", ui.publishedAtLabel)
        assertEquals(NewsFreshness.FRESH, state.freshness)
        assertEquals("01/03 14:30", state.updatedAtLabel)
    }

    @Test
    fun switchingCategoryInSettingsResubscribesTheFeed() {
        val repository = FakeNewsRepository(
            feeds = mapOf(
                NewsCategory.TECHNOLOGY to feed(NewsCategory.TECHNOLOGY, listOf(article(id = "t1"))),
                NewsCategory.ECONOMY to feed(
                    NewsCategory.ECONOMY,
                    listOf(article(id = "e1"), article(id = "e2")),
                ),
            ),
        )
        val preferences = FakeUiPreferencesRepository()
        val viewModel = NewsViewModel(repository, preferences, fixedClock())

        runBlocking { preferences.setSelectedNewsCategory(NewsCategory.ECONOMY) }

        assertEquals(NewsCategory.ECONOMY, viewModel.uiState.value.selectedCategory)
        assertEquals(2, viewModel.uiState.value.articles.size)
    }

    @Test
    fun thePersistedCategoryDrivesTheFeedAndTheInitialRefresh() {
        val repository = FakeNewsRepository(
            feeds = mapOf(NewsCategory.BRAZIL to feed(NewsCategory.BRAZIL, listOf(article()))),
        )
        val preferences = FakeUiPreferencesRepository(
            initial = UiPreferences(selectedNewsCategory = NewsCategory.BRAZIL),
        )

        val state = NewsViewModel(repository, preferences, fixedClock()).uiState.value

        assertEquals(NewsCategory.BRAZIL, state.selectedCategory)
        assertEquals(listOf<NewsCategory?>(NewsCategory.BRAZIL), repository.refreshCategories)
    }

    @Test
    fun aFailedRefreshKeepsTheCachedArticles() {
        val repository = FakeNewsRepository(
            feeds = mapOf(NewsCategory.TECHNOLOGY to feed(NewsCategory.TECHNOLOGY, listOf(article()))),
            summary = NewsRefreshSummary(
                successCount = 0,
                failures = listOf(NewsRefreshFailure("g1_tecnologia", NewsFailureKind.NOT_FOUND)),
            ),
        )

        val state = NewsViewModel(repository, FakeUiPreferencesRepository(), fixedClock()).uiState.value

        assertEquals(NewsUiFailure.REFRESH_FAILED, state.failure)
        assertFalse(state.refreshing)
        assertEquals(1, state.articles.size)
    }

    @Test
    fun aConnectivityFailureMapsToOffline() {
        val state = viewModelWithFailure(NewsFailureKind.CONNECTIVITY).uiState.value

        assertEquals(NewsUiFailure.OFFLINE, state.failure)
    }

    @Test
    fun aRateLimitedFailureMapsToRateLimited() {
        val state = viewModelWithFailure(NewsFailureKind.RATE_LIMITED).uiState.value

        assertEquals(NewsUiFailure.RATE_LIMITED, state.failure)
    }

    @Test
    fun anUnexpectedRefreshExceptionBecomesRefreshFailed() {
        val repository = FakeNewsRepository(throwOnRefresh = true)

        val state = NewsViewModel(repository, FakeUiPreferencesRepository(), fixedClock()).uiState.value

        assertEquals(NewsUiFailure.REFRESH_FAILED, state.failure)
    }

    @Test
    fun togglingASourceDelegatesToTheRepository() {
        val repository = FakeNewsRepository()
        val viewModel = NewsViewModel(repository, FakeUiPreferencesRepository(), fixedClock())

        viewModel.setSourceEnabled("tecmundo", false)

        assertEquals(listOf("tecmundo" to false), repository.toggles)
    }

    @Test
    fun sourcesWithoutEnabledFeedsExposeTheEmptyState() {
        val repository = FakeNewsRepository(
            feeds = mapOf(
                NewsCategory.TECHNOLOGY to feed(
                    NewsCategory.TECHNOLOGY,
                    articles = emptyList(),
                    hasEnabledSources = false,
                ),
            ),
        )

        val state = NewsViewModel(repository, FakeUiPreferencesRepository(), fixedClock()).uiState.value

        assertFalse(state.hasEnabledSources)
        assertTrue(state.articles.isEmpty())
    }

    @Test
    fun visibleSourcesOnlyListsTheSelectedCategory() {
        val repository = FakeNewsRepository(
            sources = listOf(
                source(id = "g1_tecnologia", category = NewsCategory.TECHNOLOGY),
                source(id = "g1_economia", category = NewsCategory.ECONOMY),
            ),
        )

        val state = NewsViewModel(repository, FakeUiPreferencesRepository(), fixedClock()).uiState.value

        assertEquals(listOf("g1_tecnologia"), state.visibleSources.map { it.id })
    }

    private fun viewModelWithFailure(kind: NewsFailureKind): NewsViewModel {
        val repository = FakeNewsRepository(
            summary = NewsRefreshSummary(
                successCount = 0,
                failures = listOf(NewsRefreshFailure("g1_tecnologia", kind)),
            ),
        )
        return NewsViewModel(repository, FakeUiPreferencesRepository(), fixedClock())
    }

    private fun fixedClock(): Clock = Clock.fixed(NOW, ZoneOffset.UTC)

    private fun article(id: String = "a1"): NewsArticle = NewsArticle(
        id = id,
        sourceId = "g1_tecnologia",
        category = NewsCategory.TECHNOLOGY,
        title = "Manchete",
        summary = "Resumo",
        link = "https://example.com/$id",
        publishedAt = NOW,
        fetchedAt = NOW,
    )

    private fun source(id: String, category: NewsCategory): NewsSource = NewsSource(
        id = id,
        name = id,
        url = "https://example.com/$id",
        category = category,
        format = NewsFeedFormat.RSS,
    )

    private fun feed(
        category: NewsCategory,
        articles: List<NewsArticle> = emptyList(),
        hasEnabledSources: Boolean = true,
    ): NewsCategoryFeed = NewsCategoryFeed(
        category = category,
        articles = articles,
        sourceNames = mapOf("g1_tecnologia" to "G1 Tecnologia"),
        lastFetchedAt = NOW,
        freshness = NewsFreshness.FRESH,
        hasEnabledSources = hasEnabledSources,
    )

    private class FakeNewsRepository(
        sources: List<NewsSource> = emptyList(),
        feeds: Map<NewsCategory, NewsCategoryFeed> = emptyMap(),
        private val summary: NewsRefreshSummary = NewsRefreshSummary(1, emptyList()),
        private val throwOnRefresh: Boolean = false,
    ) : NewsRepository {
        private val sourceState = MutableStateFlow(sources)
        private val feedStates = feeds.mapValues { (_, feed) -> MutableStateFlow(feed) }

        var ensureSeededCount: Int = 0
            private set
        val refreshCategories = mutableListOf<NewsCategory?>()
        val toggles = mutableListOf<Pair<String, Boolean>>()

        override fun observeSources(): Flow<List<NewsSource>> = sourceState

        override fun observeCategory(category: NewsCategory, limit: Int): Flow<NewsCategoryFeed> =
            feedStates[category] ?: MutableStateFlow(emptyFeed(category))

        override suspend fun ensureSeeded() {
            ensureSeededCount += 1
        }

        override suspend fun refresh(category: NewsCategory?): NewsRefreshSummary {
            refreshCategories += category
            if (throwOnRefresh) error("refresh failed")
            return summary
        }

        override suspend fun setSourceEnabled(sourceId: String, enabled: Boolean) {
            toggles += sourceId to enabled
        }

        private fun emptyFeed(category: NewsCategory): NewsCategoryFeed = NewsCategoryFeed(
            category = category,
            articles = emptyList(),
            sourceNames = emptyMap(),
            lastFetchedAt = null,
            freshness = NewsFreshness.EXPIRED,
            hasEnabledSources = true,
        )
    }

    private class FakeUiPreferencesRepository(
        initial: UiPreferences = UiPreferences(),
    ) : UiPreferencesRepository {
        private val state = MutableStateFlow(initial)

        override val uiPreferences: Flow<UiPreferences> = state

        override suspend fun setThemeMode(themeMode: ThemeMode) {
            state.value = state.value.copy(themeMode = themeMode)
        }

        override suspend fun setSelectedNewsCategory(category: NewsCategory) {
            state.value = state.value.copy(selectedNewsCategory = category)
        }

        override suspend fun setSectionExpanded(section: DashboardSection, expanded: Boolean) {
            val current = state.value.expandedSections
            state.value = state.value.copy(
                expandedSections = if (expanded) current + section else current - section,
            )
        }

        override suspend fun moveSectionUp(section: DashboardSection) = Unit

        override suspend fun moveSectionDown(section: DashboardSection) = Unit
    }

    private companion object {
        val NOW: Instant = Instant.parse("2026-03-01T14:30:00Z")
    }
}
