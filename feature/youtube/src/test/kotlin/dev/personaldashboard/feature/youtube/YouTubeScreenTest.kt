package dev.personaldashboard.feature.youtube

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.personaldashboard.core.designsystem.components.SECTION_REFRESH_ACTION_TAG
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class YouTubeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun refreshInvokesTheAction() {
        var refreshed = false
        setScreen(
            state = YouTubeUiState(loading = false, hasAccount = true),
            actions = YouTubeActions(onRefresh = { refreshed = true }, onSelectChannel = {}),
        )

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).performClick()
        composeRule.waitForIdle()

        assertTrue(refreshed)
    }

    @Test
    fun disablesRefreshWhileARefreshIsRunning() {
        setScreen(YouTubeUiState(loading = false, hasAccount = true, refreshing = true))

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).assertIsNotEnabled()
    }

    private fun setScreen(
        state: YouTubeUiState,
        actions: YouTubeActions = YouTubeActions(onRefresh = {}, onSelectChannel = {}),
    ) {
        composeRule.setContent {
            PDashTheme {
                YouTubeScreen(state = state, actions = actions)
            }
        }
    }
}
