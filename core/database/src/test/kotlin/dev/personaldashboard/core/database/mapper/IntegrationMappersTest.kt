package dev.personaldashboard.core.database.mapper

import dev.personaldashboard.core.database.calendarEventEntity
import dev.personaldashboard.core.database.newsItemEntity
import dev.personaldashboard.core.database.newsSourceEntity
import dev.personaldashboard.core.database.selectedCalendarEntity
import dev.personaldashboard.core.database.selectedTaskListEntity
import dev.personaldashboard.core.database.weatherAlertEventEntity
import dev.personaldashboard.core.database.weatherDailyEntity
import dev.personaldashboard.core.database.weatherHourlyEntity
import dev.personaldashboard.core.database.weatherLocationEntity
import dev.personaldashboard.core.database.weatherSnapshotEntity
import dev.personaldashboard.core.database.youTubeChannelEntity
import dev.personaldashboard.core.database.youTubeVideoEntity
import dev.personaldashboard.core.model.NewsArticle
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.WeatherLocation
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class IntegrationMappersTest {
    @Test
    fun weatherEntitiesRoundTripThroughTheirDomainModels() {
        assertEquals(weatherLocationEntity(), weatherLocationEntity().toDomain().toEntity())
        assertEquals(weatherSnapshotEntity(), weatherSnapshotEntity().toDomain().toEntity())
        assertEquals(weatherHourlyEntity(), weatherHourlyEntity().toDomain().toEntity())
        assertEquals(weatherDailyEntity(), weatherDailyEntity().toDomain().toEntity())
        assertEquals(weatherAlertEventEntity(), weatherAlertEventEntity().toDomain().toEntity())
    }

    @Test
    fun weatherDomainConstructionIsStable() {
        val location = WeatherLocation(
            id = "santo-amaro",
            name = "Santo Amaro",
            latitude = -23.6545,
            longitude = -46.7108,
            timezone = "America/Sao_Paulo",
            enabled = false,
            sortOrder = 4,
        )

        assertEquals(location, location.toEntity().toDomain())
    }

    @Test
    fun newsEntitiesRoundTripThroughTheirDomainModels() {
        assertEquals(newsSourceEntity(), newsSourceEntity().toDomain().toEntity())
        assertEquals(newsItemEntity(), newsItemEntity().toDomain().toEntity())
        assertEquals(
            newsItemEntity(publishedAt = null),
            newsItemEntity(publishedAt = null).toDomain().toEntity(),
        )
    }

    @Test
    fun newsDomainConstructionIsStable() {
        val article = NewsArticle(
            id = "news-9",
            sourceId = "source-1",
            category = NewsCategory.WORLD,
            title = "Headline",
            summary = "Summary",
            link = "https://example.com/9",
            publishedAt = null,
            fetchedAt = Instant.parse("2026-02-03T04:05:06Z"),
        )

        assertEquals(article, article.toEntity().toDomain())
    }

    @Test
    fun youTubeEntitiesRoundTripThroughTheirDomainModels() {
        assertEquals(youTubeChannelEntity(), youTubeChannelEntity().toDomain().toEntity())
        assertEquals(youTubeVideoEntity(), youTubeVideoEntity().toDomain().toEntity())
    }

    @Test
    fun calendarEntitiesRoundTripThroughTheirDomainModels() {
        assertEquals(calendarEventEntity(), calendarEventEntity().toDomain().toEntity())
        assertEquals(selectedTaskListEntity(), selectedTaskListEntity().toDomain().toEntity())
        assertEquals(selectedCalendarEntity(), selectedCalendarEntity().toDomain().toEntity())
    }

    @Test
    fun calendarDomainConstructionPreservesRemovedFields() {
        val event = calendarEventEntity().toDomain().copy(
            description = "Bring insurance card",
            remoteId = "remote-event-1",
            remoteVersion = "etag-7",
            isDeleted = true,
            startAt = Instant.parse("2026-03-04T05:06:07Z"),
            endAt = Instant.parse("2026-03-04T06:06:07Z"),
            updatedAt = Instant.parse("2026-03-02T00:00:00Z"),
        )

        assertEquals(event, event.toEntity().toDomain())
    }

    @Test
    fun dailyForecastKeepsItsCalendarDate() {
        val entity = weatherDailyEntity(date = LocalDate.of(2026, 7, 8))

        assertEquals(LocalDate.of(2026, 7, 8), entity.toDomain().toEntity().date)
    }
}
