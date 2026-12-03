package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.personaldashboard.core.model.TaskStatus
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TaskListEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskListId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["taskListId"]),
        Index(value = ["accountId", "taskListId", "position"]),
    ],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val taskListId: String,
    val title: String,
    val updatedAt: Instant,
    val notes: String?,
    val dueDate: LocalDate?,
    val status: TaskStatus,
    val position: Long,
    val remoteId: String?,
    val remoteVersion: String?,
    val isDeleted: Boolean,
)
