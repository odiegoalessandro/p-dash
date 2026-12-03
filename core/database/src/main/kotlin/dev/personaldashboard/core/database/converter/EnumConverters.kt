package dev.personaldashboard.core.database.converter

import androidx.room.TypeConverter
import dev.personaldashboard.core.model.OutboxOperationState
import dev.personaldashboard.core.model.OutboxOperationType
import dev.personaldashboard.core.model.SyncEntityType
import dev.personaldashboard.core.model.TaskStatus

/** Enums are persisted by name; an unknown name fails loudly on read. */
class EnumConverters {
    @TypeConverter
    fun taskStatusToName(value: TaskStatus): String = value.name

    @TypeConverter
    fun nameToTaskStatus(value: String): TaskStatus = TaskStatus.valueOf(value)

    @TypeConverter
    fun syncEntityTypeToName(value: SyncEntityType): String = value.name

    @TypeConverter
    fun nameToSyncEntityType(value: String): SyncEntityType = SyncEntityType.valueOf(value)

    @TypeConverter
    fun outboxOperationTypeToName(value: OutboxOperationType): String = value.name

    @TypeConverter
    fun nameToOutboxOperationType(value: String): OutboxOperationType = OutboxOperationType.valueOf(value)

    @TypeConverter
    fun outboxOperationStateToName(value: OutboxOperationState): String = value.name

    @TypeConverter
    fun nameToOutboxOperationState(value: String): OutboxOperationState =
        OutboxOperationState.valueOf(value)
}
