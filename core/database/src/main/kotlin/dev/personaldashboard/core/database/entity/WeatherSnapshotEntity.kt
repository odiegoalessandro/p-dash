package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.time.Instant

/** The single latest forecast snapshot per location. */
@Entity(
    tableName = "weather_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = WeatherLocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["locationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class WeatherSnapshotEntity(
    @PrimaryKey val locationId: String,
    val fetchedAt: Instant,
    val timezone: String,
    val utcOffsetSeconds: Int,
    val currentTempC: Double?,
    val currentWeatherCode: Int?,
    val currentPrecipMm: Double?,
    val todayMinC: Double?,
    val todayMaxC: Double?,
    val todayWeatherCode: Int?,
    val validUntil: Instant?,
    val attribution: String,
)
