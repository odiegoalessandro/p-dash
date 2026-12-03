package dev.personaldashboard.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A fixed, configured forecast location. Weather is not account-scoped. */
@Entity(tableName = "weather_locations")
data class WeatherLocationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val enabled: Boolean,
    val sortOrder: Int,
)
