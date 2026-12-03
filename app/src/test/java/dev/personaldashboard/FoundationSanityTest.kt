package dev.personaldashboard

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Deterministic sanity check that the JVM unit-test harness runs and evaluates
 * assertions. Business-logic tests are added alongside each logic module; this
 * proves the wiring end to end.
 */
class FoundationSanityTest {
    @Test
    fun junitHarnessEvaluatesAssertions() {
        assertEquals(4, 2 + 2)
    }
}
