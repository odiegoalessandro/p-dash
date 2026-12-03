package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.personaldashboard.core.database.entity.CalendarEventEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Every read and mutation is scoped to one account by construction. */
@Dao
interface CalendarEventDao {
    @Upsert
    suspend fun upsert(event: CalendarEventEntity)

    @Query("SELECT * FROM calendar_events WHERE accountId = :accountId AND id = :id")
    suspend fun getById(accountId: String, id: String): CalendarEventEntity?

    @Query(
        "SELECT * FROM calendar_events WHERE accountId = :accountId AND calendarId = :calendarId " +
            "AND isDeleted = 0 AND startAt >= :from AND startAt < :until ORDER BY startAt, id",
    )
    fun observeRange(
        accountId: String,
        calendarId: String,
        from: Instant,
        until: Instant,
    ): Flow<List<CalendarEventEntity>>

    /** Events with a local reminder whose start falls inside the window, across all calendars. */
    @Query(
        "SELECT * FROM calendar_events WHERE accountId = :accountId AND isDeleted = 0 " +
            "AND reminderMinutes IS NOT NULL AND startAt >= :from AND startAt < :until " +
            "ORDER BY startAt, id",
    )
    suspend fun upcomingReminders(
        accountId: String,
        from: Instant,
        until: Instant,
    ): List<CalendarEventEntity>

    @Query("DELETE FROM calendar_events WHERE accountId = :accountId AND id = :id")
    suspend fun deleteById(accountId: String, id: String)

    @Query("DELETE FROM calendar_events WHERE accountId = :accountId")
    suspend fun deleteByAccount(accountId: String)

    /** Records the remote identity returned by a successful create or update. */
    @Query(
        "UPDATE calendar_events SET remoteId = :remoteId, remoteVersion = :remoteVersion " +
            "WHERE accountId = :accountId AND id = :id",
    )
    suspend fun applyRemoteIdentity(
        accountId: String,
        id: String,
        remoteId: String,
        remoteVersion: String?,
    )

    @Query(
        "UPDATE calendar_events SET remoteVersion = :remoteVersion " +
            "WHERE accountId = :accountId AND id = :id",
    )
    suspend fun updateRemoteVersion(accountId: String, id: String, remoteVersion: String)

    /**
     * Drops the remote identity after the remote copy disappeared, so the next
     * synchronization recreates the event instead of updating a missing row.
     */
    @Query(
        "UPDATE calendar_events SET remoteId = NULL, remoteVersion = NULL " +
            "WHERE accountId = :accountId AND id = :id",
    )
    suspend fun clearRemoteIdentity(accountId: String, id: String)
}
