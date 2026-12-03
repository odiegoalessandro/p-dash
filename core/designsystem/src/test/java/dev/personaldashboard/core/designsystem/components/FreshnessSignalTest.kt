package dev.personaldashboard.core.designsystem.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FreshnessSignalTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun joinsTheLabelAndTimestampIntoASingleSignal() {
        setSignal(label = LABEL, timestamp = TIMESTAMP)

        composeRule.onNodeWithText(text = "$LABEL · $TIMESTAMP").assertIsDisplayed()
        composeRule.onAllNodesWithTag(testTag = FRESHNESS_SIGNAL_TAG).assertCountEquals(1)
    }

    @Test
    fun rendersOnlyTheLabelWithoutATimestamp() {
        setSignal(label = LABEL, timestamp = null)

        composeRule.onNodeWithTag(testTag = FRESHNESS_SIGNAL_TAG).assertIsDisplayed()
        composeRule.onNodeWithText(text = LABEL).assertIsDisplayed()
    }

    @Test
    fun rendersNothingWhenBothPartsAreMissing() {
        setSignal(label = null, timestamp = null)

        composeRule.onAllNodesWithTag(testTag = FRESHNESS_SIGNAL_TAG).assertCountEquals(0)
    }

    private fun setSignal(label: String?, timestamp: String?) {
        composeRule.setContent {
            PDashTheme {
                FreshnessSignal(
                    label = label,
                    tone = FreshnessTone.NEUTRAL,
                    timestamp = timestamp,
                )
            }
        }
    }

    private companion object {
        const val LABEL = "Desatualizado"
        const val TIMESTAMP = "11:30"
    }
}
