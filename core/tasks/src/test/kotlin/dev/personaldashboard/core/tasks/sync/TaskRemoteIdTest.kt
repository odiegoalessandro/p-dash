package dev.personaldashboard.core.tasks.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskRemoteIdTest {
    @Test
    fun encodeJoinsTheListAndTaskIds() {
        assertEquals("list-1|task-1", TaskRemoteId.encode("list-1", "task-1"))
    }

    @Test
    fun decodeRecoversBothIdentifiers() {
        assertEquals("list-1" to "task-1", TaskRemoteId.decode("list-1|task-1"))
    }

    @Test
    fun decodeKeepsExtraPipesInTheTaskId() {
        assertEquals("list" to "task|with|pipes", TaskRemoteId.decode("list|task|with|pipes"))
    }

    @Test
    fun decodeRejectsIdsWithoutASeparatorOrAnEmptySide() {
        assertNull(TaskRemoteId.decode("list-1"))
        assertNull(TaskRemoteId.decode("|task-1"))
        assertNull(TaskRemoteId.decode("list-1|"))
    }
}
