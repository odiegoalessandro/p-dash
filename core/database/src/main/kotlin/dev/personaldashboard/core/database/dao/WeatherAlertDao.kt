package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.personaldashboard.core.database.entity.WeatherAlertEventEntity
import java.time.Instant

/**
 * Deduplicated alert occurrences. [insertIfNew] is the firing gate: a negative
 * row id means this alert already fired for the same location/bucket.
 */
@Dao
interface WeatherAlertDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(event: WeatherAlertEventEntity): Long

    @Query("SELECT * FROM weather_alert_events WHERE dedupKey = :dedupKey")
    suspend fun getByDedupKey(dedupKey: String): WeatherAlertEventEntity?

    @Query("SELECT * FROM weather_alert_events WHERE locationId = :locationId")
    suspend fun getByLocation(locationId: String): List<WeatherAlertEventEntity>

    /** Alerts recorded by the evaluator but not yet posted to a notification channel. */
    @Query(
        "SELECT * FROM weather_alert_events WHERE notifiedAt IS NULL " +
            "ORDER BY forecastFetchedAt, dedupKey",
    )
    suspend fun unnotified(): List<WeatherAlertEventEntity>

    @Query(
        "UPDATE weather_alert_events SET notifiedAt = :notifiedAt, notificationId = :notificationId " +
            "WHERE dedupKey = :dedupKey",
    )
    suspend fun markNotified(dedupKey: String, notifiedAt: Instant, notificationId: Int)

    /** Bounds the dedup history; only alert bookkeeping is pruned. */
    @Query("DELETE FROM weather_alert_events WHERE forecastFetchedAt < :cutoff")
    suspend fun deleteFetchedBefore(cutoff: Instant)
}
