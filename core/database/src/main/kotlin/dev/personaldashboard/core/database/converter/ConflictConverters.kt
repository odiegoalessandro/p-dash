package dev.personaldashboard.core.database.converter

import androidx.room.TypeConverter
import dev.personaldashboard.core.model.ConflictResolution
import dev.personaldashboard.core.model.SyncConflictKind

/** Persists the conflict-resolution enums by name. */
class ConflictConverters {
    @TypeConverter
    fun syncConflictKindToName(value: SyncConflictKind): String = value.name

    @TypeConverter
    fun nameToSyncConflictKind(value: String): SyncConflictKind = SyncConflictKind.valueOf(value)

    @TypeConverter
    fun conflictResolutionToName(value: ConflictResolution?): String? = value?.name

    @TypeConverter
    fun nameToConflictResolution(value: String?): ConflictResolution? =
        value?.let(ConflictResolution::valueOf)
}
