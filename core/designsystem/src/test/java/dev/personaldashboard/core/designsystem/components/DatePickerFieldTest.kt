package dev.personaldashboard.core.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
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
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatePickerFieldTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dateFieldShowsTheFormattedValue() {
        setDateField(initial = LocalDate.of(2026, 3, 10))

        composeRule.onNodeWithText(text = "10/03/2026").assertIsDisplayed()
    }

    @Test
    fun dateFieldWritesThePickedDayIntoTheValue() {
        var selected = LocalDate.of(2026, 3, 10)
        setDateField(initial = selected, onValueChange = { selected = it })

        composeRule.onNodeWithTag(testTag = DATE_TAG).performClick()
        composeRule.onNodeWithText(text = "15", substring = true).performClick()
        composeRule.onNodeWithText(text = CONFIRM).performClick()
        composeRule.waitForIdle()

        assertEquals(LocalDate.of(2026, 3, 15), selected)
    }

    @Test
    fun dateTimeFieldCombinesTheDateAndTimePickers() {
        var selected = LocalDateTime.of(2026, 3, 10, 9, 30)
        setDateTimeField(initial = selected, onValueChange = { selected = it })

        composeRule.onNodeWithTag(testTag = DATE_TIME_TAG).performClick()
        composeRule.onNodeWithText(text = "15", substring = true).performClick()
        composeRule.onNodeWithText(text = CONFIRM).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(text = TIME_TITLE).assertIsDisplayed()
        composeRule.onNodeWithText(text = CONFIRM).performClick()
        composeRule.waitForIdle()

        assertEquals(LocalDateTime.of(2026, 3, 15, 9, 30), selected)
    }

    @Test
    fun dismissingTheDatePickerLeavesTheValueUntouched() {
        var selected = LocalDate.of(2026, 3, 10)
        setDateField(initial = selected, onValueChange = { selected = it })

        composeRule.onNodeWithTag(testTag = DATE_TAG).performClick()
        composeRule.onNodeWithText(text = CANCEL).performClick()
        composeRule.waitForIdle()

        assertEquals(LocalDate.of(2026, 3, 10), selected)
    }

    private fun setDateField(initial: LocalDate, onValueChange: (LocalDate) -> Unit = {}) {
        composeRule.setContent {
            var value by remember { mutableStateOf(initial) }
            PDashTheme {
                DatePickerField(
                    label = LABEL,
                    value = value,
                    onValueChange = { picked ->
                        value = picked
                        onValueChange(picked)
                    },
                    tag = DATE_TAG,
                )
            }
        }
    }

    private fun setDateTimeField(initial: LocalDateTime, onValueChange: (LocalDateTime) -> Unit = {}) {
        composeRule.setContent {
            var value by remember { mutableStateOf(initial) }
            PDashTheme {
                DateTimePickerField(
                    label = LABEL,
                    value = value,
                    onValueChange = { picked ->
                        value = picked
                        onValueChange(picked)
                    },
                    tag = DATE_TIME_TAG,
                )
            }
        }
    }

    private companion object {
        const val LABEL = "Data"
        const val CONFIRM = "OK"
        const val CANCEL = "Cancelar"
        const val TIME_TITLE = "Horário"
        const val DATE_TAG = "date_field"
        const val DATE_TIME_TAG = "date_time_field"
    }
}
