package dev.personaldashboard.core.news.repository

import dev.personaldashboard.core.model.NewsCategory
import java.security.MessageDigest
import java.util.Locale

/** Deterministic article ids so the same feed entry maps to the same row. */
internal object StableIds {
    fun forArticle(category: NewsCategory, identity: String): String {
        val key = "${category.name}|${identity.trim()}"
        val digest = MessageDigest.getInstance(SHA_256).digest(key.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte -> String.format(Locale.ROOT, "%02x", byte) }
    }
}

private const val SHA_256 = "SHA-256"
