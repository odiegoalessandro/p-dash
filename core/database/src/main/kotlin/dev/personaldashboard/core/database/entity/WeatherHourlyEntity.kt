package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.Instant

/** One hourly forecast slot; replaced wholesale on each refresh. */
@Entity(
    tableName = "weather_hourly",
    primaryKeys = ["locationId", "validAt"],
    foreignKeys = [
        ForeignKey(
            entity = WeatherLocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["locationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["locationId"])],
)
data class WeatherHourlyEntity(
    val locationId: String,
    val validAt: Instant,
    val temperatureC: Double?,
    val precipitationProbabilityPct: Int?,
    val weatherCode: Int?,
    val precipitationMm: Double?,
)
