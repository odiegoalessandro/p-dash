package dev.personaldashboard.core.network

import okhttp3.ConnectionSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpsOnlyClientTest {

    private val client = NetworkModule.buildClient(null)

    @Test
    fun productionClientOnlyAllowsTlsConnections() {
        val specs = client.connectionSpecs

        assertTrue(specs.all { it.isTls })
        assertTrue(specs.contains(ConnectionSpec.MODERN_TLS))
        assertTrue(specs.contains(ConnectionSpec.COMPATIBLE_TLS))
    }

    @Test
    fun productionClientUsesBoundedTimeouts() {
        assertEquals(10_000, client.connectTimeoutMillis)
        assertEquals(30_000, client.readTimeoutMillis)
        assertEquals(30_000, client.writeTimeoutMillis)
        assertEquals(60_000, client.callTimeoutMillis)
    }
}
