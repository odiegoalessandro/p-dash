package dev.personaldashboard.feature.dashboard

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.SectionExtras
import dev.personaldashboard.core.designsystem.components.SectionHostActions
import dev.personaldashboard.core.designsystem.components.SectionSummary
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SectionSummaryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun collapsedCardShowsTheSummaryInsteadOfTheContent() {
        setCard(
            expanded = false,
            summary = { SectionSummary(text = SUMMARY) },
            content = { Text(text = CONTENT) },
        )

        composeRule.onNodeWithText(text = SUMMARY).assertExists()
        composeRule.onNodeWithText(text = CONTENT).assertDoesNotExist()
    }

    @Test
    fun expandedCardShowsTheContentAndHidesTheSummary() {
        setCard(
            expanded = true,
            summary = { SectionSummary(text = SUMMARY) },
            content = { Text(text = CONTENT) },
        )

        composeRule.onNodeWithText(text = CONTENT).assertExists()
        composeRule.onNodeWithText(text = SUMMARY).assertDoesNotExist()
    }

    @Test
    fun collapsedCardWithoutASummaryFallsBackToTheGenericHint() {
        setCard(
            expanded = false,
            summary = null,
            content = { Text(text = CONTENT) },
        )

        composeRule.onNodeWithText(text = COLLAPSED_HINT).assertExists()
        composeRule.onNodeWithText(text = CONTENT).assertDoesNotExist()
    }

    @Test
    fun collapsedToggleReportsItsStateForTalkBack() {
        setCard(
            expanded = false,
            summary = { SectionSummary(text = SUMMARY) },
            content = { Text(text = CONTENT) },
        )

        composeRule
            .onNodeWithContentDescription(label = EXPAND)
            .assert(hasStateDescription(COLLAPSED_STATE))
    }

    @Test
    fun expandedToggleReportsItsStateForTalkBack() {
        setCard(
            expanded = true,
            summary = { SectionSummary(text = SUMMARY) },
            content = { Text(text = CONTENT) },
        )

        composeRule
            .onNodeWithContentDescription(label = COLLAPSE)
            .assert(hasStateDescription(EXPANDED_STATE))
    }

    private fun setCard(
        expanded: Boolean,
        summary: (@Composable ColumnScope.() -> Unit)?,
        content: @Composable ColumnScope.() -> Unit,
    ) {
        composeRule.setContent {
            PDashTheme {
                DashboardSectionCard(
                    title = TITLE,
                    hostActions = SectionHostActions(expanded = expanded, onToggleExpanded = {}),
                    extras = SectionExtras(summary = summary),
                    content = content,
                )
            }
        }
    }

    private companion object {
        const val TITLE = "Título"
        const val SUMMARY = "Resumo de uma linha"
        const val CONTENT = "Conteúdo completo"
        const val COLLAPSED_HINT = "Seção recolhida."
        const val EXPAND = "Expandir seção"
        const val COLLAPSE = "Recolher seção"
        const val EXPANDED_STATE = "Expandida"
        const val COLLAPSED_STATE = "Recolhida"
    }
}
