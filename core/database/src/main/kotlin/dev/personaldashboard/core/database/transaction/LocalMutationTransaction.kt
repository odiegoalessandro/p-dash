package dev.personaldashboard.core.database.transaction

import androidx.room.withTransaction
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.dao.CalendarEventDao
import dev.personaldashboard.core.database.dao.TaskDao
import dev.personaldashboard.core.database.outbox.OutboxWriter

/**
 * The single sanctioned boundary for a local mutation that must reach the remote.
 *
 * The entity change and its outbox operation are written in one Room transaction,
 * so a failure after either write leaves neither row committed. Repositories must
 * use this instead of calling the DAOs directly for mutations that synchronise.
 */
class LocalMutationTransaction(private val database: PDashDatabase) {
    suspend fun <T> commit(block: suspend MutationScope.() -> T): T =
        database.withTransaction {
            block(MutationScope(database))
        }
}

class MutationScope internal constructor(private val database: PDashDatabase) {
    val tasks: TaskDao get() = database.taskDao()
    val calendarEvents: CalendarEventDao get() = database.calendarEventDao()
    val outbox: OutboxWriter = OutboxWriter(database.outboxOperationDao())
}
