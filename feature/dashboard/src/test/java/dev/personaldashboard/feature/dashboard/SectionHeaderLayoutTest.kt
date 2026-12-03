package dev.personaldashboard.feature.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regression for the Google Tasks header overflow: three feature actions plus
 * the three host controls must still leave the section title and the collapse
 * control visible at a narrow phone width. A single header row used to squeeze
 * both to zero width.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SectionHeaderLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun manyHeaderActionsKeepTheTitleAndHostControlsVisible() {
        composeRule.setContent {
            PDashTheme {
                Box(modifier = Modifier.width(width = 320.dp)) {
                    DashboardSectionCard(
                        title = TITLE,
                        hostActions = SectionHostActions(
                            expanded = true,
                            canMoveUp = true,
                            canMoveDown = true,
                            onToggleExpanded = {},
                            onMoveUp = {},
                            onMoveDown = {},
                        ),
                        headerActions = {
                            TextButton(onClick = {}) { Text(text = "Listas") }
                            TextButton(onClick = {}) { Text(text = "Atualizar") }
                            TextButton(onClick = {}) { Text(text = "Nova tarefa") }
                        },
                    ) {
                        Text(text = "conteúdo")
                    }
                }
            }
        }

        composeRule.onNodeWithText(text = TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(text = "Listas").assertIsDisplayed()
        composeRule.onNodeWithText(text = "Nova tarefa").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription(label = COLLAPSE)[0].assertIsDisplayed()
    }

    private companion object {
        const val TITLE = "Tarefas"
        const val COLLAPSE = "Recolher seção"
    }
}
