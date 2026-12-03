package dev.personaldashboard.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.Instant

class AccountTest {
    private val updatedAt: Instant = Instant.parse("2026-01-02T03:04:05Z")

    @Test
    fun fieldsAreExposed() {
        val account = Account("account-1", "person@example.com", "Diego", updatedAt)

        assertEquals("account-1", account.id)
        assertEquals("person@example.com", account.email)
        assertEquals("Diego", account.displayName)
        assertEquals(updatedAt, account.updatedAt)
    }

    @Test
    fun equalityComparesEveryField() {
        val account = Account("account-1", "person@example.com", "Diego", updatedAt)

        assertEquals(account, account.copy())
        assertNotEquals(account, account.copy(email = "other@example.com"))
    }
}
