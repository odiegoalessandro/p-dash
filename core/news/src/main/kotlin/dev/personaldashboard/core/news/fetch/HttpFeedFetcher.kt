package dev.personaldashboard.core.news.fetch

import dev.personaldashboard.core.network.ApiFailure
import dev.personaldashboard.core.network.toApiFailure
import dev.personaldashboard.core.news.model.NewsFailureKind
import dev.personaldashboard.core.news.parser.DOCTYPE_MARKER
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.Charset

/**
 * Streams a feed through the shared [OkHttpClient], aborting past [MAX_BODY_BYTES]
 * and rejecting `<!DOCTYPE` before any parser sees the payload. Redirects follow
 * OkHttp's defaults and the final URL becomes the base for relative links.
 */
internal class HttpFeedFetcher(private val client: OkHttpClient) : FeedFetcher {
    override suspend fun fetch(url: String): FeedFetchResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .header(ACCEPT_HEADER, ACCEPT_VALUE)
                .get()
                .build()
            client.newCall(request).execute().use { response -> handleResponse(response) }
        } catch (e: IOException) {
            FeedFetchResult.HttpError(e.toApiFailure().toNewsFailureKind())
        } catch (_: IllegalArgumentException) {
            FeedFetchResult.HttpError(NewsFailureKind.UNEXPECTED)
        }
    }

    private fun handleResponse(response: Response): FeedFetchResult {
        val bytes = if (response.isSuccessful) readCapped(response.body) else null
        return when {
            !response.isSuccessful ->
                FeedFetchResult.HttpError(ApiFailure.fromHttpStatus(response.code).toNewsFailureKind())
            bytes == null -> FeedFetchResult.PayloadTooLarge
            containsDoctype(bytes) -> FeedFetchResult.DoctypeRejected
            bytes.isEmpty() -> FeedFetchResult.EmptyBody
            else -> success(response, bytes)
        }
    }

    private fun success(response: Response, bytes: ByteArray): FeedFetchResult {
        val charset = detectCharset(response.body.contentType()?.charset(), bytes)
        val xml = stripBom(String(bytes, charset))
        return FeedFetchResult.Success(xml, response.request.url.toString())
    }

    private fun readCapped(body: ResponseBody): ByteArray? =
        if (body.contentLength() > MAX_BODY_BYTES) {
            null
        } else {
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(BUFFER_SIZE)
            val overflowed = body.byteStream().use { input -> copyUntilFull(input, output, buffer) }
            if (overflowed) null else output.toByteArray()
        }

    private fun copyUntilFull(
        input: InputStream,
        output: ByteArrayOutputStream,
        buffer: ByteArray,
    ): Boolean {
        while (true) {
            val read = input.read(buffer)
            if (read < 0) return false
            if (output.size() + read > MAX_BODY_BYTES) return true
            output.write(buffer, 0, read)
        }
    }
}

private const val MAX_BODY_BYTES = 5 * 1024 * 1024
private const val BUFFER_SIZE = 8 * 1024
private const val XML_PROBE_LIMIT = 256
private const val ACCEPT_HEADER = "Accept"
private const val ACCEPT_VALUE =
    "application/rss+xml, application/atom+xml, application/xml;q=0.9, " +
        "text/xml;q=0.8, */*;q=0.5"
private const val BOM_CHAR = '\uFEFF'

private val XML_ENCODING_REGEX =
    Regex("""encoding\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)

private fun containsDoctype(bytes: ByteArray): Boolean =
    String(bytes, Charsets.ISO_8859_1).contains(DOCTYPE_MARKER, ignoreCase = true)

private fun detectCharset(headerCharset: Charset?, bytes: ByteArray): Charset =
    headerCharset ?: declaredCharset(bytes) ?: Charsets.UTF_8

private fun declaredCharset(bytes: ByteArray): Charset? {
    val probe = String(bytes, 0, minOf(bytes.size, XML_PROBE_LIMIT), Charsets.ISO_8859_1)
    val declared = XML_ENCODING_REGEX.find(probe)?.groupValues?.getOrNull(1) ?: return null
    return runCatching { Charset.forName(declared) }.getOrNull()
}

private fun stripBom(text: String): String =
    if (text.startsWith(BOM_CHAR)) text.substring(1) else text

internal fun ApiFailure.toNewsFailureKind(): NewsFailureKind = when (this) {
    ApiFailure.Unauthorized -> NewsFailureKind.UNAUTHORIZED
    ApiFailure.Forbidden -> NewsFailureKind.FORBIDDEN
    ApiFailure.NotFound -> NewsFailureKind.NOT_FOUND
    ApiFailure.Timeout -> NewsFailureKind.TIMEOUT
    is ApiFailure.RateLimited -> NewsFailureKind.RATE_LIMITED
    is ApiFailure.ServerError -> NewsFailureKind.SERVER
    ApiFailure.NetworkUnavailable -> NewsFailureKind.CONNECTIVITY
    ApiFailure.MalformedResponse -> NewsFailureKind.MALFORMED_XML
    is ApiFailure.Unexpected -> NewsFailureKind.UNEXPECTED
}
