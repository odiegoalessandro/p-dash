package dev.personaldashboard.feature.settings

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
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
class WeatherSettingsSectionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsEachThresholdWithItsUnit() {
        setContent(defaultState())

        composeRule.onNodeWithText(text = LABEL_RAIN_THRESHOLD).assertExists()
        composeRule.onNodeWithText(text = LABEL_RAIN_WINDOW).assertExists()
        composeRule.onNodeWithText(text = LABEL_TEMP_LOW).assertExists()
        composeRule.onNodeWithText(text = LABEL_TEMP_HIGH).assertExists()
        composeRule.onNodeWithText(text = "70 %").assertExists()
        composeRule.onNodeWithText(text = "3 h").assertExists()
        composeRule.onNodeWithText(text = "10 °C").assertExists()
        composeRule.onNodeWithText(text = "35 °C").assertExists()
    }

    @Test
    fun reportsTheStepDirectionOfEachControl() {
        val steps = mutableListOf<String>()
        setContent(
            state = defaultState(),
            actions = WeatherSettingsActions(
                onRainThresholdStep = { steps += "rain:$it" },
                onRainWindowStep = { steps += "window:$it" },
                onTempLowStep = { steps += "low:$it" },
                onTempHighStep = { steps += "high:$it" },
            ),
        )

        composeRule.onNodeWithTag(testTag = RAIN_THRESHOLD_INCREASE_TAG).performClick()
        composeRule.onNodeWithTag(testTag = RAIN_WINDOW_DECREASE_TAG).performClick()
        composeRule.onNodeWithTag(testTag = TEMP_LOW_INCREASE_TAG).performClick()
        composeRule.onNodeWithTag(testTag = TEMP_HIGH_DECREASE_TAG).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("rain:1", "window:-1", "low:1", "high:-1"), steps)
    }

    @Test
    fun disablesIncreaseAtTheCeiling() {
        setContent(
            state = defaultState().copy(
                rainThreshold = 100,
                rainWindow = 24,
                tempLow = 50.0,
                tempHigh = 50.0,
            ),
        )

        composeRule.onNodeWithTag(testTag = RAIN_THRESHOLD_INCREASE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(testTag = RAIN_WINDOW_INCREASE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(testTag = TEMP_LOW_INCREASE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(testTag = TEMP_HIGH_INCREASE_TAG).assertIsNotEnabled()
    }

    @Test
    fun disablesDecreaseAtTheFloor() {
        setContent(
            state = defaultState().copy(
                rainThreshold = 0,
                rainWindow = 1,
                tempLow = -20.0,
                tempHigh = -20.0,
            ),
        )

        composeRule.onNodeWithTag(testTag = RAIN_THRESHOLD_DECREASE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(testTag = RAIN_WINDOW_DECREASE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(testTag = TEMP_LOW_DECREASE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(testTag = TEMP_HIGH_DECREASE_TAG).assertIsNotEnabled()
    }

    @Test
    fun keepsTheOppositeStepAvailableWithinTheRange() {
        setContent(defaultState())

        composeRule.onNodeWithTag(testTag = RAIN_THRESHOLD_INCREASE_TAG).assertIsEnabled()
        composeRule.onNodeWithTag(testTag = RAIN_THRESHOLD_DECREASE_TAG).assertIsEnabled()
        composeRule.onNodeWithTag(testTag = TEMP_HIGH_INCREASE_TAG).assertIsEnabled()
        composeRule.onNodeWithTag(testTag = TEMP_HIGH_DECREASE_TAG).assertIsEnabled()
    }

    private fun defaultState(): WeatherSettingsUiState = WeatherSettingsUiState(
        rainThreshold = 70,
        rainWindow = 3,
        tempLow = 10.0,
        tempHigh = 35.0,
    )

    private fun setContent(
        state: WeatherSettingsUiState,
        actions: WeatherSettingsActions = WeatherSettingsActions(),
    ) {
        composeRule.setContent {
            PDashTheme {
                WeatherSettingsContent(state = state, actions = actions)
            }
        }
    }

    private companion object {
        const val LABEL_RAIN_THRESHOLD = "Probabilidade de chuva"
        const val LABEL_RAIN_WINDOW = "Janela de chuva"
        const val LABEL_TEMP_LOW = "Temperatura mínima"
        const val LABEL_TEMP_HIGH = "Temperatura máxima"
    }
}
