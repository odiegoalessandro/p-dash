package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.personaldashboard.core.database.entity.WeatherDailyEntity
import dev.personaldashboard.core.database.entity.WeatherHourlyEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

/**
 * Hourly and daily forecast slots. Callers replace a location's slots inside a
 * database transaction so a refresh never exposes a half-written forecast.
 */
@Dao
interface WeatherForecastDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHourly(rows: List<WeatherHourlyEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDaily(rows: List<WeatherDailyEntity>)

    @Query("SELECT * FROM weather_hourly WHERE locationId = :locationId ORDER BY validAt")
    fun observeHourly(locationId: String): Flow<List<WeatherHourlyEntity>>

    @Query(
        "SELECT * FROM weather_hourly WHERE locationId = :locationId AND validAt >= :from " +
            "ORDER BY validAt",
    )
    suspend fun hourlyFrom(locationId: String, from: Instant): List<WeatherHourlyEntity>

    @Query("SELECT * FROM weather_daily WHERE locationId = :locationId ORDER BY date")
    fun observeDaily(locationId: String): Flow<List<WeatherDailyEntity>>

    @Query(
        "SELECT * FROM weather_daily WHERE locationId = :locationId AND date >= :from " +
            "ORDER BY date",
    )
    suspend fun dailyFrom(locationId: String, from: LocalDate): List<WeatherDailyEntity>

    @Query("DELETE FROM weather_hourly WHERE locationId = :locationId")
    suspend fun deleteHourly(locationId: String)

    @Query("DELETE FROM weather_daily WHERE locationId = :locationId")
    suspend fun deleteDaily(locationId: String)
}
