package dev.personaldashboard.core.designsystem.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Text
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
class SectionCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersTheTitleIconWhenPresent() {
        setCard(title = SectionTitle(text = TITLE, icon = Icons.Filled.Info))

        composeRule.onNodeWithText(text = TITLE).assertIsDisplayed()
        composeRule.onNodeWithTag(testTag = SECTION_TITLE_ICON_TAG).assertIsDisplayed()
    }

    @Test
    fun omitsTheIconWhenTheTitleHasNone() {
        setCard(title = SectionTitle(text = TITLE))

        composeRule.onNodeWithText(text = TITLE).assertIsDisplayed()
        composeRule.onAllNodesWithTag(testTag = SECTION_TITLE_ICON_TAG).assertCountEquals(0)
    }

    @Test
    fun stringTitleOverloadRendersWithoutAnIcon() {
        composeRule.setContent {
            PDashTheme {
                SectionCard(title = TITLE) {
                    Text(text = BODY)
                }
            }
        }

        composeRule.onNodeWithText(text = TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(text = BODY).assertIsDisplayed()
        composeRule.onAllNodesWithTag(testTag = SECTION_TITLE_ICON_TAG).assertCountEquals(0)
    }

    private fun setCard(title: SectionTitle) {
        composeRule.setContent {
            PDashTheme {
                SectionCard(title = title) {
                    Text(text = BODY)
                }
            }
        }
    }

    private companion object {
        const val TITLE = "Clima"
        const val BODY = "Conteúdo da seção"
    }
}
