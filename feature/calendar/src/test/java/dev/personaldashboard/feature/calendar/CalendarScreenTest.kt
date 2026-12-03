package dev.personaldashboard.feature.calendar

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.personaldashboard.core.calendar.CalendarSyncStatus
import dev.personaldashboard.core.designsystem.components.SECTION_REFRESH_ACTION_TAG
import dev.personaldashboard.core.designsystem.components.SECTION_SETTINGS_ACTION_TAG
import dev.personaldashboard.core.designsystem.components.SYNC_STATE_ICON_TAG
import dev.personaldashboard.core.designsystem.theme.PDashTheme
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SelectedCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.LocalDate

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

    @Test
    fun startUsesADateAndTimePicker() {
        var changed = editorState()
        setScreen(
            state = connectedState().copy(editor = changed),
            editorActions = recordingEditorActions { changed = it },
        )

        composeRule.onNodeWithTag(testTag = CALENDAR_START_FIELD_TAG).performClick()
        composeRule.onNodeWithText(text = "15", substring = true).performClick()
        composeRule.onNodeWithText(text = CONFIRM).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(text = TIME_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(text = CONFIRM).performClick()
        composeRule.waitForIdle()

        assertEquals("2026-03-15T09:30", changed.start)
    }

    @Test
    fun syncStatesRenderWithDistinctIcons() {
        val day = CalendarDay(
            date = LocalDate.of(2026, 3, 10),
            events = listOf(
                eventItem(status = CalendarSyncStatus.PENDING, summary = "Evento A"),
                eventItem(status = CalendarSyncStatus.RETRYING, summary = "Evento B"),
                eventItem(status = CalendarSyncStatus.CONFLICT, summary = "Evento C"),
                eventItem(status = CalendarSyncStatus.FAILED, summary = "Evento D"),
            ),
        )
        setScreen(connectedState().copy(days = listOf(day)))

        composeRule.onNodeWithText(text = "Pendente").assertExists()
        composeRule.onNodeWithText(text = "Reenviando").assertExists()
        composeRule.onNodeWithText(text = "Conflito").assertExists()
        composeRule.onNodeWithText(text = "Falhou").assertExists()
        composeRule.onAllNodesWithTag(
            testTag = "$SYNC_STATE_ICON_TAG:PENDING",
            useUnmergedTree = true,
        ).assertCountEquals(0)
        composeRule.onNodeWithTag(
            testTag = "$SYNC_STATE_ICON_TAG:RETRYING",
            useUnmergedTree = true,
        ).assertExists()
        composeRule.onNodeWithTag(
            testTag = "$SYNC_STATE_ICON_TAG:CONFLICT",
            useUnmergedTree = true,
        ).assertExists()
        composeRule.onNodeWithTag(
            testTag = "$SYNC_STATE_ICON_TAG:FAILED",
            useUnmergedTree = true,
        ).assertExists()
    }

    private fun eventItem(status: CalendarSyncStatus, summary: String): CalendarEventItem =
        CalendarEventItem(
            event = CalendarEvent(
                id = summary,
                accountId = "account",
                calendarId = "primary",
                summary = summary,
                startAt = Instant.parse("2026-03-10T12:30:00Z"),
                endAt = Instant.parse("2026-03-10T13:30:00Z"),
                timeZone = "America/Sao_Paulo",
                updatedAt = Instant.parse("2026-03-10T12:00:00Z"),
            ),
            timeLabel = "09:30",
            calendarLabel = "Pessoal",
            syncStatus = status,
        )

    @Test
    fun endUsesADateAndTimePicker() {
        var changed = editorState()
        setScreen(
            state = connectedState().copy(editor = changed),
            editorActions = recordingEditorActions { changed = it },
        )

        composeRule.onNodeWithTag(testTag = CALENDAR_END_FIELD_TAG).performScrollTo().performClick()
        composeRule.onNodeWithText(text = "15", substring = true).performClick()
        composeRule.onNodeWithText(text = CONFIRM).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(text = CONFIRM).performClick()
        composeRule.waitForIdle()

        assertEquals("2026-03-15T10:30", changed.end)
    }

    private fun editorState(): CalendarEditorState = CalendarEditorState(
        summary = "Reunião",
        start = "2026-03-10T09:30",
        end = "2026-03-10T10:30",
        timeZone = "America/Sao_Paulo",
        calendarOptions = listOf(
            SelectedCalendar(
                accountId = "account",
                calendarId = "primary",
                summary = "Pessoal",
            ),
        ),
        calendarId = "primary",
    )

    private fun recordingEditorActions(
        onChange: (CalendarEditorState) -> Unit,
    ): CalendarEditorActions = CalendarEditorActions(
        onDeleteEvent = {},
        onDismiss = {},
        onChange = { transform -> onChange(transform(editorState())) },
        onSave = {},
    )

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
        editorActions: CalendarEditorActions = CalendarEditorActions(
            onDeleteEvent = {},
            onDismiss = {},
            onChange = { editor -> editor },
            onSave = {},
        ),
    ) {
        composeRule.setContent {
            PDashTheme {
                CalendarScreen(
                    state = state,
                    actions = actions,
                    editorActions = editorActions,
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
        const val CONFIRM = "OK"
        const val TIME_TITLE = "Horário"
    }
}
