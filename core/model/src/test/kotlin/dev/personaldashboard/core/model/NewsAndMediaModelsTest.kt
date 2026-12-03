package dev.personaldashboard.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class NewsAndMediaModelsTest {
    private val fetchedAt: Instant = Instant.parse("2026-03-01T11:45:00Z")
    private val publishedAt: Instant = Instant.parse("2026-03-01T11:30:00Z")

    @Test
    fun newsCategoriesMatchTheApprovedFeedBuckets() {
        assertEquals(
            listOf(NewsCategory.TECHNOLOGY, NewsCategory.ECONOMY, NewsCategory.BRAZIL, NewsCategory.WORLD),
            NewsCategory.entries.toList(),
        )
    }

    @Test
    fun feedFormatsMatchTheParsedRootElements() {
        assertEquals(
            listOf(NewsFeedFormat.RSS, NewsFeedFormat.ATOM, NewsFeedFormat.RDF),
            NewsFeedFormat.entries.toList(),
        )
    }

    @Test
    fun sourceIsEnabledByDefaultAndRemembersFailures() {
        val source = NewsSource(
            id = "g1",
            name = "G1 Tecnologia",
            url = "https://g1.globo.com/rss/g1/tecnologia/",
            category = NewsCategory.TECHNOLOGY,
            format = NewsFeedFormat.RSS,
        )

        assertTrue(source.enabled)
        assertNull(source.lastFetchedAt)
        assertNull(source.lastError)
        assertEquals(source, source.copy())
        assertEquals(source.hashCode(), source.copy().hashCode())
        assertNotEquals(source, source.copy(lastError = "HTTP 429"))
    }

    @Test
    fun articleKeepsHeadlineMetadataWithoutBodyText() {
        val article = NewsArticle(
            id = "article-1",
            sourceId = "g1",
            category = NewsCategory.TECHNOLOGY,
            title = "Nova versão do Android chega ao mercado",
            summary = "Resumo curto.",
            link = "https://example.com/noticia",
            publishedAt = publishedAt,
            fetchedAt = fetchedAt,
        )

        assertEquals("article-1", article.id)
        assertEquals("g1", article.sourceId)
        assertEquals(NewsCategory.TECHNOLOGY, article.category)
        assertEquals("Resumo curto.", article.summary)
        assertEquals("https://example.com/noticia", article.link)
        assertEquals(publishedAt, article.publishedAt)
        assertEquals(article, article.copy())
        assertEquals(article.hashCode(), article.copy().hashCode())
        assertNotEquals(article, article.copy(title = "Outro título"))
        assertTrue(article.toString().contains("article-1"))
    }

    @Test
    fun articleAllowsAnUnknownPublicationDate() {
        val article = NewsArticle(
            id = "article-2",
            sourceId = "g1",
            category = NewsCategory.WORLD,
            title = "Sem data",
            summary = "",
            link = "https://example.com/sem-data",
            fetchedAt = fetchedAt,
        )

        assertNull(article.publishedAt)
        assertEquals(fetchedAt, article.fetchedAt)
    }

    @Test
    fun channelCachesTheUploadsPlaylist() {
        val channel = YouTubeChannel(
            accountId = "account-1",
            channelId = "UC123",
            title = "Android Developers",
        )

        assertNull(channel.uploadsPlaylistId)
        assertNull(channel.fetchedAt)
        assertEquals(channel, channel.copy())
        assertNotEquals(channel, channel.copy(uploadsPlaylistId = "UU123"))
    }

    @Test
    fun videoCarriesChannelAndThumbnailMetadata() {
        val video = YouTubeVideo(
            accountId = "account-1",
            videoId = "video-1",
            channelId = "UC123",
            channelTitle = "Android Developers",
            title = "What's new in Android",
            publishedAt = publishedAt,
            fetchedAt = fetchedAt,
        )

        assertEquals("video-1", video.videoId)
        assertEquals("Android Developers", video.channelTitle)
        assertEquals(publishedAt, video.publishedAt)
        assertNull(video.thumbnailUrl)
        assertEquals(video, video.copy())
        assertEquals(video.hashCode(), video.copy().hashCode())
        assertNotEquals(video, video.copy(thumbnailUrl = "https://img.example/1.jpg"))
        assertTrue(video.toString().contains("video-1"))
    }
}
