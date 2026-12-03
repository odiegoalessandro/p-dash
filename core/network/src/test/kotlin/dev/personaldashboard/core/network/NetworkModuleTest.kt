package dev.personaldashboard.core.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Optional

class NetworkModuleTest {

    private val json = NetworkModule.provideJson()

    @Test
    fun jsonIgnoresUnknownKeysAndAppliesDefaults() {
        val decoded = json.decodeFromString<JsonSample>("""{"name":"x","unknown":true}""")

        assertEquals(JsonSample(name = "x"), decoded)
    }

    @Test
    fun jsonCoercesUnknownEnumValuesToTheDefault() {
        val decoded = json.decodeFromString<JsonSample>("""{"name":"x","mode":"BOGUS"}""")

        assertEquals(Mode.OFF, decoded.mode)
    }

    @Test
    fun jsonDoesNotEmitNullValuedFields() {
        val encoded = json.encodeToString(NullableSample(name = null))

        assertFalse(encoded.contains("name"))
    }

    @Test
    fun clientIsProvidedWithoutAnAccessTokenProvider() {
        val client = NetworkModule.provideOkHttpClient(Optional.empty())

        assertTrue(client.connectionSpecs.none { !it.isTls })
        assertEquals(2, client.interceptors.size)
    }
}

@Serializable
private data class JsonSample(
    val name: String,
    val count: Int = 0,
    val mode: Mode = Mode.OFF,
)

@Serializable
private data class NullableSample(val name: String?)

@Serializable
private enum class Mode { OFF, ON }
