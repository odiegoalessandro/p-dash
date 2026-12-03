package dev.personaldashboard.core.notifications

import android.app.PendingIntent
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import dev.personaldashboard.core.database.dao.CalendarEventDao
import dev.personaldashboard.core.database.dao.WeatherAlertDao
import dev.personaldashboard.core.database.entity.CalendarEventEntity
import dev.personaldashboard.core.database.entity.WeatherAlertEventEntity
import dev.personaldashboard.core.model.WeatherAlertType
import dev.personaldashboard.core.notifications.permission.NotificationPermissionStore
import dev.personaldashboard.core.notifications.reminder.AccountIdsProvider
import dev.personaldashboard.core.notifications.reminder.ReminderAlarmScheduler
import dev.personaldashboard.core.notifications.reminder.ReminderDeliveryStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant

internal class FakeNotificationPermissionStore : NotificationPermissionStore {
    private val state = MutableStateFlow(false)

    val value: Boolean
        get() = state.value

    override val permanentlyDenied: Flow<Boolean> = state

    override suspend fun isPermanentlyDenied(): Boolean = state.value

    override suspend fun setPermanentlyDenied(value: Boolean) {
        state.value = value
    }
}

internal class FakeReminderDeliveryStore : ReminderDeliveryStore {
    val delivered = mutableSetOf<String>()

    override suspend fun wasDelivered(key: String): Boolean = key in delivered

    override suspend fun markDelivered(key: String) {
        delivered += key
    }
}

internal class FakeAccountIdsProvider(private val accountIds: List<String>) : AccountIdsProvider {
    override suspend fun knownAccountIds(): List<String> = accountIds
}

internal class FakeReminderAlarmScheduler(
    var exactAllowed: Boolean = true,
    var exactFailure: SecurityException? = null,
) : ReminderAlarmScheduler {
    val exactTriggers = mutableListOf<Long>()
    val inexactTriggers = mutableListOf<Long>()
    val operations = mutableListOf<PendingIntent>()

    override fun canScheduleExactAlarms(): Boolean = exactAllowed

    override fun scheduleExact(triggerAtMillis: Long, operation: PendingIntent) {
        exactFailure?.let { throw it }
        exactTriggers += triggerAtMillis
        operations += operation
    }

    override fun scheduleInexact(triggerAtMillis: Long, operation: PendingIntent) {
        inexactTriggers += triggerAtMillis
        operations += operation
    }
}

internal class FakeCalendarEventDao(events: List<CalendarEventEntity> = emptyList()) : CalendarEventDao {
    private val eventsById = events.associateBy { it.id }.toMutableMap()
    val requestedAccounts = mutableListOf<String>()

    override suspend fun upsert(event: CalendarEventEntity) {
        eventsById[event.id] = event
    }

    override suspend fun getById(accountId: String, id: String): CalendarEventEntity? =
        eventsById[id]?.takeIf { it.accountId == accountId }

    override fun observeRange(
        accountId: String,
        calendarId: String,
        from: Instant,
        until: Instant,
    ): Flow<List<CalendarEventEntity>> = MutableStateFlow(
        eventsById.values.filter {
            it.accountId == accountId && it.calendarId == calendarId && !it.isDeleted &&
                !it.startAt.isBefore(from) && it.startAt.isBefore(until)
        },
    )

    override suspend fun upcomingReminders(
        accountId: String,
        from: Instant,
        until: Instant,
    ): List<CalendarEventEntity> {
        requestedAccounts += accountId
        return eventsById.values
            .filter {
                it.accountId == accountId && !it.isDeleted && it.reminderMinutes != null &&
                    !it.startAt.isBefore(from) && it.startAt.isBefore(until)
            }
            .sortedWith(compareBy({ it.startAt }, { it.id }))
    }

    override suspend fun deleteById(accountId: String, id: String) {
        eventsById[id]?.takeIf { it.accountId == accountId }?.let { eventsById.remove(id) }
    }

    override suspend fun deleteByAccount(accountId: String) {
        eventsById.values.removeAll { it.accountId == accountId }
    }

    override suspend fun applyRemoteIdentity(
        accountId: String,
        id: String,
        remoteId: String,
        remoteVersion: String?,
    ) {
        eventsById[id]?.takeIf { it.accountId == accountId }?.let {
            eventsById[id] = it.copy(remoteId = remoteId, remoteVersion = remoteVersion)
        }
    }

    override suspend fun updateRemoteVersion(accountId: String, id: String, remoteVersion: String) {
        eventsById[id]?.takeIf { it.accountId == accountId }?.let {
            eventsById[id] = it.copy(remoteVersion = remoteVersion)
        }
    }

    override suspend fun clearRemoteIdentity(accountId: String, id: String) {
        eventsById[id]?.takeIf { it.accountId == accountId }?.let {
            eventsById[id] = it.copy(remoteId = null, remoteVersion = null)
        }
    }
}

internal class FakeWeatherAlertDao(initial: List<WeatherAlertEventEntity> = emptyList()) : WeatherAlertDao {
    private val events = initial.associateBy { it.dedupKey }.toMutableMap()
    val markedKeys = mutableListOf<String>()

    override suspend fun insertIfNew(event: WeatherAlertEventEntity): Long {
        if (events.containsKey(event.dedupKey)) return -1
        events[event.dedupKey] = event
        return 1
    }

    override suspend fun getByDedupKey(dedupKey: String): WeatherAlertEventEntity? = events[dedupKey]

    override suspend fun getByLocation(locationId: String): List<WeatherAlertEventEntity> =
        events.values.filter { it.locationId == locationId }

    override suspend fun unnotified(): List<WeatherAlertEventEntity> =
        events.values
            .filter { it.notifiedAt == null }
            .sortedWith(compareBy({ it.forecastFetchedAt }, { it.dedupKey }))

    override suspend fun markNotified(dedupKey: String, notifiedAt: Instant, notificationId: Int) {
        val event = events[dedupKey] ?: return
        events[dedupKey] = event.copy(notifiedAt = notifiedAt, notificationId = notificationId)
        markedKeys += dedupKey
    }

    override suspend fun deleteFetchedBefore(cutoff: Instant) {
        events.values.removeAll { it.forecastFetchedAt < cutoff }
    }
}

/** In-memory DataStore used by the store-level tests without touching the disk. */
internal class InMemoryPreferencesDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

internal fun weatherAlert(
    dedupKey: String,
    fetchedAt: Instant,
    type: WeatherAlertType = WeatherAlertType.RAIN,
    bucket: String = "2026-01-02T12",
): WeatherAlertEventEntity = WeatherAlertEventEntity(
    dedupKey = dedupKey,
    locationId = "location-1",
    alertType = type,
    eventBucket = bucket,
    forecastFetchedAt = fetchedAt,
    notifiedAt = null,
    notificationId = dedupKey.hashCode(),
)

internal fun calendarEvent(
    id: String,
    startAt: Instant,
    accountId: String = ACCOUNT_ID,
    reminderMinutes: Int? = 10,
    isDeleted: Boolean = false,
): CalendarEventEntity = CalendarEventEntity(
    id = id,
    accountId = accountId,
    calendarId = "calendar-1",
    summary = "Event $id",
    startAt = startAt,
    endAt = startAt.plusSeconds(3_600),
    timeZone = "America/Sao_Paulo",
    description = null,
    reminderMinutes = reminderMinutes,
    updatedAt = startAt,
    remoteId = null,
    remoteVersion = null,
    isDeleted = isDeleted,
)

internal const val ACCOUNT_ID = "account-1"
internal const val EVENT_ID = "event-1"
