package dev.personaldashboard.core.news.parser

/** Local-name/namespace matching for RSS 2.0 and RSS 1.0 (RDF) elements. */
internal object RssElements {
    fun isItem(kind: FeedKind, local: String): Boolean =
        if (kind == FeedKind.ATOM) {
            local.equals(ELEMENT_ENTRY, ignoreCase = true)
        } else {
            local.equals(ELEMENT_ITEM, ignoreCase = true)
        }

    fun isSourceTitle(local: String, depth: Int): Boolean =
        depth <= SOURCE_TITLE_DEPTH && local.equals(ELEMENT_TITLE, ignoreCase = true)

    fun isTitle(local: String, namespace: String?): Boolean =
        local.equals(ELEMENT_TITLE, ignoreCase = true) &&
            (namespace == null || namespace == ATOM_NAMESPACE)

    fun isGuid(local: String): Boolean = local.equals(ELEMENT_GUID, ignoreCase = true)

    fun isPubDate(local: String): Boolean =
        local.equals(ELEMENT_PUB_DATE, ignoreCase = true)

    fun isDcDate(local: String, namespace: String?): Boolean =
        local.equals(ELEMENT_DATE, ignoreCase = true) && namespace == DC_NAMESPACE

    fun isDescription(local: String, namespace: String?): Boolean =
        local.equals(ELEMENT_DESCRIPTION, ignoreCase = true) &&
            namespace != MEDIA_NAMESPACE &&
            namespace != ATOM_NAMESPACE

    fun isRssLink(kind: FeedKind, local: String): Boolean =
        kind != FeedKind.ATOM && local.equals(ELEMENT_LINK, ignoreCase = true)
}
