package dev.personaldashboard.feature.weather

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
import dev.personaldashboard.core.designsystem.components.SECTION_TITLE_ICON_TAG
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.core.weather.freshness.ForecastFreshness
import dev.personaldashboard.core.weather.repository.WeatherFailure
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WeatherScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsTheLoadingStateBeforeTheFirstCacheRead() {
        setScreen(WeatherUiState(loading = true))

        composeRule.onNodeWithText(text = LOADING).assertExists()
    }

    @Test
    fun showsTheEmptyNoticeWithoutLocations() {
        setScreen(WeatherUiState(loading = false, locations = emptyList()))

        composeRule.onNodeWithText(text = EMPTY).assertExists()
    }

    @Test
    fun emptyStateShowsTheIconAndRefreshesFromTheAction() {
        var refreshed = false
        setScreen(
            state = WeatherUiState(loading = false),
            actions = WeatherActions(onRefresh = { refreshed = true }),
        )

        composeRule.onNodeWithTag(testTag = EMPTY_STATE_ICON_TAG).assertExists()
        composeRule.onNodeWithText(text = EMPTY).assertExists()
        composeRule.onNodeWithText(text = EMPTY_ACTION).performClick()
        composeRule.waitForIdle()

        assertTrue(refreshed)
    }

    @Test
    fun rendersACachedForecastWithASingleFreshnessSignal() {
        setScreen(
            WeatherUiState(
                loading = false,
                locations = listOf(SOROCABA),
            ),
        )

        composeRule.onNodeWithText(text = "Sorocaba").assertExists()
        composeRule.onNodeWithText(text = "24 °C").assertExists()
        composeRule.onNodeWithText(text = "Parcialmente nublado").assertExists()
        composeRule.onNodeWithText(text = "Mín. 18 °C · Máx. 29 °C").assertExists()
        composeRule.onNodeWithText(text = "Desatualizado · 11:30").assertExists()
        composeRule.onAllNodesWithTag(testTag = FRESHNESS_SIGNAL_TAG).assertCountEquals(1)
        composeRule.onAllNodesWithText(text = "Atualizado às 11:30").assertCountEquals(0)
        composeRule.onNodeWithTag(testTag = SECTION_TITLE_ICON_TAG).assertExists()
    }

    @Test
    fun showsNoDataForALocationWithoutACacheEntry() {
        setScreen(
            WeatherUiState(
                loading = false,
                locations = listOf(WeatherLocationUi(id = "santo_amaro", name = "Santo Amaro", hasData = false)),
            ),
        )

        composeRule.onNodeWithText(text = NO_DATA).assertExists()
    }

    @Test
    fun keepsTheCachedForecastWhenTheRefreshFailsOffline() {
        setScreen(
            WeatherUiState(
                loading = false,
                locations = listOf(SOROCABA),
                failure = WeatherFailure.NETWORK_UNAVAILABLE,
            ),
        )

        composeRule.onNodeWithText(text = "24 °C").assertExists()
        composeRule.onNodeWithText(text = OFFLINE_NOTICE).assertExists()
        composeRule.onAllNodesWithTag(testTag = FRESHNESS_SIGNAL_TAG).assertCountEquals(0)
    }

    @Test
    fun collapsedSectionShowsTheForecastInASingleLine() {
        setScreen(
            state = WeatherUiState(loading = false, locations = listOf(SOROCABA)),
            hostActions = SectionHostActions(expanded = false, onToggleExpanded = {}),
        )

        composeRule.onNodeWithText(text = "Sorocaba · 24 °C").assertExists()
        composeRule.onNodeWithText(text = "Parcialmente nublado").assertDoesNotExist()
    }

    @Test
    fun refreshInvokesTheAction() {
        var refreshed = false
        setScreen(
            state = WeatherUiState(loading = false),
            actions = WeatherActions(onRefresh = { refreshed = true }),
        )

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).performClick()
        composeRule.waitForIdle()

        assertTrue(refreshed)
    }

    @Test
    fun disablesRefreshWhileARefreshIsRunning() {
        setScreen(WeatherUiState(loading = false, refreshing = true))

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).assertIsNotEnabled()
    }

    private fun setScreen(
        state: WeatherUiState,
        actions: WeatherActions = WeatherActions(onRefresh = {}),
        hostActions: SectionHostActions? = null,
    ) {
        composeRule.setContent {
            PDashTheme {
                WeatherScreen(state = state, actions = actions, hostActions = hostActions)
            }
        }
    }

    private companion object {
        const val LOADING = "Carregando previsão…"
        const val EMPTY = "Nenhuma previsão disponível. Toque em Atualizar."
        const val EMPTY_ACTION = "Atualizar agora"
        const val NO_DATA = "Sem dados"
        const val OFFLINE_NOTICE = "Sem conexão. Exibindo os dados salvos."

        val SOROCABA = WeatherLocationUi(
            id = "sorocaba",
            name = "Sorocaba",
            hasData = true,
            temperatureC = 24.0,
            condition = "Parcialmente nublado",
            minC = 18.0,
            maxC = 29.0,
            updatedAtLabel = "11:30",
            freshness = ForecastFreshness.STALE,
        )
    }
}
