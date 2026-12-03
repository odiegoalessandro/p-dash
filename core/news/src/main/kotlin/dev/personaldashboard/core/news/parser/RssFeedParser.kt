package dev.personaldashboard.core.news.parser

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory
import java.io.IOException
import java.io.StringReader
import java.net.URI

/**
 * Safe pull-parser implementation for RSS 2.0, RSS 1.0 (RDF) and Atom 1.0.
 *
 * Security: uses `XmlPullParserFactory` (not `android.util.Xml`), disables
 * DOCDECL processing (validation is off by default and Android's parser rejects
 * explicitly disabling it), rejects any document containing `<!DOCTYPE` and
 * never defines entity replacements. The item count is capped to bound memory.
 */
internal class RssFeedParser : FeedParser {
    override fun parse(xml: String, baseUrl: String?): FeedParseResult {
        if (xml.contains(DOCTYPE_MARKER, ignoreCase = true)) {
            return FeedParseResult.DoctypeRejected
        }
        return try {
            parseDocument(xml, documentBase(baseUrl))
        } catch (_: XmlPullParserException) {
            FeedParseResult.InvalidXml
        } catch (_: IOException) {
            FeedParseResult.InvalidXml
        }
    }

    private fun parseDocument(xml: String, documentBase: URI?): FeedParseResult {
        val parser = newParser(xml)
        val kind = detectKind(parser) ?: return FeedParseResult.UnsupportedFormat
        val sourceBase = resolveBase(documentBase, parser.getAttributeValue(XML_NAMESPACE, XML_BASE))
        return FeedParseResult.Success(parseFeed(parser, kind, sourceBase))
    }

    private fun detectKind(parser: XmlPullParser): FeedKind? {
        var event = parser.eventType
        while (event != XmlPullParser.START_TAG) {
            if (event == XmlPullParser.END_DOCUMENT) return null
            event = parser.next()
        }
        return kindFor(parser)
    }

    private fun parseFeed(parser: XmlPullParser, kind: FeedKind, documentBase: URI?): ParsedFeed {
        var sourceTitle: String? = null
        val items = mutableListOf<ParsedFeedItem>()
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                val local = localName(parser)
                val base = resolveBase(documentBase, parser.getAttributeValue(XML_NAMESPACE, XML_BASE))
                when {
                    RssElements.isItem(kind, local) -> consumeItem(parser, kind, base, items)
                    sourceTitle == null && RssElements.isSourceTitle(local, parser.depth) ->
                        sourceTitle = collectText(parser).trim()
                }
            }
            event = parser.next()
        }
        return ParsedFeed(sourceTitle.orEmpty(), items)
    }

    private fun consumeItem(
        parser: XmlPullParser,
        kind: FeedKind,
        base: URI?,
        items: MutableList<ParsedFeedItem>,
    ) {
        if (items.size < MAX_ITEMS) {
            parseItem(parser, kind, base)?.let(items::add)
        } else {
            skipElement(parser)
        }
    }

    private fun parseItem(parser: XmlPullParser, kind: FeedKind, parentBase: URI?): ParsedFeedItem? {
        val itemDepth = parser.depth
        val fields = ItemFields()
        fields.rdfAbout = parser.getAttributeValue(RDF_NAMESPACE, RDF_ABOUT)
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.END_TAG && parser.depth == itemDepth) {
                return fields.toItem(kind)
            }
            if (event == XmlPullParser.START_TAG) {
                val elementBase = resolveBase(parentBase, parser.getAttributeValue(XML_NAMESPACE, XML_BASE))
                captureField(parser, kind, elementBase, fields)
            }
            event = parser.next()
        }
        return fields.toItem(kind)
    }

    private fun captureField(
        parser: XmlPullParser,
        kind: FeedKind,
        elementBase: URI?,
        fields: ItemFields,
    ) {
        val local = localName(parser)
        val namespace = namespaceOf(parser)
        when {
            RssElements.isTitle(local, namespace) -> fields.title = collectText(parser)
            RssElements.isGuid(local) -> fields.guid = collectText(parser)
            RssElements.isPubDate(local) -> fields.pubDate = collectText(parser)
            RssElements.isDcDate(local, namespace) -> fields.dcDate = collectText(parser)
            AtomElements.isAtomText(local, namespace, ATOM_SUBTITLE) ->
                fields.atomSubtitle = collectText(parser)
            AtomElements.isMediaDescription(local, namespace) ->
                fields.mediaDescription = collectText(parser)
            RssElements.isDescription(local, namespace) -> fields.description = collectText(parser)
            AtomElements.isContentEncoded(local, namespace) ->
                fields.contentEncoded = collectText(parser)
            captureAtomText(parser, local, namespace, fields) -> Unit
            AtomElements.isAtomLink(kind, local, namespace) ->
                captureAtomLink(parser, elementBase, fields)
            RssElements.isRssLink(kind, local) ->
                fields.link = resolve(elementBase, collectText(parser))
            else -> skipElement(parser)
        }
    }

    private fun captureAtomText(
        parser: XmlPullParser,
        local: String,
        namespace: String?,
        fields: ItemFields,
    ): Boolean {
        val field = atomTextField(local, namespace) ?: return false
        val text = collectText(parser)
        when (field) {
            AtomTextField.SUMMARY -> fields.atomSummary = text
            AtomTextField.PUBLISHED -> fields.published = text
            AtomTextField.UPDATED -> fields.updated = text
            AtomTextField.ID -> fields.atomId = text
        }
        return true
    }

    private fun captureAtomLink(parser: XmlPullParser, elementBase: URI?, fields: ItemFields) {
        val rel = parser.getAttributeValue(null, LINK_REL)
        val href = parser.getAttributeValue(null, LINK_HREF)
        val isAlternate = rel.isNullOrBlank() || rel.equals(LINK_ALTERNATE, ignoreCase = true)
        if (isAlternate && !href.isNullOrBlank() && fields.link.isNullOrBlank()) {
            fields.link = resolve(elementBase, href)
        }
    }

    private fun collectText(parser: XmlPullParser): String {
        val targetDepth = parser.depth
        val text = StringBuilder()
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.TEXT, XmlPullParser.CDSECT, XmlPullParser.ENTITY_REF ->
                    text.append(parser.text)
                XmlPullParser.END_TAG -> if (parser.depth == targetDepth) break
                else -> Unit
            }
            event = parser.next()
        }
        return text.toString()
    }
}

internal enum class FeedKind {
    RSS,
    RDF,
    ATOM,
}

private enum class AtomTextField {
    SUMMARY,
    PUBLISHED,
    UPDATED,
    ID,
}

private fun atomTextField(local: String, namespace: String?): AtomTextField? = when {
    AtomElements.isAtomText(local, namespace, ATOM_SUMMARY) -> AtomTextField.SUMMARY
    AtomElements.isAtomText(local, namespace, ATOM_PUBLISHED) -> AtomTextField.PUBLISHED
    AtomElements.isAtomText(local, namespace, ATOM_UPDATED) -> AtomTextField.UPDATED
    AtomElements.isAtomText(local, namespace, ATOM_ID) -> AtomTextField.ID
    else -> null
}

private class ItemFields {
    var title: String? = null
    var link: String? = null
    var guid: String? = null
    var pubDate: String? = null
    var dcDate: String? = null
    var atomSubtitle: String? = null
    var atomSummary: String? = null
    var mediaDescription: String? = null
    var description: String? = null
    var contentEncoded: String? = null
    var published: String? = null
    var updated: String? = null
    var atomId: String? = null
    var rdfAbout: String? = null

    fun toItem(kind: FeedKind): ParsedFeedItem? {
        val identity = identity(kind)
        val cleanTitle = title?.trim().orEmpty()
        val cleanLink = link?.trim().orEmpty()
        val missingIdentity = identity.isNullOrBlank()
        val missingVisibility = cleanTitle.isBlank() && cleanLink.isBlank()
        return if (missingIdentity || missingVisibility) {
            null
        } else {
            ParsedFeedItem(
                identity = identity.orEmpty(),
                title = cleanTitle,
                summary = SummarySanitizer.sanitize(preferredSummary(kind)),
                link = cleanLink,
                publishedAt = FeedDateParser.parse(dateText(kind)),
            )
        }
    }

    private fun identity(kind: FeedKind): String? =
        if (kind == FeedKind.ATOM) {
            firstNonBlank(atomId, guid, link, rdfAbout)
        } else {
            firstNonBlank(guid, link, rdfAbout)
        }

    private fun dateText(kind: FeedKind): String? =
        if (kind == FeedKind.ATOM) {
            firstNonBlank(published, updated)
        } else {
            firstNonBlank(pubDate, dcDate)
        }

    private fun preferredSummary(kind: FeedKind): String? =
        if (kind == FeedKind.ATOM) {
            firstNonBlank(atomSubtitle, atomSummary, mediaDescription, description, contentEncoded)
        } else {
            firstNonBlank(atomSubtitle, mediaDescription, description, contentEncoded)
        }

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }?.trim()
}

private fun newParser(xml: String): XmlPullParser {
    val factory = XmlPullParserFactory.newInstance()
    factory.isNamespaceAware = true
    val parser = factory.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
    parser.setInput(StringReader(xml))
    return parser
}

private fun kindFor(parser: XmlPullParser): FeedKind? {
    val local = localName(parser)
    val namespace = namespaceOf(parser)
    return when {
        local.equals(ROOT_RSS, ignoreCase = true) -> FeedKind.RSS
        local.equals(ROOT_RDF, ignoreCase = true) -> FeedKind.RDF
        local.equals(ROOT_ATOM, ignoreCase = true) && isAtomDocument(namespace) -> FeedKind.ATOM
        else -> null
    }
}

private fun isAtomDocument(namespace: String?): Boolean =
    namespace == null || namespace == ATOM_NAMESPACE

private fun localName(parser: XmlPullParser): String = parser.name ?: ""

/* Android's KXmlParser reports "" for elements outside any namespace. */
private fun namespaceOf(parser: XmlPullParser): String? =
    parser.namespace?.takeIf { it.isNotEmpty() }

private fun skipElement(parser: XmlPullParser) {
    val targetDepth = parser.depth
    var event = parser.next()
    while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.END_TAG && parser.depth == targetDepth) return
        event = parser.next()
    }
}

private fun documentBase(baseUrl: String?): URI? =
    baseUrl?.let { value -> runCatching { URI(value) }.getOrNull() }

private fun resolveBase(parent: URI?, xmlBase: String?): URI? {
    val resolved = xmlBase?.trim()?.takeIf { it.isNotEmpty() }?.let { reference ->
        runCatching { (parent ?: URI("")).resolve(URI(reference)) }.getOrNull()
    }
    return resolved ?: parent
}

private fun resolve(base: URI?, reference: String?): String {
    val trimmed = reference?.trim().orEmpty()
    return if (trimmed.isEmpty() || base == null) {
        trimmed
    } else {
        runCatching { base.resolve(trimmed).toString() }.getOrDefault(trimmed)
    }
}
