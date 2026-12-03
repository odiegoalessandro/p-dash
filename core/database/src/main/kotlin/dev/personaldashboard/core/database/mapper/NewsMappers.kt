package dev.personaldashboard.core.database.mapper

import dev.personaldashboard.core.database.entity.NewsItemEntity
import dev.personaldashboard.core.database.entity.NewsSourceEntity
import dev.personaldashboard.core.model.NewsArticle
import dev.personaldashboard.core.model.NewsSource

fun NewsSourceEntity.toDomain(): NewsSource = NewsSource(
    id = id,
    name = name,
    url = url,
    category = category,
    format = format,
    enabled = enabled,
    lastFetchedAt = lastFetchedAt,
    lastError = lastError,
)

fun NewsSource.toEntity(): NewsSourceEntity = NewsSourceEntity(
    id = id,
    name = name,
    url = url,
    category = category,
    format = format,
    enabled = enabled,
    lastFetchedAt = lastFetchedAt,
    lastError = lastError,
)

fun NewsItemEntity.toDomain(): NewsArticle = NewsArticle(
    id = id,
    sourceId = sourceId,
    category = category,
    title = title,
    summary = summary,
    link = link,
    publishedAt = publishedAt,
    fetchedAt = fetchedAt,
)

fun NewsArticle.toEntity(): NewsItemEntity = NewsItemEntity(
    id = id,
    sourceId = sourceId,
    category = category,
    title = title,
    summary = summary,
    link = link,
    publishedAt = publishedAt,
    fetchedAt = fetchedAt,
)
