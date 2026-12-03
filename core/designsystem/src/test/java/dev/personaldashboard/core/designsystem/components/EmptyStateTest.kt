package dev.personaldashboard.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EmptyStateTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersTheIconAndMessage() {
        setEmptyState(onAction = null)

        composeRule.onNodeWithTag(testTag = EMPTY_STATE_ICON_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(text = MESSAGE).assertIsDisplayed()
    }

    @Test
    fun actionIsHiddenWithoutCallback() {
        setEmptyState(onAction = null)

        composeRule.onAllNodesWithText(text = ACTION).assertCountEquals(0)
    }

    @Test
    fun actionIsShownAndInvokesTheCallback() {
        var taps = 0
        setEmptyState(onAction = { taps++ })

        composeRule.onNodeWithText(text = ACTION).assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(1, taps)
    }

    private fun setEmptyState(onAction: (() -> Unit)?) {
        composeRule.setContent {
            PDashTheme {
                EmptyState(
                    icon = Icons.Filled.Info,
                    message = MESSAGE,
                    actionLabel = ACTION,
                    onAction = onAction,
                )
            }
        }
    }

    private companion object {
        const val MESSAGE = "Nenhum item por aqui."
        const val ACTION = "Atualizar agora"
    }
}
