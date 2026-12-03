package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.personaldashboard.core.model.WeatherAlertType
import java.time.Instant

/**
 * A deduplicated alert occurrence. The unique index is the insert gate: an
 * insert that conflicts means this alert already fired for that event bucket.
 */
@Entity(
    tableName = "weather_alert_events",
    foreignKeys = [
        ForeignKey(
            entity = WeatherLocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["locationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["locationId"]),
        Index(value = ["locationId", "alertType", "eventBucket"], unique = true),
    ],
)
data class WeatherAlertEventEntity(
    @PrimaryKey val dedupKey: String,
    val locationId: String,
    val alertType: WeatherAlertType,
    val eventBucket: String,
    val forecastFetchedAt: Instant,
    val notifiedAt: Instant?,
    val notificationId: Int?,
)
