package dev.personaldashboard.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.designsystem.components.DateTimePickerField

internal const val CALENDAR_START_FIELD_TAG = "calendar_editor_start"
internal const val CALENDAR_END_FIELD_TAG = "calendar_editor_end"

/** Create/edit dialog. All edits are expressed as a copy of the current form state. */
@Composable
internal fun CalendarEditorDialog(editor: CalendarEditorState, actions: CalendarEditorActions) {
    AlertDialog(
        onDismissRequest = actions.onDismiss,
        title = {
            Text(
                text = stringResource(
                    id = if (editor.isEditing) {
                        R.string.calendar_edit_event
                    } else {
                        R.string.calendar_new_event
                    },
                ),
            )
        },
        text = { EditorForm(editor = editor, onChange = actions.onChange) },
        confirmButton = {
            TextButton(onClick = actions.onSave, enabled = !editor.isSaving) {
                Text(text = stringResource(id = R.string.calendar_save))
            }
        },
        dismissButton = { EditorDismissButtons(editor = editor, actions = actions) },
    )
}

@Composable
private fun EditorForm(
    editor: CalendarEditorState,
    onChange: ((CalendarEditorState) -> CalendarEditorState) -> Unit,
) {
    Column(
        modifier = Modifier
            .heightIn(max = 480.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
    ) {
        CalendarPicker(editor = editor, onChange = onChange)
        EditorField(
            value = editor.summary,
            labelRes = R.string.editor_summary,
            onChange = { value -> onChange { it.copy(summary = value) } },
        )
        EditorField(
            value = editor.description,
            labelRes = R.string.editor_description,
            onChange = { value -> onChange { it.copy(description = value) } },
        )
        DateTimePickerField(
            label = stringResource(id = R.string.editor_start),
            value = CalendarEditorMapper.parseDateTime(editor.start),
            onValueChange = { value ->
                onChange { it.copy(start = CalendarEditorMapper.formatDateTime(value)) }
            },
            tag = CALENDAR_START_FIELD_TAG,
        )
        DateTimePickerField(
            label = stringResource(id = R.string.editor_end),
            value = CalendarEditorMapper.parseDateTime(editor.end),
            onValueChange = { value ->
                onChange { it.copy(end = CalendarEditorMapper.formatDateTime(value)) }
            },
            tag = CALENDAR_END_FIELD_TAG,
        )
        EditorField(
            value = editor.timeZone,
            labelRes = R.string.editor_time_zone,
            onChange = { value -> onChange { it.copy(timeZone = value) } },
        )
        EditorField(
            value = editor.reminderMinutes,
            labelRes = R.string.editor_reminder,
            onChange = { value -> onChange { it.copy(reminderMinutes = value) } },
        )
        EditorError(editor.error)
    }
}

@Composable
private fun CalendarPicker(
    editor: CalendarEditorState,
    onChange: ((CalendarEditorState) -> CalendarEditorState) -> Unit,
) {
    if (editor.isEditing || editor.calendarOptions.isEmpty()) return
    Text(
        text = stringResource(id = R.string.editor_calendar),
        style = MaterialTheme.typography.labelMedium,
    )
    editor.calendarOptions.forEach { option ->
        FilterChip(
            selected = option.calendarId == editor.calendarId,
            onClick = { onChange { it.copy(calendarId = option.calendarId) } },
            label = { Text(text = option.summary) },
        )
    }
}

@Composable
private fun EditorError(error: CalendarEditorError?) {
    if (error == null) return
    Text(
        text = stringResource(id = error.messageRes()),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun EditorDismissButtons(editor: CalendarEditorState, actions: CalendarEditorActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
        if (editor.isEditing) {
            TextButton(onClick = actions.onDeleteEvent, enabled = !editor.isSaving) {
                Text(
                    text = stringResource(id = R.string.calendar_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        TextButton(onClick = actions.onDismiss) {
            Text(text = stringResource(id = R.string.calendar_cancel))
        }
    }
}

@Composable
private fun EditorField(value: String, labelRes: Int, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(text = stringResource(id = labelRes)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun CalendarEditorError.messageRes(): Int = when (this) {
    CalendarEditorError.SUMMARY_REQUIRED -> R.string.editor_error_summary
    CalendarEditorError.INVALID_DATE -> R.string.editor_error_date
    CalendarEditorError.INVALID_RANGE -> R.string.editor_error_range
    CalendarEditorError.INVALID_REMINDER -> R.string.editor_error_reminder
    CalendarEditorError.INVALID_TIME_ZONE -> R.string.editor_error_time_zone
    CalendarEditorError.SAVE_FAILED -> R.string.editor_error_save
}
