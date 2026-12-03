package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(
    tableName = "task_lists",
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
data class TaskListEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val title: String,
    val updatedAt: Instant,
    val remoteId: String?,
    val remoteVersion: String?,
    val isDeleted: Boolean,
)
