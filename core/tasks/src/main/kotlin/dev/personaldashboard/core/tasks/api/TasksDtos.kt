package dev.personaldashboard.core.tasks.api

import kotlinx.serialization.Serializable

/**
 * Tolerant DTOs for the fields we consume. Every collection and nested object is
 * nullable or defaulted so unknown and missing fields never break decoding; the
 * shared Json instance also ignores unknown keys.
 */
@Serializable
internal data class TaskListsResponse(
    val nextPageToken: String? = null,
    val items: List<TaskListDto> = emptyList(),
)

@Serializable
internal data class TaskListDto(
    val id: String? = null,
    val title: String? = null,
    val updated: String? = null,
    val etag: String? = null,
)

@Serializable
internal data class TaskListResponse(
    val nextPageToken: String? = null,
    val items: List<TaskDto> = emptyList(),
)

@Serializable
internal data class TaskDto(
    val id: String? = null,
    val etag: String? = null,
    val title: String? = null,
    val notes: String? = null,
    val status: String? = null,
    val due: String? = null,
    val completed: String? = null,
    val updated: String? = null,
    val deleted: Boolean? = null,
    val hidden: Boolean? = null,
)

/**
 * The writable subset of a task. `id`, `etag`, `updated` and `position` are
 * output-only, so they are never sent.
 */
@Serializable
internal data class TaskWriteBody(
    val title: String,
    val status: String,
    val notes: String? = null,
    val due: String? = null,
)

@Serializable
internal data class TaskListWriteBody(
    val title: String,
)
