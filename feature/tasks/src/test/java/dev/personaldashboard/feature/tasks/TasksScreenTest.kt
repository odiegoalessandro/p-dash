package dev.personaldashboard.feature.tasks

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.personaldashboard.core.designsystem.components.SECTION_REFRESH_ACTION_TAG
import dev.personaldashboard.core.designsystem.components.SECTION_SETTINGS_ACTION_TAG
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
class TasksScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun listManagementIsNoLongerOnTheCard() {
        setScreen(
            TasksUiState(
                loading = false,
                accountId = "account",
                lists = listOf(TasksListUi(id = "l1", title = "Pessoal", isDefault = true)),
            ),
        )

        composeRule.onAllNodesWithText(text = LISTS_LABEL).assertCountEquals(0)
    }

    @Test
    fun settingsActionInvokesTheCallback() {
        var opened = false
        setScreen(
            state = TasksUiState(loading = false, accountId = "account"),
            actions = TasksActions(onOpenSettings = { opened = true }),
        )

        composeRule.onNodeWithTag(testTag = SECTION_SETTINGS_ACTION_TAG).performClick()
        composeRule.waitForIdle()

        assertTrue(opened)
    }

    @Test
    fun refreshInvokesTheAction() {
        var refreshed = false
        setScreen(
            state = TasksUiState(loading = false, accountId = "account"),
            actions = TasksActions(onRefresh = { refreshed = true }),
        )

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).performClick()
        composeRule.waitForIdle()

        assertTrue(refreshed)
    }

    @Test
    fun disablesRefreshWhileARefreshIsRunning() {
        setScreen(TasksUiState(loading = false, accountId = "account", refreshing = true))

        composeRule.onNodeWithTag(testTag = SECTION_REFRESH_ACTION_TAG).assertIsNotEnabled()
    }

    @Test
    fun dueDateUsesADatePicker() {
        var changed: TaskEditorUi? = null
        setScreen(
            state = editorState(dueDateText = "2026-03-10"),
            actions = TasksActions(onEditorChange = { changed = it }),
        )

        composeRule.onNodeWithTag(testTag = TASKS_DUE_FIELD_TAG).performClick()
        composeRule.onNodeWithText(text = "15", substring = true).performClick()
        composeRule.onNodeWithText(text = CONFIRM).performClick()
        composeRule.waitForIdle()

        assertEquals("2026-03-15", changed?.dueDateText)
        assertEquals(false, changed?.invalidDueDate)
    }

    @Test
    fun clearsTheDueDate() {
        var changed: TaskEditorUi? = null
        setScreen(
            state = editorState(dueDateText = "2026-03-10"),
            actions = TasksActions(onEditorChange = { changed = it }),
        )

        composeRule.onNodeWithText(text = CLEAR).performClick()
        composeRule.waitForIdle()

        assertEquals("", changed?.dueDateText)
    }

    @Test
    fun rendersSubscribedTasks() {
        setScreen(
            TasksUiState(
                loading = false,
                accountId = "account",
                lists = listOf(TasksListUi(id = "l1", title = "Pessoal", isDefault = true)),
                selectedListId = "l1",
                tasks = listOf(TASK),
            ),
        )

        composeRule.onNodeWithText(text = TASK.title).assertExists()
    }

    @Test
    fun pendingTasksStayCalmWithoutSyncIcons() {
        setScreen(
            TasksUiState(
                loading = false,
                accountId = "account",
                lists = listOf(TasksListUi(id = "l1", title = "Pessoal", isDefault = true)),
                selectedListId = "l1",
                tasks = listOf(TASK.copy(pending = true)),
                pendingCount = 2,
            ),
        )

        composeRule.onNodeWithText(text = "2 alterações pendentes").assertExists()
        composeRule.onNodeWithText(text = "Pendente").assertExists()
        listOf("PENDING", "RETRYING", "CONFLICT", "FAILED").forEach { kind ->
            composeRule.onAllNodesWithTag(
                testTag = "$SYNC_STATE_ICON_TAG:$kind",
                useUnmergedTree = true,
            ).assertCountEquals(0)
        }
    }

    private fun editorState(dueDateText: String): TasksUiState = TasksUiState(
        loading = false,
        accountId = "account",
        lists = listOf(TasksListUi(id = "l1", title = "Pessoal", isDefault = true)),
        selectedListId = "l1",
        editor = TaskEditorUi(title = "Pagar contas", dueDateText = dueDateText),
    )

    private fun setScreen(
        state: TasksUiState,
        actions: TasksActions = TasksActions(),
    ) {
        composeRule.setContent {
            PDashTheme {
                TasksScreen(state = state, actions = actions)
            }
        }
    }

    private companion object {
        const val LISTS_LABEL = "Listas"
        const val CONFIRM = "OK"
        const val CLEAR = "Limpar"

        val TASK = TaskUi(
            id = "task-1",
            title = "Comprar pão",
            notes = null,
            dueLabel = null,
            completed = false,
            pending = false,
        )
    }
}
