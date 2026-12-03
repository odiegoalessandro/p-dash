package dev.personaldashboard.feature.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.personaldashboard.core.common.preferences.ThemeMode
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
class SettingsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun groupsStartCollapsed() {
        setScreen()

        composeRule.onNodeWithText(text = ACCOUNT).assertIsDisplayed()
        composeRule.onNodeWithText(text = INTEGRATIONS).assertIsDisplayed()
        composeRule.onNodeWithText(text = APPEARANCE).assertIsDisplayed()
        composeRule.onNodeWithText(text = NOTIFICATIONS).assertIsDisplayed()
        composeRule.onNodeWithText(text = ACCOUNT_STUB).assertDoesNotExist()
        composeRule.onNodeWithText(text = INTEGRATIONS_STUB).assertDoesNotExist()
        composeRule.onNodeWithText(text = NOTIFICATIONS_STUB).assertDoesNotExist()
        composeRule.onAllNodesWithContentDescription(label = EXPAND_GROUP).assertCountEquals(4)
    }

    @Test
    fun expandingOneGroupRevealsOnlyItsContent() {
        setScreen()

        composeRule.onNodeWithText(text = ACCOUNT).performClick()

        composeRule.onNodeWithText(text = ACCOUNT_STUB).assertIsDisplayed()
        composeRule.onNodeWithText(text = INTEGRATIONS_STUB).assertDoesNotExist()
        composeRule.onNodeWithText(text = NOTIFICATIONS_STUB).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(label = COLLAPSE_GROUP).assertExists()
    }

    @Test
    fun tappingAnExpandedGroupCollapsesItAgain() {
        setScreen()

        composeRule.onNodeWithText(text = INTEGRATIONS).performClick()
        composeRule.onNodeWithText(text = INTEGRATIONS_STUB).assertIsDisplayed()

        composeRule.onNodeWithText(text = INTEGRATIONS).performClick()
        composeRule.onNodeWithText(text = INTEGRATIONS_STUB).assertDoesNotExist()
    }

    @Test
    fun appearanceGroupShowsThemeChoicesAndForwardsTheSelection() {
        val selected = mutableListOf<ThemeMode>()
        setScreen(actions = noopActions(onSetTheme = { mode -> selected += mode }))

        composeRule.onNodeWithText(text = APPEARANCE).performClick()
        composeRule.onNodeWithText(text = LIGHT_THEME).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(ThemeMode.LIGHT), selected)
    }

    @Test
    fun closeIconInvokesCallback() {
        var closed = false
        setScreen(onClose = { closed = true })

        composeRule.onNodeWithContentDescription(label = CLOSE).performClick()

        assertTrue(closed)
    }

    @Test
    fun appearanceGroupDoesNotRepeatItsTitle() {
        setScreen()

        composeRule.onNodeWithText(text = APPEARANCE).performClick()

        composeRule.onAllNodesWithText(text = APPEARANCE).assertCountEquals(1)
    }

    @Test
    fun notificationsGroupDoesNotRepeatItsTitle() {
        setScreen(
            notifications = {
                NotificationsSection(
                    state = SettingsUiState(),
                    actions = NotificationActions(
                        onPermissionResult = { _, _ -> },
                        onRefreshPermission = {},
                        onOpenNotificationSettings = {},
                    ),
                )
            },
        )

        composeRule.onNodeWithText(text = NOTIFICATIONS).performClick()

        composeRule.onAllNodesWithText(text = NOTIFICATIONS).assertCountEquals(1)
    }

    private fun setScreen(
        state: SettingsUiState = SettingsUiState(),
        actions: SettingsActions = noopActions(),
        onClose: () -> Unit = {},
        notifications: @Composable ColumnScope.() -> Unit = { Text(text = NOTIFICATIONS_STUB) },
    ) {
        composeRule.setContent {
            PDashTheme {
                SettingsScreen(
                    state = state,
                    actions = actions,
                    onClose = onClose,
                    sections = SettingsSections(
                        account = { Text(text = ACCOUNT_STUB) },
                        integrations = { Text(text = INTEGRATIONS_STUB) },
                        notifications = notifications,
                    ),
                )
            }
        }
    }

    private fun noopActions(onSetTheme: (ThemeMode) -> Unit = {}) = SettingsActions(
        onSetTheme = onSetTheme,
        onToggleSection = {},
        onMoveSectionUp = {},
        onMoveSectionDown = {},
    )

    private companion object {
        const val ACCOUNT = "Conta"
        const val INTEGRATIONS = "Integrações"
        const val APPEARANCE = "Aparência"
        const val NOTIFICATIONS = "Notificações"
        const val ACCOUNT_STUB = "conta-stub"
        const val INTEGRATIONS_STUB = "integracoes-stub"
        const val NOTIFICATIONS_STUB = "notificacoes-stub"
        const val EXPAND_GROUP = "Expandir grupo"
        const val COLLAPSE_GROUP = "Recolher grupo"
        const val LIGHT_THEME = "Claro"
        const val CLOSE = "Fechar"
    }
}
