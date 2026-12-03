package dev.personaldashboard.core.database.converter

import androidx.room.TypeConverter
import java.time.Instant
import java.time.LocalDate

/** Stored as epoch milliseconds and ISO-8601 local dates, respectively. */
class TimeConverters {
    @TypeConverter
    fun instantToEpochMilli(value: Instant): Long = value.toEpochMilli()

    @TypeConverter
    fun epochMilliToInstant(value: Long): Instant = Instant.ofEpochMilli(value)

    @TypeConverter
    fun localDateToIso(value: LocalDate): String = value.toString()

    @TypeConverter
    fun isoToLocalDate(value: String): LocalDate = LocalDate.parse(value)
}
