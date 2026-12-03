package dev.personaldashboard.core.designsystem.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
class ErrorBannerTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersTheGivenMessage() {
        setBanner(onRetry = null)

        composeRule.onNodeWithText(text = MESSAGE).assertIsDisplayed()
    }

    @Test
    fun retryActionIsHiddenWithoutCallback() {
        setBanner(onRetry = null)

        composeRule.onAllNodesWithText(text = RETRY).assertCountEquals(0)
    }

    @Test
    fun retryActionIsShownAndInvokesTheCallback() {
        var retried = 0
        setBanner(onRetry = { retried++ })

        composeRule.onNodeWithText(text = RETRY).assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(1, retried)
    }

    private fun setBanner(onRetry: (() -> Unit)?) {
        composeRule.setContent {
            PDashTheme {
                ErrorBanner(message = MESSAGE, onRetry = onRetry)
            }
        }
    }

    private companion object {
        const val MESSAGE = "Não foi possível atualizar. Exibindo os dados salvos."
        const val RETRY = "Tentar novamente"
    }
}
