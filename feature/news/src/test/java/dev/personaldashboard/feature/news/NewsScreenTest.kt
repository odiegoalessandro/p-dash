package dev.personaldashboard.feature.news

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.personaldashboard.core.designsystem.components.EMPTY_STATE_ICON_TAG
import dev.personaldashboard.core.designsystem.components.FRESHNESS_SIGNAL_TAG
import dev.personaldashboard.core.designsystem.components.SECTION_REFRESH_ACTION_TAG
import dev.personaldashboard.core.designsystem.components.SECTION_SETTINGS_ACTION_TAG
import dev.personaldashboard.core.designsystem.components.SECTION_TITLE_ICON_TAG
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.core.news.model.NewsFreshness
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NewsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsTheLoadingStateBeforeTheFirstCacheRead() {
        setScreen(NewsUiState(loading = true))

        composeRule.onNodeWithText(text = LOADING).assertExists()
    }

    @Test
    fun showsTheEmptyNoticeWithoutArticles() {
        setScreen(NewsUiState(loading = false, hasEnabledSources = true))

        composeRule.onNodeWithText(text = EMPTY).assertExists()
    }

    @Test
    fun showsTheNoSourcesNoticeWhenEverySourceIsDisabled() {
        setScreen(NewsUiState(loading = false, hasEnabledSources = false))

        composeRule.onNodeWithText(text = NO_SOURCES).assertExists()
    }

    @Test
    fun emptyStateShowsTheIconAndRefreshesFromTheAction() {
        var refreshed = false
        setScreen(
            state = NewsUiState(loading = false, hasEnabledSources = true),
            actions = NewsActions(
                onRefresh = { refreshed = true },
                onOpenSettings = {},
            ),
        )

        composeRule.onNodeWithTag(testTag = EMPTY_STATE_ICON_TAG).assertExists()
        composeRule.onNodeWithText(text = EMPTY).assertExists()
        composeRule.onNodeWithText(text = EMPTY_ACTION).performClick()
        composeRule.waitForIdle()

        assertTrue(refreshed)
    }

    @Test
    fun rendersCachedArticlesWithASingleFreshnessSignal() {
        setScreen(
            NewsUiState(
                loading = false,
                articles = listOf(ARTICLE),
                freshness = NewsFreshness.STALE,
                updatedAtLabel = "01/03 11:45",
                hasEnabledSources = true,
                failure = null,
            ),
        )

        composeRule.onNodeWithText(text = ARTICLE.title).assertExists()
        composeRule.onNodeWithText(text = "Desatualizado · 01/03 11:45").assertExists()
        composeRule.onAllNodesWithTag(testTag = FRESHNESS_SIGNAL_TAG).assertCountEquals(1)
        composeRule.onAllNodesWithText(text = "Atualizado em 01/03 11:45").assertCountEquals(0)
        composeRule.onNodeWithTag(testTag = SECTION_TITLE_ICON_TAG).assertExists()
    }

    @Test
    fun keepsTheCachedArticlesWhenTheRefreshFailsOffline() {
        setScreen(
            NewsUiState(
                loading = false,
                articles = listOf(ARTICLE),
                freshness = NewsFreshness.STALE,
                updatedAtLabel = "01/03 11:45",
                hasEnabledSources = true,
                failure = NewsUiFailure.OFFLINE,
            ),
        )

        composeRule.onNodeWithText(text = ARTICLE.title).assertExists()
        composeRule.onNodeWithText(text = OFFLINE_NOTICE).assertExists()
        composeRule.onAllNodesWithTag(testTag = FRESHNESS_SIGNAL_TAG).assertCountEquals(0)
    }

    @Test
    fun collapsedSectionSummarisesTheHeadlinesInASingleLine() {
        setScreen(
            state = NewsUiState(loading = false, articles = listOf(ARTICLE), hasEnabledSources = true),
            hostActions = SectionHostActions(expanded = false, onToggleExpanded = {}),
        )

        composeRule.onNodeWithText(text = "1 manchete").assertExists()
        composeRule.onNodeWithText(text = ARTICLE.title).assertDoesNotExist()
    }

    @Test
    fun refreshInvokesTheAction() {
        var refreshed = false
        setScreen(
            state = NewsUiState(loading = false),
            actions = NewsActions(
                onRefresh = { refreshed = true },
                onOpenSettings = {},
            ),
        )

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).performClick()
        composeRule.waitForIdle()

        assertTrue(refreshed)
    }

    @Test
    fun disablesRefreshWhileARefreshIsRunning() {
        setScreen(NewsUiState(loading = false, refreshing = true))

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).assertIsNotEnabled()
    }

    @Test
    fun settingsActionInvokesTheCallback() {
        var opened = false
        setScreen(
            state = NewsUiState(loading = false),
            actions = NewsActions(onRefresh = {}, onOpenSettings = { opened = true }),
        )

        composeRule.onNodeWithTag(testTag = SECTION_SETTINGS_ACTION_TAG).performClick()
        composeRule.waitForIdle()

        assertTrue(opened)
    }

    @Test
    fun categoryChoicesAreNoLongerRenderedOnTheCard() {
        setScreen(NewsUiState(loading = false))

        composeRule.onAllNodesWithText(text = TECHNOLOGY_LABEL).assertCountEquals(0)
        composeRule.onAllNodesWithText(text = ECONOMY_LABEL).assertCountEquals(0)
    }

    private fun setScreen(
        state: NewsUiState,
        actions: NewsActions = NewsActions(
            onRefresh = {},
            onOpenSettings = {},
        ),
        hostActions: SectionHostActions? = null,
    ) {
        composeRule.setContent {
            PDashTheme {
                NewsScreen(state = state, actions = actions, hostActions = hostActions)
            }
        }
    }

    private companion object {
        const val LOADING = "Carregando notícias…"
        const val EMPTY = "Nenhuma notícia disponível. Toque em Atualizar."
        const val EMPTY_ACTION = "Atualizar agora"
        const val NO_SOURCES = "Nenhuma fonte ativa nesta categoria."
        const val OFFLINE_NOTICE = "Sem conexão. Exibindo as notícias salvas."
        const val TECHNOLOGY_LABEL = "Tecnologia"
        const val ECONOMY_LABEL = "Economia"

        val ARTICLE = NewsArticleUi(
            id = "1",
            title = "Nova versão do Android chega ao mercado",
            summary = "Resumo curto.",
            link = "https://example.com/noticia",
            sourceName = "G1 Tecnologia",
            publishedAtLabel = "01/03 11:30",
        )
    }
}
