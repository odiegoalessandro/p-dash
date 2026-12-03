package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** A Google Tasks list the user opted into syncing for one account. */
@Entity(
    tableName = "selected_task_lists",
    primaryKeys = ["accountId", "taskListId"],
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["accountId"])],
)
data class SelectedTaskListEntity(
    val accountId: String,
    val taskListId: String,
    val title: String,
)
