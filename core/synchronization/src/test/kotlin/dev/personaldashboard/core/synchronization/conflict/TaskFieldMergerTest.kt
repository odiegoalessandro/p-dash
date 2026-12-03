package dev.personaldashboard.core.synchronization.conflict

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

internal class TaskFieldMergerTest {
    private val merger = TaskFieldMerger()

    private fun field(payloadJson: String, name: String): String? =
        Json.parseToJsonElement(payloadJson).jsonObject[name]?.jsonPrimitive?.content

    @Test
    fun independentFieldEditsMergeCleanly() {
        val base = """{"title":"Buy milk","notes":"2%","dueDate":null,"position":1}"""
        val local = """{"title":"Buy milk","notes":"Oat milk","dueDate":null,"position":1}"""
        val remote = """{"title":"Buy milk","notes":"2%","dueDate":"2026-01-05","position":1}"""

        val result = merger.merge(base, local, remote)

        assertTrue(result is MergeResult.Merged)
        val payload = (result as MergeResult.Merged).payloadJson
        assertEquals("Oat milk", field(payload, "notes"))
        assertEquals("2026-01-05", field(payload, "dueDate"))
        assertEquals("Buy milk", field(payload, "title"))
    }

    @Test
    fun sameFieldEditsAreReportedAsConflictsNoneWinsSilently() {
        val base = """{"title":"Buy milk","notes":"2%"}"""
        val local = """{"title":"Oat milk","notes":"2%"}"""
        val remote = """{"title":"Soy milk","notes":"2%"}"""

        val result = merger.merge(base, local, remote)

        assertTrue(result is MergeResult.Conflicted)
        val conflicted = result as MergeResult.Conflicted
        assertEquals(listOf("title"), conflicted.fields)
        assertEquals("Oat milk", field(conflicted.payloadJson, "title"))
    }

    @Test
    fun identicalEditsOnBothSidesAreNotAConflict() {
        val base = """{"title":"Buy milk"}"""
        val local = """{"title":"Oat milk"}"""
        val remote = """{"title":"Oat milk"}"""

        val result = merger.merge(base, local, remote)

        assertTrue(result is MergeResult.Merged)
        assertEquals("Oat milk", field((result as MergeResult.Merged).payloadJson, "title"))
    }

    @Test
    fun synchronizationMetadataNeverConflicts() {
        val base = """{"title":"Buy milk","remoteVersion":"v1","updatedAt":"2026-01-01T00:00:00Z"}"""
        val local = """{"title":"Oat milk","remoteVersion":"v1","updatedAt":"2026-01-02T00:00:00Z"}"""
        val remote = """{"title":"Buy milk","remoteVersion":"v9","updatedAt":"2026-01-03T00:00:00Z"}"""

        val result = merger.merge(base, local, remote)

        assertTrue(result is MergeResult.Merged)
        val payload = (result as MergeResult.Merged).payloadJson
        assertEquals("Oat milk", field(payload, "title"))
        assertEquals("v1", field(payload, "remoteVersion"))
    }

    @Test
    fun aFieldAddedOnlyRemotelyIsMergedIn() {
        val base = """{"title":"Buy milk"}"""
        val local = """{"title":"Buy milk","notes":"2%"}"""
        val remote = """{"title":"Buy milk","dueDate":"2026-02-10"}"""

        val result = merger.merge(base, local, remote)

        assertTrue(result is MergeResult.Merged)
        val payload = (result as MergeResult.Merged).payloadJson
        assertEquals("2%", field(payload, "notes"))
        assertEquals("2026-02-10", field(payload, "dueDate"))
    }
}
