package dev.personaldashboard.core.weather.alerts

import dev.personaldashboard.core.database.dao.WeatherAlertDao
import dev.personaldashboard.core.database.mapper.toEntity
import dev.personaldashboard.core.model.WeatherAlertEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val ALERT_RETENTION_DAYS = 7L
private const val ALERT_EVENT_BUFFER = 16

/**
 * Persists evaluated alerts behind the database's unique
 * `(locationId, alertType, eventBucket)` index. Only events whose insert
 * returns a positive row id are considered new, so 30-minute refreshes stay
 * idempotent. Newly recorded events are emitted on [recordedEvents] for the
 * notification layer to consume; this class never posts a notification.
 */
@Singleton
class WeatherAlertRecorder @Inject constructor(
    private val weatherAlertDao: WeatherAlertDao,
) {
    private val mutableRecordedEvents = MutableSharedFlow<WeatherAlertEvent>(extraBufferCapacity = ALERT_EVENT_BUFFER)

    val recordedEvents: SharedFlow<WeatherAlertEvent> = mutableRecordedEvents.asSharedFlow()

    suspend fun record(events: List<WeatherAlertEvent>, now: Instant): List<WeatherAlertEvent> {
        val inserted = events.filter { weatherAlertDao.insertIfNew(it.toEntity()) > 0 }
        inserted.forEach { mutableRecordedEvents.tryEmit(it) }
        weatherAlertDao.deleteFetchedBefore(now.minus(ALERT_RETENTION_DAYS, ChronoUnit.DAYS))
        return inserted
    }
}
