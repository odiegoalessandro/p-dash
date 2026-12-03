package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.LocalDate

/** One daily forecast entry; replaced wholesale on each refresh. */
@Entity(
    tableName = "weather_daily",
    primaryKeys = ["locationId", "date"],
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
data class WeatherDailyEntity(
    val locationId: String,
    val date: LocalDate,
    val weatherCode: Int?,
    val tempMaxC: Double?,
    val tempMinC: Double?,
    val precipProbMaxPct: Int?,
)
