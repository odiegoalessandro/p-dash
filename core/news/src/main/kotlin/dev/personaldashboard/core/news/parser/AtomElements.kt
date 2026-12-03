package dev.personaldashboard.core.news.parser

/** Local-name/namespace matching for Atom 1.0 and Media RSS elements. */
internal object AtomElements {
    fun isAtomText(local: String, namespace: String?, element: String): Boolean =
        local.equals(element, ignoreCase = true) && isAtomNamespace(namespace)

    fun isMediaDescription(local: String, namespace: String?): Boolean =
        local.equals(ELEMENT_DESCRIPTION, ignoreCase = true) && namespace == MEDIA_NAMESPACE

    fun isContentEncoded(local: String, namespace: String?): Boolean =
        local.equals(ELEMENT_ENCODED, ignoreCase = true) && namespace == CONTENT_NAMESPACE

    fun isAtomLink(kind: FeedKind, local: String, namespace: String?): Boolean =
        kind == FeedKind.ATOM &&
            local.equals(ELEMENT_LINK, ignoreCase = true) &&
            isAtomNamespace(namespace)

    private fun isAtomNamespace(namespace: String?): Boolean =
        namespace == null || namespace == ATOM_NAMESPACE
}
