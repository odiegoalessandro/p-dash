package dev.personaldashboard.feature.dashboard

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.UiPreferences
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DashboardScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersSectionsInThePersistedOrder() {
        setDashboard(UiPreferences(sectionOrder = listOf(DashboardSection.NEWS, DashboardSection.WEATHER)))

        composeRule
            .onAllNodes(
                hasTestTag(sectionTag(DashboardSection.NEWS)) or
                    hasTestTag(sectionTag(DashboardSection.WEATHER)),
            )
            .get(index = 0)
            .assert(hasTestTag(sectionTag(DashboardSection.NEWS)))
    }

    @Test
    fun passesExpansionStateToEachSection() {
        setDashboard(UiPreferences(expandedSections = setOf(DashboardSection.WEATHER)))

        composeRule.onNodeWithText(text = "expanded:${DashboardSection.WEATHER.name}").assertExists()
        composeRule.onNodeWithText(text = "collapsed:${DashboardSection.NEWS.name}").assertDoesNotExist()
        composeRule.onAllNodesWithText(text = COLLAPSED_HINT).get(index = 0).assertExists()
    }

    @Test
    fun disablesMoveUpForTheFirstSectionAndMoveDownForTheLastOne() {
        setDashboard(UiPreferences(sectionOrder = listOf(DashboardSection.NEWS, DashboardSection.WEATHER)))

        composeRule.onAllNodesWithContentDescription(label = MOVE_UP)[0].assertIsNotEnabled()
        composeRule.onAllNodesWithContentDescription(label = MOVE_UP)[1].assertIsEnabled()
        composeRule.onAllNodesWithContentDescription(label = MOVE_DOWN)[0].assertIsEnabled()
        composeRule.onAllNodesWithContentDescription(label = MOVE_DOWN)[1].assertIsNotEnabled()
    }

    @Test
    fun forwardsReorderAndExpansionIntents() {
        val toggled = mutableListOf<DashboardSection>()
        val moved = mutableListOf<Pair<String, DashboardSection>>()
        setDashboard(
            preferences = UiPreferences(
                sectionOrder = listOf(DashboardSection.NEWS, DashboardSection.WEATHER),
                expandedSections = setOf(DashboardSection.NEWS),
            ),
            actions = DashboardActions(
                onClose = {},
                onOpenSettings = {},
                onToggleSection = { section -> toggled += section },
                onMoveSectionUp = { section -> moved += "up" to section },
                onMoveSectionDown = { section -> moved += "down" to section },
            ),
        )

        composeRule.onAllNodesWithContentDescription(label = EXPAND)[0].performClick()
        composeRule.onAllNodesWithContentDescription(label = COLLAPSE)[0].performClick()
        composeRule.onAllNodesWithContentDescription(label = MOVE_DOWN)[0].performClick()
        composeRule.onAllNodesWithContentDescription(label = MOVE_UP)[1].performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(DashboardSection.WEATHER, DashboardSection.NEWS), toggled)
        assertEquals(
            listOf("down" to DashboardSection.NEWS, "up" to DashboardSection.WEATHER),
            moved,
        )
    }

    @Test
    fun forwardsHeaderIntents() {
        var closed = false
        var settingsOpened = false
        setDashboard(
            preferences = UiPreferences(),
            actions = DashboardActions(
                onClose = { closed = true },
                onOpenSettings = { settingsOpened = true },
                onToggleSection = {},
                onMoveSectionUp = {},
                onMoveSectionDown = {},
            ),
        )

        composeRule.onNodeWithText(text = CLOSE).performClick()
        composeRule.onNodeWithText(text = SETTINGS).performClick()
        composeRule.waitForIdle()

        assertTrue(closed)
        assertTrue(settingsOpened)
    }

    private fun setDashboard(
        preferences: UiPreferences,
        actions: DashboardActions = noopActions(),
    ) {
        composeRule.setContent {
            PDashTheme {
                DashboardScreen(
                    preferences = preferences,
                    actions = actions,
                    sectionContent = { section, hostActions ->
                        DashboardSectionCard(
                            title = section.name,
                            modifier = Modifier.testTag(sectionTag(section)),
                            hostActions = hostActions,
                        ) {
                            Text(
                                text = if (hostActions.expanded) {
                                    "expanded:${section.name}"
                                } else {
                                    "collapsed:${section.name}"
                                },
                            )
                        }
                    },
                )
            }
        }
    }

    private fun noopActions() = DashboardActions(
        onClose = {},
        onOpenSettings = {},
        onToggleSection = {},
        onMoveSectionUp = {},
        onMoveSectionDown = {},
    )

    private fun sectionTag(section: DashboardSection) = "section:${section.name}"

    private companion object {
        const val CLOSE = "Fechar"
        const val SETTINGS = "Ajustes"
        const val MOVE_UP = "Mover seção para cima"
        const val MOVE_DOWN = "Mover seção para baixo"
        const val EXPAND = "Expandir seção"
        const val COLLAPSE = "Recolher seção"
        const val COLLAPSED_HINT = "Seção recolhida."
    }
}
