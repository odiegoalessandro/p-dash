package dev.personaldashboard.feature.settings

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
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
class ManualRefreshSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersEveryRefreshAction() {
        setContent(hasAccount = true)

        composeRule.onNodeWithText(text = WEATHER).assertExists()
        composeRule.onNodeWithText(text = NEWS).assertExists()
        composeRule.onNodeWithText(text = TASKS).assertExists()
        composeRule.onNodeWithText(text = CALENDAR).assertExists()
        composeRule.onNodeWithText(text = YOUTUBE).assertExists()
        composeRule.onNodeWithText(text = ALL).assertExists()
    }

    @Test
    fun eachActionInvokesItsCallback() {
        val invoked = mutableListOf<String>()
        setContent(hasAccount = true, actions = recordingActions(invoked))

        composeRule.onNodeWithText(text = WEATHER).performClick()
        composeRule.onNodeWithText(text = NEWS).performClick()
        composeRule.onNodeWithText(text = TASKS).performClick()
        composeRule.onNodeWithText(text = CALENDAR).performClick()
        composeRule.onNodeWithText(text = YOUTUBE).performClick()
        composeRule.onNodeWithText(text = ALL).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(WEATHER, NEWS, TASKS, CALENDAR, YOUTUBE, ALL), invoked)
    }

    @Test
    fun disablesAccountScopedActionsWithoutAnAccount() {
        setContent(hasAccount = false)

        composeRule.onNodeWithText(text = TASKS).assertIsNotEnabled()
        composeRule.onNodeWithText(text = CALENDAR).assertIsNotEnabled()
        composeRule.onNodeWithText(text = YOUTUBE).assertIsNotEnabled()
        composeRule.onNodeWithText(text = WEATHER).assertIsEnabled()
        composeRule.onNodeWithText(text = NEWS).assertIsEnabled()
    }

    @Test
    fun explainsWhyIntegrationsNeedAnAccount() {
        setContent(hasAccount = false)

        composeRule.onNodeWithText(text = REQUIRES_ACCOUNT).assertExists()
    }

    @Test
    fun hidesTheAccountNoticeWithAnAccount() {
        setContent(hasAccount = true)

        composeRule.onNodeWithText(text = REQUIRES_ACCOUNT).assertDoesNotExist()
    }

    private fun recordingActions(invoked: MutableList<String>): ManualRefreshActions =
        ManualRefreshActions(
            onRefreshWeather = { invoked += WEATHER },
            onRefreshNews = { invoked += NEWS },
            onRefreshTasks = { invoked += TASKS },
            onRefreshCalendar = { invoked += CALENDAR },
            onRefreshYouTube = { invoked += YOUTUBE },
            onRefreshAll = { invoked += ALL },
        )

    private fun setContent(
        hasAccount: Boolean,
        actions: ManualRefreshActions = ManualRefreshActions(
            onRefreshWeather = {},
            onRefreshNews = {},
            onRefreshTasks = {},
            onRefreshCalendar = {},
            onRefreshYouTube = {},
            onRefreshAll = {},
        ),
    ) {
        composeRule.setContent {
            PDashTheme {
                ManualRefreshContent(hasAccount = hasAccount, actions = actions)
            }
        }
    }

    private companion object {
        const val WEATHER = "Atualizar clima"
        const val NEWS = "Atualizar notícias"
        const val TASKS = "Atualizar tarefas"
        const val CALENDAR = "Atualizar agenda"
        const val YOUTUBE = "Atualizar YouTube"
        const val ALL = "Atualizar tudo"
        const val REQUIRES_ACCOUNT =
            "Conecte uma conta Google para atualizar tarefas, agenda e YouTube."
    }
}
