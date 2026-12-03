package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.personaldashboard.core.database.entity.SelectedCalendarEntity
import dev.personaldashboard.core.database.entity.SelectedTaskListEntity
import kotlinx.coroutines.flow.Flow

/** The task lists and calendars a user opted into, always scoped to one account. */
@Dao
interface IntegrationSelectionDao {
    @Upsert
    suspend fun upsertTaskList(selection: SelectedTaskListEntity)

    @Query("DELETE FROM selected_task_lists WHERE accountId = :accountId AND taskListId = :taskListId")
    suspend fun deleteTaskList(accountId: String, taskListId: String)

    @Query("SELECT * FROM selected_task_lists WHERE accountId = :accountId ORDER BY title, taskListId")
    fun observeTaskLists(accountId: String): Flow<List<SelectedTaskListEntity>>

    @Query("SELECT * FROM selected_task_lists WHERE accountId = :accountId ORDER BY title, taskListId")
    suspend fun getTaskLists(accountId: String): List<SelectedTaskListEntity>

    @Upsert
    suspend fun upsertCalendar(selection: SelectedCalendarEntity)

    @Query("DELETE FROM selected_calendars WHERE accountId = :accountId AND calendarId = :calendarId")
    suspend fun deleteCalendar(accountId: String, calendarId: String)

    @Query("SELECT * FROM selected_calendars WHERE accountId = :accountId ORDER BY summary, calendarId")
    fun observeCalendars(accountId: String): Flow<List<SelectedCalendarEntity>>

    @Query("SELECT * FROM selected_calendars WHERE accountId = :accountId ORDER BY summary, calendarId")
    suspend fun getCalendars(accountId: String): List<SelectedCalendarEntity>
}
