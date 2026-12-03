package dev.personaldashboard.core.news.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RssFeedParserTest {
    private val parser = RssFeedParser()

    @Test
    fun parsesRssChannelAndItems() {
        val result = parser.parse(RSS_DOCUMENT, BASE_URL)

        val feed = (result as FeedParseResult.Success).feed
        assertEquals("Canal", feed.sourceTitle)
        assertEquals(2, feed.items.size)

        val first = feed.items[0]
        assertEquals("guid-1", first.identity)
        assertEquals("Primeira", first.title)
        assertEquals("https://example.com/a", first.link)
        assertEquals("Resumo & mais", first.summary)
        assertEquals(Instant.parse("2006-01-02T18:04:05Z"), first.publishedAt)
    }

    @Test
    fun resolvesRelativeLinksAgainstTheFeedUrl() {
        val result = parser.parse(RSS_DOCUMENT, BASE_URL)

        val relative = (result as FeedParseResult.Success).feed.items[1]
        assertEquals("guid-2", relative.identity)
        assertEquals("https://example.com/b", relative.link)
        assertNull(relative.publishedAt)
    }

    @Test
    fun rejectsDoctypeBeforeParsing() {
        val documents = listOf(
            XXE_DOCUMENT,
            BILLION_LAUGHS_DOCUMENT,
            "<?xml?><!doctype rss [<!ENTITY x 'y'>]><rss/>",
        )
        for (document in documents) {
            assertEquals(FeedParseResult.DoctypeRejected, parser.parse(document, BASE_URL))
        }
    }

    @Test
    fun reportsMalformedXml() {
        val result = parser.parse("<rss><channel></rss>", BASE_URL)

        assertEquals(FeedParseResult.InvalidXml, result)
    }

    @Test
    fun reportsUnsupportedRootElement() {
        val result = parser.parse("<html><body><p>not a feed</p></body></html>", BASE_URL)

        assertEquals(FeedParseResult.UnsupportedFormat, result)
    }

    @Test
    fun skipsItemsWithoutIdentity() {
        val document = """
            <rss version="2.0"><channel><title>Feed</title>
              <item><title>Sem identidade</title><link></link></item>
            </channel></rss>
        """.trimIndent()

        val feed = (parser.parse(document, BASE_URL) as FeedParseResult.Success).feed
        assertTrue(feed.items.isEmpty())
    }

    @Test
    fun skipsItemsWithoutTitleOrLink() {
        val document = """
            <rss version="2.0"><channel><title>Feed</title>
              <item><guid>apenas-id</guid></item>
            </channel></rss>
        """.trimIndent()

        val feed = (parser.parse(document, BASE_URL) as FeedParseResult.Success).feed
        assertTrue(feed.items.isEmpty())
    }

    @Test
    fun prefersMediaDescriptionOverDescription() {
        val document = """
            <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
              <channel><title>Feed</title>
                <item>
                  <guid>g</guid><title>T</title><link>https://example.com/t</link>
                  <description>Descrição simples</description>
                  <media:description>Descrição de mídia</media:description>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val item = (parser.parse(document, BASE_URL) as FeedParseResult.Success).feed.items.single()
        assertEquals("Descrição de mídia", item.summary)
    }

    @Test
    fun fallsBackToContentEncoded() {
        val document = """
            <rss version="2.0" xmlns:content="http://purl.org/rss/1.0/modules/content/">
              <channel><title>Feed</title>
                <item>
                  <guid>g</guid><title>T</title><link>https://example.com/t</link>
                  <content:encoded><![CDATA[<p>Conteúdo</p>]]></content:encoded>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val item = (parser.parse(document, BASE_URL) as FeedParseResult.Success).feed.items.single()
        assertEquals("Conteúdo", item.summary)
    }

    @Test
    fun parsesAtomEntries() {
        val document = """
            <feed xmlns="http://www.w3.org/2005/Atom">
              <title>Atom Canal</title>
              <entry>
                <id>urn:uuid:1</id>
                <title>Notícia</title>
                <link rel="alternate" href="/noticia"/>
                <summary>Resumo Atom</summary>
                <published>2026-01-02T15:00:00Z</published>
              </entry>
            </feed>
        """.trimIndent()

        val feed = (parser.parse(document, BASE_URL) as FeedParseResult.Success).feed
        assertEquals("Atom Canal", feed.sourceTitle)
        val entry = feed.items.single()
        assertEquals("urn:uuid:1", entry.identity)
        assertEquals("Notícia", entry.title)
        assertEquals("https://example.com/noticia", entry.link)
        assertEquals("Resumo Atom", entry.summary)
        assertEquals(Instant.parse("2026-01-02T15:00:00Z"), entry.publishedAt)
    }

    @Test
    fun atomUsesUpdatedWhenPublishedIsMissing() {
        val document = """
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <id>urn:1</id><title>T</title>
                <link href="https://example.com/t"/>
                <updated>2026-01-02T15:00:00Z</updated>
              </entry>
            </feed>
        """.trimIndent()

        val entry = (parser.parse(document, BASE_URL) as FeedParseResult.Success).feed.items.single()
        assertEquals(Instant.parse("2026-01-02T15:00:00Z"), entry.publishedAt)
    }

    @Test
    fun parsesRdfItemsWithDcDate() {
        val document = """
            <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#"
                     xmlns="http://purl.org/rss/1.0/"
                     xmlns:dc="http://purl.org/dc/elements/1.1/">
              <channel><title>RDF Canal</title></channel>
              <item rdf:about="https://example.com/1">
                <title>Item RDF</title>
                <link>https://example.com/1</link>
                <dc:date>2026-01-02T15:00:00Z</dc:date>
              </item>
            </rdf:RDF>
        """.trimIndent()

        val feed = (parser.parse(document, BASE_URL) as FeedParseResult.Success).feed
        assertEquals("RDF Canal", feed.sourceTitle)
        val item = feed.items.single()
        assertEquals("https://example.com/1", item.identity)
        assertEquals(Instant.parse("2026-01-02T15:00:00Z"), item.publishedAt)
    }

    @Test
    fun appliesXmlBaseToRelativeLinks() {
        val document = """
            <rss version="2.0" xml:base="https://cdn.example.com/feeds/">
              <channel><title>Feed</title>
                <item xml:base="items/">
                  <guid>g</guid><title>T</title><link>a.html</link>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val item = (parser.parse(document, BASE_URL) as FeedParseResult.Success).feed.items.single()
        assertEquals("https://cdn.example.com/feeds/items/a.html", item.link)
    }

    @Test
    fun capsTheItemCountAtTwoHundred() {
        val items = (1..MAX_ITEMS + 5).joinToString(separator = "") { index ->
            "<item><guid>g$index</guid><title>T$index</title><link>https://example.com/$index</link></item>"
        }
        val document = "<rss version=\"2.0\"><channel><title>Feed</title>$items</channel></rss>"

        val feed = (parser.parse(document, BASE_URL) as FeedParseResult.Success).feed
        assertEquals(MAX_ITEMS, feed.items.size)
    }

    @Test
    fun toleratesAnEmptyDocumentBase() {
        val item = (parser.parse(RSS_DOCUMENT, null) as FeedParseResult.Success).feed.items[1]
        assertEquals("/b", item.link)
    }

    private companion object {
        const val BASE_URL = "https://example.com/feed.xml"

        const val RSS_DOCUMENT = """
            <rss version="2.0">
              <channel>
                <title>Canal</title>
                <item>
                  <title>Primeira</title>
                  <link>https://example.com/a</link>
                  <guid>guid-1</guid>
                  <description>&lt;p&gt;Resumo &amp;amp; mais&lt;/p&gt;</description>
                  <pubDate>Mon, 02 Jan 2006 15:04:05 -0300</pubDate>
                </item>
                <item>
                  <title>Relativa</title>
                  <link>/b</link>
                  <guid>guid-2</guid>
                  <description>sem data</description>
                </item>
              </channel>
            </rss>
        """

        const val XXE_DOCUMENT = """
            <?xml version="1.0"?>
            <!DOCTYPE rss [<!ENTITY xxe SYSTEM "file:///etc/passwd">]>
            <rss version="2.0"><channel><title>&xxe;</title></channel></rss>
        """

        const val BILLION_LAUGHS_DOCUMENT = """
            <?xml version="1.0"?>
            <!DOCTYPE rss [
              <!ENTITY a "aaaaaaaaaa">
              <!ENTITY b "&a;&a;&a;&a;&a;&a;&a;&a;&a;&a;">
              <!ENTITY c "&b;&b;&b;&b;&b;&b;&b;&b;&b;&b;">
            ]>
            <rss version="2.0"><channel><title>&c;</title></channel></rss>
        """
    }
}
