package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** A Google Calendar the user opted into syncing for one account. */
@Entity(
    tableName = "selected_calendars",
    primaryKeys = ["accountId", "calendarId"],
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
data class SelectedCalendarEntity(
    val accountId: String,
    val calendarId: String,
    val summary: String,
)
