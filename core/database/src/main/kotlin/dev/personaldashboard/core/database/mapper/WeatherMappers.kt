package dev.personaldashboard.core.database.mapper

import dev.personaldashboard.core.database.entity.WeatherAlertEventEntity
import dev.personaldashboard.core.database.entity.WeatherDailyEntity
import dev.personaldashboard.core.database.entity.WeatherHourlyEntity
import dev.personaldashboard.core.database.entity.WeatherLocationEntity
import dev.personaldashboard.core.database.entity.WeatherSnapshotEntity
import dev.personaldashboard.core.model.WeatherAlertEvent
import dev.personaldashboard.core.model.WeatherDaily
import dev.personaldashboard.core.model.WeatherHourly
import dev.personaldashboard.core.model.WeatherLocation
import dev.personaldashboard.core.model.WeatherSnapshot

fun WeatherLocationEntity.toDomain(): WeatherLocation = WeatherLocation(
    id = id,
    name = name,
    latitude = latitude,
    longitude = longitude,
    timezone = timezone,
    enabled = enabled,
    sortOrder = sortOrder,
)

fun WeatherLocation.toEntity(): WeatherLocationEntity = WeatherLocationEntity(
    id = id,
    name = name,
    latitude = latitude,
    longitude = longitude,
    timezone = timezone,
    enabled = enabled,
    sortOrder = sortOrder,
)

fun WeatherSnapshotEntity.toDomain(): WeatherSnapshot = WeatherSnapshot(
    locationId = locationId,
    fetchedAt = fetchedAt,
    timezone = timezone,
    utcOffsetSeconds = utcOffsetSeconds,
    currentTempC = currentTempC,
    currentWeatherCode = currentWeatherCode,
    currentPrecipMm = currentPrecipMm,
    todayMinC = todayMinC,
    todayMaxC = todayMaxC,
    todayWeatherCode = todayWeatherCode,
    validUntil = validUntil,
    attribution = attribution,
)

fun WeatherSnapshot.toEntity(): WeatherSnapshotEntity = WeatherSnapshotEntity(
    locationId = locationId,
    fetchedAt = fetchedAt,
    timezone = timezone,
    utcOffsetSeconds = utcOffsetSeconds,
    currentTempC = currentTempC,
    currentWeatherCode = currentWeatherCode,
    currentPrecipMm = currentPrecipMm,
    todayMinC = todayMinC,
    todayMaxC = todayMaxC,
    todayWeatherCode = todayWeatherCode,
    validUntil = validUntil,
    attribution = attribution,
)

fun WeatherHourlyEntity.toDomain(): WeatherHourly = WeatherHourly(
    locationId = locationId,
    validAt = validAt,
    temperatureC = temperatureC,
    precipitationProbabilityPct = precipitationProbabilityPct,
    weatherCode = weatherCode,
    precipitationMm = precipitationMm,
)

fun WeatherHourly.toEntity(): WeatherHourlyEntity = WeatherHourlyEntity(
    locationId = locationId,
    validAt = validAt,
    temperatureC = temperatureC,
    precipitationProbabilityPct = precipitationProbabilityPct,
    weatherCode = weatherCode,
    precipitationMm = precipitationMm,
)

fun WeatherDailyEntity.toDomain(): WeatherDaily = WeatherDaily(
    locationId = locationId,
    date = date,
    weatherCode = weatherCode,
    tempMaxC = tempMaxC,
    tempMinC = tempMinC,
    precipProbMaxPct = precipProbMaxPct,
)

fun WeatherDaily.toEntity(): WeatherDailyEntity = WeatherDailyEntity(
    locationId = locationId,
    date = date,
    weatherCode = weatherCode,
    tempMaxC = tempMaxC,
    tempMinC = tempMinC,
    precipProbMaxPct = precipProbMaxPct,
)

fun WeatherAlertEventEntity.toDomain(): WeatherAlertEvent = WeatherAlertEvent(
    dedupKey = dedupKey,
    locationId = locationId,
    alertType = alertType,
    eventBucket = eventBucket,
    forecastFetchedAt = forecastFetchedAt,
    notifiedAt = notifiedAt,
    notificationId = notificationId,
)

fun WeatherAlertEvent.toEntity(): WeatherAlertEventEntity = WeatherAlertEventEntity(
    dedupKey = dedupKey,
    locationId = locationId,
    alertType = alertType,
    eventBucket = eventBucket,
    forecastFetchedAt = forecastFetchedAt,
    notifiedAt = notifiedAt,
    notificationId = notificationId,
)
