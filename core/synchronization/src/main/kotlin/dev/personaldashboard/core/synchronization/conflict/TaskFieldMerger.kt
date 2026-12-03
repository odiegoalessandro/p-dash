package dev.personaldashboard.core.synchronization.conflict

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/** The outcome of comparing a local payload with its base snapshot and the remote copy. */
internal sealed interface MergeResult {
    /** Every user-visible field merged cleanly; the value is the payload to send. */
    data class Merged(val payloadJson: String) : MergeResult

    /** At least one field changed on both sides; the payload keeps the local value there. */
    data class Conflicted(val payloadJson: String, val fields: List<String>) : MergeResult
}

/**
 * Three-way merge over the JSON payloads stored in the outbox.
 *
 * A field is merged automatically only when just one side changed it since the
 * base snapshot. A field changed on both sides is reported as a conflict so it
 * is never resolved by last-write-wins. Identity and synchronization metadata
 * are ignored; the local payload remains authoritative for them.
 */
internal class TaskFieldMerger(private val json: Json = Json) {
    fun merge(
        basePayloadJson: String?,
        localPayloadJson: String,
        remotePayloadJson: String,
    ): MergeResult {
        val base = basePayloadJson?.let(::parseObject)
        val local = parseObject(localPayloadJson)
        val remote = parseObject(remotePayloadJson)
        val merged = local.toMutableMap()
        val conflicts = mutableListOf<String>()
        for (key in local.keys + remote.keys) {
            if (key in IGNORED_FIELDS) continue
            val resolved = resolve(
                base = base?.get(key).normalized(),
                local = local[key].normalized(),
                remote = remote[key].normalized(),
                key = key,
                conflicts = conflicts,
            )
            if (resolved == null) merged.remove(key) else merged[key] = resolved
        }
        val payloadJson = JsonObject(merged).toString()
        return if (conflicts.isEmpty()) {
            MergeResult.Merged(payloadJson)
        } else {
            MergeResult.Conflicted(payloadJson, conflicts)
        }
    }

    private fun resolve(
        base: JsonElement?,
        local: JsonElement?,
        remote: JsonElement?,
        key: String,
        conflicts: MutableList<String>,
    ): JsonElement? = when {
        local == base -> remote
        remote == base || local == remote -> local
        else -> {
            conflicts += key
            local
        }
    }

    private fun parseObject(payload: String): JsonObject =
        json.parseToJsonElement(payload) as? JsonObject ?: JsonObject(emptyMap())

    private fun JsonElement?.normalized(): JsonElement? = if (this == null || this is JsonNull) null else this

    private companion object {
        // Identity, ownership and timestamps are not user edits, so a remote
        // change to them never blocks the merge.
        val IGNORED_FIELDS = setOf("id", "accountId", "remoteId", "remoteVersion", "updatedAt")
    }
}
