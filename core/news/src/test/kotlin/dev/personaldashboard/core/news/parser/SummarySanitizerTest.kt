package dev.personaldashboard.core.news.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SummarySanitizerTest {
    @Test
    fun returnsEmptyForNullAndBlankInput() {
        assertEquals("", SummarySanitizer.sanitize(null))
        assertEquals("", SummarySanitizer.sanitize("   \n\t "))
    }

    @Test
    fun stripsHtmlTagsAndCdataMarkers() {
        val sanitized = SummarySanitizer.sanitize("<![CDATA[<p>Olá <b>mundo</b></p>]]>")

        assertEquals("Olá mundo", sanitized)
    }

    @Test
    fun decodesNamedAndNumericEntities() {
        val sanitized = SummarySanitizer.sanitize("A &amp; B &lt; C &#244; &#x41;")

        assertEquals("A & B < C ô A", sanitized)
    }

    @Test
    fun decodesPortugueseNamedEntities() {
        val sanitized = SummarySanitizer.sanitize("not&iacute;cia &ccedil;&atilde;o")

        assertEquals("notícia ção", sanitized)
    }

    @Test
    fun keepsUnknownEntitiesVerbatim() {
        val sanitized = SummarySanitizer.sanitize("valor &desconhecido; aqui")

        assertEquals("valor &desconhecido; aqui", sanitized)
    }

    @Test
    fun removesInvalidNumericReferences() {
        val sanitized = SummarySanitizer.sanitize("A &#x110000; B")

        assertEquals("A B", sanitized)
    }

    @Test
    fun normalizesNonBreakingSpacesAndWhitespace() {
        val sanitized = SummarySanitizer.sanitize("uma\u00A0frase   com\n\nespaços")

        assertEquals("uma frase com espaços", sanitized)
    }

    @Test
    fun truncatesToThreeHundredCharacters() {
        val sanitized = SummarySanitizer.sanitize("a".repeat(400))

        assertEquals(300, sanitized.length)
        assertTrue(sanitized.all { it == 'a' })
    }
}
