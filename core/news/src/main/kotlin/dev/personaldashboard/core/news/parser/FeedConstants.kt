package dev.personaldashboard.core.news.parser

// Rejected before parsing; a DOCTYPE is the only way to declare entities, so
// banning it blocks XXE and entity-expansion payloads outright.
internal const val DOCTYPE_MARKER = "<!DOCTYPE"

internal const val ATOM_NAMESPACE = "http://www.w3.org/2005/Atom"
internal const val DC_NAMESPACE = "http://purl.org/dc/elements/1.1/"
internal const val MEDIA_NAMESPACE = "http://search.yahoo.com/mrss/"
internal const val CONTENT_NAMESPACE = "http://purl.org/rss/1.0/modules/content/"
internal const val RDF_NAMESPACE = "http://www.w3.org/1999/02/22-rdf-syntax-ns#"
internal const val XML_NAMESPACE = "http://www.w3.org/XML/1998/namespace"

internal const val XML_BASE = "base"
internal const val RDF_ABOUT = "about"

internal const val ROOT_RSS = "rss"
internal const val ROOT_RDF = "RDF"
internal const val ROOT_ATOM = "feed"

internal const val ELEMENT_ITEM = "item"
internal const val ELEMENT_ENTRY = "entry"
internal const val ELEMENT_TITLE = "title"
internal const val ELEMENT_GUID = "guid"
internal const val ELEMENT_PUB_DATE = "pubDate"
internal const val ELEMENT_DATE = "date"
internal const val ELEMENT_DESCRIPTION = "description"
internal const val ELEMENT_ENCODED = "encoded"
internal const val ELEMENT_LINK = "link"

internal const val ATOM_SUBTITLE = "subtitle"
internal const val ATOM_SUMMARY = "summary"
internal const val ATOM_PUBLISHED = "published"
internal const val ATOM_UPDATED = "updated"
internal const val ATOM_ID = "id"

internal const val LINK_REL = "rel"
internal const val LINK_HREF = "href"
internal const val LINK_ALTERNATE = "alternate"

internal const val MAX_ITEMS = 200
internal const val SOURCE_TITLE_DEPTH = 3
