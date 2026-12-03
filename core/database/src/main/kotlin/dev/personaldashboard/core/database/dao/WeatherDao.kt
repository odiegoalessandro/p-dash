package dev.personaldashboard.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.personaldashboard.core.database.entity.WeatherLocationEntity
import dev.personaldashboard.core.database.entity.WeatherSnapshotEntity
import kotlinx.coroutines.flow.Flow

/** Configured locations and their single latest forecast snapshot. */
@Dao
interface WeatherDao {
    @Upsert
    suspend fun upsertLocation(location: WeatherLocationEntity)

    @Query("SELECT * FROM weather_locations ORDER BY sortOrder, id")
    fun observeLocations(): Flow<List<WeatherLocationEntity>>

    @Query("SELECT * FROM weather_locations WHERE enabled = 1 ORDER BY sortOrder, id")
    suspend fun enabledLocations(): List<WeatherLocationEntity>

    @Query("SELECT * FROM weather_locations WHERE id = :locationId")
    suspend fun getLocation(locationId: String): WeatherLocationEntity?

    @Upsert
    suspend fun upsertSnapshot(snapshot: WeatherSnapshotEntity)

    @Query("SELECT * FROM weather_snapshots WHERE locationId = :locationId")
    fun observeSnapshot(locationId: String): Flow<WeatherSnapshotEntity?>

    @Query("SELECT * FROM weather_snapshots WHERE locationId = :locationId")
    suspend fun getSnapshot(locationId: String): WeatherSnapshotEntity?

    @Query("DELETE FROM weather_snapshots WHERE locationId = :locationId")
    suspend fun deleteSnapshot(locationId: String)
}
