package dev.personaldashboard.core.database.mapper

import dev.personaldashboard.core.database.accountEntity
import dev.personaldashboard.core.database.taskEntity
import dev.personaldashboard.core.database.taskListEntity
import dev.personaldashboard.core.model.Task
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class EntityMappersTest {
    @Test
    fun accountRoundTripsThroughItsEntity() {
        val entity = accountEntity()

        assertEquals(entity, entity.toDomain().toEntity())
    }

    @Test
    fun taskListRoundTripsThroughItsEntity() {
        val entity = taskListEntity()

        assertEquals(entity, entity.toDomain().toEntity())
    }

    @Test
    fun taskRoundTripsThroughItsEntity() {
        val entity = taskEntity()
        val domain = entity.toDomain()
        val populated = domain.copy(
            notes = "Unsweetened",
            dueDate = LocalDate.of(2026, 2, 10),
            remoteId = "remote-task-1",
            remoteVersion = "etag-3",
            isDeleted = true,
            updatedAt = Instant.parse("2026-03-04T05:06:07Z"),
        )

        assertEquals(domain, entity.toDomain())
        assertEquals(populated, populated.toEntity().toDomain())
    }

    @Test
    fun taskDomainConstructionIsStable() {
        val task = Task(
            id = "task-9",
            accountId = "account-1",
            taskListId = "list-1",
            title = "Renew passport",
            updatedAt = Instant.parse("2026-05-06T07:08:09Z"),
        )

        assertEquals(task, task.toEntity().toDomain())
    }
}
