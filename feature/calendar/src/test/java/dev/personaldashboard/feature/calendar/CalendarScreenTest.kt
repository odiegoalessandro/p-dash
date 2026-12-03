package dev.personaldashboard.feature.calendar

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import dev.personaldashboard.core.designsystem.components.SECTION_REFRESH_ACTION_TAG
import dev.personaldashboard.core.designsystem.components.SECTION_SETTINGS_ACTION_TAG
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.core.model.SelectedCalendar
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CalendarScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun calendarSelectionIsNoLongerOnTheCard() {
        setScreen(connectedState())

        composeRule.onAllNodesWithText(text = MANAGE_LABEL).assertCountEquals(0)
        composeRule.onAllNodesWithText(text = LOAD_CALENDARS_LABEL).assertCountEquals(0)
    }

    @Test
    fun settingsActionInvokesTheCallback() {
        var opened = false
        setScreen(
            state = connectedState(),
            actions = defaultActions(onOpenSettings = { opened = true }),
        )

        composeRule.onNodeWithTag(testTag = SECTION_SETTINGS_ACTION_TAG).performClick()
        composeRule.waitForIdle()

        assertTrue(opened)
    }

    @Test
    fun refreshInvokesTheAction() {
        var refreshed = false
        setScreen(
            state = connectedState(),
            actions = CalendarActions(
                onRefresh = { refreshed = true },
                onNewEvent = {},
                onEditEvent = {},
                onOpenSettings = {},
            ),
        )

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).performClick()
        composeRule.waitForIdle()

        assertTrue(refreshed)
    }

    @Test
    fun disablesRefreshWhileARefreshIsRunning() {
        setScreen(connectedState().copy(isRefreshing = true))

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).assertIsNotEnabled()
    }

    private fun connectedState(): CalendarUiState = CalendarUiState(
        hasAccount = true,
        selectedCalendars = listOf(
            SelectedCalendar(
                accountId = "account",
                calendarId = "primary",
                summary = "Pessoal",
            ),
        ),
    )

    private fun setScreen(
        state: CalendarUiState,
        actions: CalendarActions = defaultActions(),
    ) {
        composeRule.setContent {
            PDashTheme {
                CalendarScreen(
                    state = state,
                    actions = actions,
                    editorActions = CalendarEditorActions(
                        onDeleteEvent = {},
                        onDismiss = {},
                        onChange = { editor -> editor },
                        onSave = {},
                    ),
                )
            }
        }
    }

    private fun defaultActions(onOpenSettings: () -> Unit = {}): CalendarActions = CalendarActions(
        onRefresh = {},
        onNewEvent = {},
        onEditEvent = {},
        onOpenSettings = onOpenSettings,
    )

    private companion object {
        const val MANAGE_LABEL = "Calendários"
        const val LOAD_CALENDARS_LABEL = "Carregar calendários"
    }
}
