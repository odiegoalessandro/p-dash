package dev.personaldashboard.core.news.parser

import java.util.Locale

/**
 * Turns feed HTML into the short plain-text summary allowed by R2.03: strips
 * tags and CDATA markers, decodes entities and truncates around 300 chars.
 */
object SummarySanitizer {
    fun sanitize(raw: String?): String =
        if (raw.isNullOrBlank()) {
            ""
        } else {
            val withoutCdata = raw.replace(CDATA_START, " ").replace(CDATA_END, " ")
            val withoutTags = TAG_REGEX.replace(withoutCdata, " ")
            val decoded = decodeEntities(withoutTags)
            val normalized = WHITESPACE_REGEX.replace(decoded.replace(NBSP_CHAR, ' '), " ").trim()
            normalized.take(MAX_SUMMARY_LENGTH)
        }

    private fun decodeEntities(input: String): String =
        ENTITY_REGEX.replace(input) { match -> decodeEntity(match.groupValues[1]) }

    private fun decodeEntity(body: String): String =
        when {
            body.startsWith("#x", ignoreCase = true) -> numericCodePoint(body.substring(2), HEX_RADIX)
            body.startsWith("#") -> numericCodePoint(body.substring(1), DECIMAL_RADIX)
            else -> NAMED_ENTITIES[body.lowercase(Locale.ROOT)] ?: "&$body;"
        }

    private fun numericCodePoint(digits: String, radix: Int): String =
        digits.toIntOrNull(radix)
            ?.takeIf { Character.isValidCodePoint(it) }
            ?.let { String(Character.toChars(it)) }
            .orEmpty()
}

private const val MAX_SUMMARY_LENGTH = 300
private const val CDATA_START = "<![CDATA["
private const val CDATA_END = "]]>"
private const val NBSP_CHAR = '\u00A0'
private const val HEX_RADIX = 16
private const val DECIMAL_RADIX = 10

private val TAG_REGEX = Regex("<[^>]*>")
private val ENTITY_REGEX = Regex("&(#x?[0-9a-fA-F]+|[a-zA-Z][a-zA-Z0-9]*);")
private val WHITESPACE_REGEX = Regex("\\s+")

private val NAMED_ENTITIES: Map<String, String> = mapOf(
    "amp" to "&",
    "lt" to "<",
    "gt" to ">",
    "quot" to "\"",
    "apos" to "'",
    "nbsp" to " ",
    "hellip" to "…",
    "ndash" to "–",
    "mdash" to "—",
    "lsquo" to "‘",
    "rsquo" to "’",
    "ldquo" to "“",
    "rdquo" to "”",
    "laquo" to "«",
    "raquo" to "»",
    "copy" to "©",
    "reg" to "®",
    "trade" to "™",
    "eacute" to "é",
    "atilde" to "ã",
    "otilde" to "õ",
    "ccedil" to "ç",
    "aacute" to "á",
    "iacute" to "í",
    "oacute" to "ó",
    "uacute" to "ú",
    "agrave" to "à",
    "ecirc" to "ê",
    "ocirc" to "ô",
)
