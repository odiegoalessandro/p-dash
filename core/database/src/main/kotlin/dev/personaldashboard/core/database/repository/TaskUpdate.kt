package dev.personaldashboard.core.database.repository

import java.time.LocalDate

/**
 * Full replacement of the user-editable task fields. A null optional value
 * clears the stored value rather than leaving it unchanged.
 */
data class TaskUpdate(
    val title: String,
    val notes: String? = null,
    val dueDate: LocalDate? = null,
)
