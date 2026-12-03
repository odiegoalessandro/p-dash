@file:OptIn(ExperimentalMaterial3Api::class)

package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.personaldashboard.core.designsystem.R
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
private const val DEFAULT_HOUR = 9
private val DEFAULT_TIME = LocalTime.of(DEFAULT_HOUR, 0)

/** A read-only field that opens a Material date picker and writes the chosen day back. */
@Composable
fun DatePickerField(
    label: String,
    value: LocalDate?,
    onValueChange: (LocalDate) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }
    PickerField(
        label = label,
        text = value?.format(DATE_FORMATTER).orEmpty(),
        tag = tag,
        onClick = { showPicker = true },
        modifier = modifier,
    )
    if (showPicker) {
        DateDialog(
            initialDate = value,
            onConfirm = { date ->
                onValueChange(date)
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}

/**
 * A read-only field that opens the date picker and then the time picker, so the
 * user can pick a full wall-clock instant without typing a format string.
 */
@Composable
fun DateTimePickerField(
    label: String,
    value: LocalDateTime?,
    onValueChange: (LocalDateTime) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    var stage by remember { mutableStateOf(PickerStage.NONE) }
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }
    PickerField(
        label = label,
        text = value?.format(DATE_TIME_FORMATTER).orEmpty(),
        tag = tag,
        onClick = {
            pickedDate = null
            stage = PickerStage.DATE
        },
        modifier = modifier,
    )
    when (stage) {
        PickerStage.DATE -> DateDialog(
            initialDate = value?.toLocalDate(),
            onConfirm = { date ->
                pickedDate = date
                stage = PickerStage.TIME
            },
            onDismiss = { stage = PickerStage.NONE },
        )
        PickerStage.TIME -> TimeDialog(
            initialTime = value?.toLocalTime() ?: DEFAULT_TIME,
            onConfirm = { time ->
                pickedDate?.let { date -> onValueChange(date.atTime(time)) }
                stage = PickerStage.NONE
            },
            onDismiss = { stage = PickerStage.NONE },
        )
        PickerStage.NONE -> Unit
    }
}

private enum class PickerStage { NONE, DATE, TIME }

@Composable
private fun PickerField(
    label: String,
    text: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            label = { Text(text = label) },
            trailingIcon = { Icon(imageVector = Icons.Filled.DateRange, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .testTag(tag)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
        )
    }
}

@Composable
private fun DateDialog(initialDate: LocalDate?, onConfirm: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initialDate ?: LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis == null) {
                        onDismiss()
                    } else {
                        onConfirm(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
            ) {
                Text(text = stringResource(R.string.picker_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.picker_cancel))
            }
        },
    ) {
        DatePicker(state = state)
    }
}

@Composable
private fun TimeDialog(initialTime: LocalTime, onConfirm: (LocalTime) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.picker_time_title)) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text(text = stringResource(R.string.picker_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.picker_cancel))
            }
        },
    )
}
