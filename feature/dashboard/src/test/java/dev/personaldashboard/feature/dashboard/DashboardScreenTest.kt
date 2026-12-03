package dev.personaldashboard.feature.dashboard

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.personaldashboard.core.common.preferences.DashboardSection
import dev.personaldashboard.core.common.preferences.UiPreferences
import dev.personaldashboard.core.designsystem.components.DashboardSectionCard
import dev.personaldashboard.core.designsystem.components.SYNC_STATE_ICON_TAG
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
    fun forwardsExpansionIntent() {
        val toggled = mutableListOf<DashboardSection>()
        setDashboard(
            preferences = UiPreferences(
                sectionOrder = listOf(DashboardSection.NEWS, DashboardSection.WEATHER),
                expandedSections = setOf(DashboardSection.NEWS),
            ),
            actions = DashboardActions(
                onClose = {},
                onOpenSettings = {},
                onToggleSection = { section -> toggled += section },
            ),
        )

        composeRule.onAllNodesWithContentDescription(label = EXPAND)[0].performClick()
        composeRule.onAllNodesWithContentDescription(label = COLLAPSE)[0].performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(DashboardSection.WEATHER, DashboardSection.NEWS), toggled)
    }

    @Test
    fun reorderControlsAreNotRenderedOnTheDashboard() {
        setDashboard(
            UiPreferences(
                sectionOrder = listOf(DashboardSection.NEWS, DashboardSection.WEATHER),
                expandedSections = emptySet(),
            ),
        )

        composeRule.onAllNodesWithContentDescription(label = MOVE_UP).assertCountEquals(0)
        composeRule.onAllNodesWithContentDescription(label = MOVE_DOWN).assertCountEquals(0)
        // The disclosure chevron remains the only header control on each card.
        composeRule.onAllNodesWithContentDescription(label = EXPAND)
            .get(index = 0)
            .assertIsDisplayed()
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
            ),
        )

        composeRule.onNodeWithContentDescription(label = CLOSE).performClick()
        composeRule.onNodeWithContentDescription(label = SETTINGS).performClick()
        composeRule.waitForIdle()

        assertTrue(closed)
        assertTrue(settingsOpened)
    }

    @Test
    fun headerActionsAreIconOnlyWithAccessibleLabels() {
        setDashboard(preferences = UiPreferences())

        composeRule.onNodeWithContentDescription(label = SETTINGS).assertExists()
        composeRule.onNodeWithContentDescription(label = CLOSE).assertExists()
        composeRule.onAllNodesWithText(text = SETTINGS).assertCountEquals(0)
        composeRule.onAllNodesWithText(text = CLOSE).assertCountEquals(0)
    }

    @Test
    fun hidesSyncChipWhenOnlineWithNothingPending() {
        setDashboard(preferences = UiPreferences(), syncStatus = SyncStatus(pendingCount = 0, isOnline = true))

        composeRule.onAllNodesWithText(text = OFFLINE).assertCountEquals(0)
        composeRule.onAllNodesWithText(text = "pendentes", substring = true).assertCountEquals(0)
    }

    @Test
    fun showsOfflineChipWhenOffline() {
        setDashboard(preferences = UiPreferences(), syncStatus = SyncStatus(pendingCount = 0, isOnline = false))

        composeRule.onNodeWithText(text = OFFLINE).assertExists()
    }

    @Test
    fun showsPendingCountWhenOnline() {
        setDashboard(preferences = UiPreferences(), syncStatus = SyncStatus(pendingCount = 2, isOnline = true))

        composeRule.onNodeWithText(text = "2 pendentes").assertExists()
    }

    @Test
    fun showsCombinedChipWhenOfflineWithPending() {
        setDashboard(preferences = UiPreferences(), syncStatus = SyncStatus(pendingCount = 1, isOnline = false))

        composeRule.onNodeWithText(text = "Offline · 1 pendente").assertExists()
    }

    @Test
    fun pendingChipStaysCalmWithoutAnIcon() {
        setDashboard(preferences = UiPreferences(), syncStatus = SyncStatus(pendingCount = 2))

        composeRule.onNodeWithText(text = "2 pendentes").assertExists()
        listOf("PENDING", "RETRYING", "CONFLICT", "FAILED").forEach { kind ->
            composeRule.onAllNodesWithTag(
                testTag = "$SYNC_STATE_ICON_TAG:$kind",
                useUnmergedTree = true,
            ).assertCountEquals(0)
        }
    }

    @Test
    fun retryChipWarnsWithTheRefreshIcon() {
        setDashboard(
            preferences = UiPreferences(),
            syncStatus = SyncStatus(pendingCount = 1, retryCount = 1),
        )

        composeRule.onNodeWithText(text = "1 nova tentativa").assertExists()
        composeRule.onNodeWithTag(
            testTag = "$SYNC_STATE_ICON_TAG:RETRYING",
            useUnmergedTree = true,
        ).assertExists()
    }

    @Test
    fun conflictChipReadsAsAnError() {
        setDashboard(preferences = UiPreferences(), syncStatus = SyncStatus(conflictCount = 1))

        composeRule.onNodeWithText(text = "1 conflito").assertExists()
        composeRule.onNodeWithTag(
            testTag = "$SYNC_STATE_ICON_TAG:CONFLICT",
            useUnmergedTree = true,
        ).assertExists()
    }

    @Test
    fun failureChipReadsAsAnError() {
        setDashboard(preferences = UiPreferences(), syncStatus = SyncStatus(failedCount = 2))

        composeRule.onNodeWithText(text = "2 falhas").assertExists()
        composeRule.onNodeWithTag(
            testTag = "$SYNC_STATE_ICON_TAG:FAILED",
            useUnmergedTree = true,
        ).assertExists()
    }

    private fun setDashboard(
        preferences: UiPreferences,
        actions: DashboardActions = noopActions(),
        syncStatus: SyncStatus = SyncStatus(),
    ) {
        composeRule.setContent {
            PDashTheme {
                DashboardScreen(
                    preferences = preferences,
                    actions = actions,
                    syncStatus = syncStatus,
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
        const val OFFLINE = "Offline"
    }
}
