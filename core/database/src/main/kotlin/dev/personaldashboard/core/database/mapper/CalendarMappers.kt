package dev.personaldashboard.core.database.mapper

import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.database.entity.SelectedCalendarEntity
import dev.personaldashboard.core.database.entity.SelectedTaskListEntity
import dev.personaldashboard.core.model.CalendarEvent
import dev.personaldashboard.core.model.SelectedCalendar
import dev.personaldashboard.core.model.SelectedTaskList

fun CalendarEventEntity.toDomain(): CalendarEvent = CalendarEvent(
    id = id,
    accountId = accountId,
    calendarId = calendarId,
    summary = summary,
    startAt = startAt,
    endAt = endAt,
    timeZone = timeZone,
    description = description,
    reminderMinutes = reminderMinutes,
    updatedAt = updatedAt,
    remoteId = remoteId,
    remoteVersion = remoteVersion,
    isDeleted = isDeleted,
)

fun CalendarEvent.toEntity(): CalendarEventEntity = CalendarEventEntity(
    id = id,
    accountId = accountId,
    calendarId = calendarId,
    summary = summary,
    startAt = startAt,
    endAt = endAt,
    timeZone = timeZone,
    description = description,
    reminderMinutes = reminderMinutes,
    updatedAt = updatedAt,
    remoteId = remoteId,
    remoteVersion = remoteVersion,
    isDeleted = isDeleted,
)

fun SelectedTaskListEntity.toDomain(): SelectedTaskList = SelectedTaskList(
    accountId = accountId,
    taskListId = taskListId,
    title = title,
)

fun SelectedTaskList.toEntity(): SelectedTaskListEntity = SelectedTaskListEntity(
    accountId = accountId,
    taskListId = taskListId,
    title = title,
)

fun SelectedCalendarEntity.toDomain(): SelectedCalendar = SelectedCalendar(
    accountId = accountId,
    calendarId = calendarId,
    summary = summary,
)

fun SelectedCalendar.toEntity(): SelectedCalendarEntity = SelectedCalendarEntity(
    accountId = accountId,
    calendarId = calendarId,
    summary = summary,
)
