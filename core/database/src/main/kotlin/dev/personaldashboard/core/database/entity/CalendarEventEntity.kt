package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

/**
 * The local mirror of a Google Calendar event. A null [remoteId] means the
 * event has never been pushed; [remoteVersion] carries the ETag used for
 * optimistic concurrency. Deleted rows are tombstoned until the outbox drains.
 */
@Entity(
    tableName = "calendar_events",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["accountId", "calendarId", "startAt"]),
    ],
)
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val calendarId: String,
    val summary: String,
    val startAt: Instant,
    val endAt: Instant,
    val timeZone: String,
    val description: String?,
    val reminderMinutes: Int?,
    val updatedAt: Instant,
    val remoteId: String?,
    val remoteVersion: String?,
    val isDeleted: Boolean,
)
