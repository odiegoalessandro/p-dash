package dev.personaldashboard

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import dev.personaldashboard.core.designsystem.R as DesignSystemR
import dev.personaldashboard.feature.dashboard.R as DashboardR
import org.junit.Rule
import org.junit.Test

/**
 * Instrumented tests for the floating dashboard shell (R3.02): it renders every
 * section, closes on back, and closes from its explicit action.
 */
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun displaysEveryDashboardSection() {
        val activity = composeRule.activity
        listOf(
            DashboardR.string.section_weather,
            DashboardR.string.section_news,
            DashboardR.string.section_youtube,
            DashboardR.string.section_tasks,
            DashboardR.string.section_calendar,
        ).forEach { titleRes ->
            composeRule
                .onNodeWithText(activity.getString(titleRes))
                .performScrollTo()
                .assertIsDisplayed()
        }
    }

    @Test
    fun curatedSectionsStartExpandedAndCollapseOnDemand() {
        val activity = composeRule.activity
        val collapseLabel = activity.getString(DesignSystemR.string.section_host_collapse)
        val expandLabel = activity.getString(DesignSystemR.string.section_host_expand)

        // Curated first launch (D6): Weather and Calendar start expanded, while
        // News, YouTube and Tasks open collapsed to keep the dashboard short.
        composeRule.onAllNodesWithContentDescription(collapseLabel).assertCountEquals(2)
        composeRule.onAllNodesWithContentDescription(expandLabel).assertCountEquals(3)
        composeRule.onAllNodesWithContentDescription(collapseLabel)[0].performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithContentDescription(expandLabel).fetchSemanticsNodes().size == 4
        }
        composeRule.onAllNodesWithContentDescription(collapseLabel).assertCountEquals(1)
        composeRule.onAllNodesWithContentDescription(expandLabel).assertCountEquals(4)
    }

    @Test
    fun backFinishesTheDashboard() {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activityRule.scenario.state == Lifecycle.State.DESTROYED
        }
    }

    @Test
    fun closeActionFinishesTheDashboard() {
        val closeLabel = composeRule.activity.getString(DashboardR.string.dashboard_close)
        composeRule.onNodeWithContentDescription(closeLabel).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.activityRule.scenario.state == Lifecycle.State.DESTROYED
        }
    }
}
