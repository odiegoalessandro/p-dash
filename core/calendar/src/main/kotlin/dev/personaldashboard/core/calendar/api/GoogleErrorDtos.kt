package dev.personaldashboard.core.calendar.api

import kotlinx.serialization.Serializable

/** The Google API error envelope, reduced to the fields used for classification. */
@Serializable
internal data class GoogleErrorEnvelope(
    val error: GoogleErrorDto? = null,
)

@Serializable
internal data class GoogleErrorDto(
    val code: Int? = null,
    val errors: List<GoogleErrorDetailDto> = emptyList(),
)

@Serializable
internal data class GoogleErrorDetailDto(
    val domain: String? = null,
    val reason: String? = null,
)
