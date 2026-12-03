package dev.personaldashboard.core.database

import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.database.entity.NewsItemEntity
import dev.personaldashboard.core.database.entity.NewsSourceEntity
import dev.personaldashboard.core.database.entity.SelectedCalendarEntity
import dev.personaldashboard.core.database.entity.SelectedTaskListEntity
import dev.personaldashboard.core.database.entity.WeatherAlertEventEntity
import dev.personaldashboard.core.database.entity.WeatherDailyEntity
import dev.personaldashboard.core.database.entity.WeatherHourlyEntity
import dev.personaldashboard.core.database.entity.WeatherLocationEntity
import dev.personaldashboard.core.database.entity.WeatherSnapshotEntity
import dev.personaldashboard.core.database.entity.YouTubeChannelEntity
import dev.personaldashboard.core.database.entity.YouTubeVideoEntity
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsFeedFormat
import dev.personaldashboard.core.model.WeatherAlertType
import java.time.Instant
import java.time.LocalDate

internal fun weatherLocationEntity(
    id: String = "sorocaba",
    name: String = "Sorocaba",
    sortOrder: Int = 0,
    enabled: Boolean = true,
): WeatherLocationEntity = WeatherLocationEntity(
    id = id,
    name = name,
    latitude = -23.5015,
    longitude = -47.4526,
    timezone = "America/Sao_Paulo",
    enabled = enabled,
    sortOrder = sortOrder,
)

internal fun weatherSnapshotEntity(
    locationId: String = "sorocaba",
    fetchedAt: Instant = NOW,
    currentTempC: Double? = 24.5,
): WeatherSnapshotEntity = WeatherSnapshotEntity(
    locationId = locationId,
    fetchedAt = fetchedAt,
    timezone = "America/Sao_Paulo",
    utcOffsetSeconds = -10800,
    currentTempC = currentTempC,
    currentWeatherCode = 2,
    currentPrecipMm = 0.0,
    todayMinC = 18.0,
    todayMaxC = 27.0,
    todayWeatherCode = 3,
    validUntil = Instant.parse("2026-01-02T04:04:05Z"),
    attribution = "Open-Meteo",
)

internal fun weatherHourlyEntity(
    locationId: String = "sorocaba",
    validAt: Instant = NOW,
    temperatureC: Double? = 24.0,
): WeatherHourlyEntity = WeatherHourlyEntity(
    locationId = locationId,
    validAt = validAt,
    temperatureC = temperatureC,
    precipitationProbabilityPct = 10,
    weatherCode = 2,
    precipitationMm = 0.0,
)

internal fun weatherDailyEntity(
    locationId: String = "sorocaba",
    date: LocalDate = LocalDate.of(2026, 1, 2),
): WeatherDailyEntity = WeatherDailyEntity(
    locationId = locationId,
    date = date,
    weatherCode = 3,
    tempMaxC = 27.0,
    tempMinC = 18.0,
    precipProbMaxPct = 40,
)

internal fun weatherAlertEventEntity(
    dedupKey: String = "RAIN|sorocaba|2026-01-02T12",
    locationId: String = "sorocaba",
    alertType: WeatherAlertType = WeatherAlertType.RAIN,
    eventBucket: String = "2026-01-02T12",
    forecastFetchedAt: Instant = NOW,
): WeatherAlertEventEntity = WeatherAlertEventEntity(
    dedupKey = dedupKey,
    locationId = locationId,
    alertType = alertType,
    eventBucket = eventBucket,
    forecastFetchedAt = forecastFetchedAt,
    notifiedAt = null,
    notificationId = null,
)

internal fun newsSourceEntity(
    id: String = "source-1",
    category: NewsCategory = NewsCategory.TECHNOLOGY,
    enabled: Boolean = true,
): NewsSourceEntity = NewsSourceEntity(
    id = id,
    name = "Example Feed",
    url = "https://example.com/feed.xml",
    category = category,
    format = NewsFeedFormat.RSS,
    enabled = enabled,
    lastFetchedAt = null,
    lastError = null,
)

internal fun newsItemEntity(
    id: String = "news-1",
    sourceId: String = "source-1",
    category: NewsCategory = NewsCategory.TECHNOLOGY,
    publishedAt: Instant? = NOW,
    fetchedAt: Instant = NOW,
): NewsItemEntity = NewsItemEntity(
    id = id,
    sourceId = sourceId,
    category = category,
    title = "Headline $id",
    summary = "Summary",
    link = "https://example.com/$id",
    publishedAt = publishedAt,
    fetchedAt = fetchedAt,
)

internal fun youTubeChannelEntity(
    accountId: String = "account-1",
    channelId: String = "channel-1",
    title: String = "Channel One",
): YouTubeChannelEntity = YouTubeChannelEntity(
    accountId = accountId,
    channelId = channelId,
    title = title,
    uploadsPlaylistId = "uploads-$channelId",
    fetchedAt = NOW,
)

internal fun youTubeVideoEntity(
    accountId: String = "account-1",
    videoId: String = "video-1",
    channelId: String = "channel-1",
    publishedAt: Instant = NOW,
    fetchedAt: Instant = NOW,
): YouTubeVideoEntity = YouTubeVideoEntity(
    accountId = accountId,
    videoId = videoId,
    channelId = channelId,
    channelTitle = "Channel One",
    title = "Video $videoId",
    publishedAt = publishedAt,
    fetchedAt = fetchedAt,
    thumbnailUrl = null,
)

internal fun selectedTaskListEntity(
    accountId: String = "account-1",
    taskListId: String = "list-1",
    title: String = "Inbox",
): SelectedTaskListEntity = SelectedTaskListEntity(
    accountId = accountId,
    taskListId = taskListId,
    title = title,
)

internal fun selectedCalendarEntity(
    accountId: String = "account-1",
    calendarId: String = "calendar-1",
    summary: String = "Personal",
): SelectedCalendarEntity = SelectedCalendarEntity(
    accountId = accountId,
    calendarId = calendarId,
    summary = summary,
)

internal fun calendarEventEntity(
    id: String = "event-1",
    accountId: String = "account-1",
    calendarId: String = "calendar-1",
    startAt: Instant = NOW,
    isDeleted: Boolean = false,
): CalendarEventEntity = CalendarEventEntity(
    id = id,
    accountId = accountId,
    calendarId = calendarId,
    summary = "Dentist",
    startAt = startAt,
    endAt = startAt.plusSeconds(3_600),
    timeZone = "America/Sao_Paulo",
    description = null,
    reminderMinutes = 30,
    updatedAt = NOW,
    remoteId = null,
    remoteVersion = null,
    isDeleted = isDeleted,
)
