# Spec: `:core:network` — Shared HTTP Foundation

Status: research complete (read-only). No implementation code in this document beyond usage examples.

Scope: a shared Android/Kotlin library (`:core:network`) used by every integration module, providing
a configured OkHttp client, a Retrofit instance, a pluggable `AccessTokenProvider` seam, HTTPS-only
enforcement, and MockWebServer contract testing. All version facts below were checked against
Maven Central metadata and upstream release notes/changelogs; items that could not be confirmed
from primary sources are marked **[unconfirmed]**.

---

## Versions & coordinates

Gradle version catalog pins (from `gradle/libs.versions.toml`):

| Catalog entry | Version |
|---|---|
| `agp` | 9.5.3 |
| `kotlin` | 2.2.10 |
| `kotlinxSerializationCore` (serialization plugin/core) | 1.11.0 |
| `retrofit` | 3.0.0 |
| `okhttp` | 5.3.2 |
| `loggingInterceptor` | 5.3.2 |

Proposed dependency coordinates (all confirmed to exist at the pinned versions on Maven Central):

```kotlin
// Retrofit + converter
implementation("com.squareup.retrofit2:retrofit:3.0.0")
implementation("com.squareup.retrofit2:converter-kotlinx-serialization:3.0.0")

// OkHttp
implementation("com.squareup.okhttp3:okhttp:5.3.2")
implementation("com.squareup.okhttp3:logging-interceptor:5.3.2")

// Serialization runtime (must match the serialization plugin line)
implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.11.0")

// Contract tests (JUnit 4 is the project's test stack)
testImplementation("com.squareup.okhttp3:mockwebserver3-junit4:5.3.2")
```

Notes on coordinates:
- Converter artifact is `com.squareup.retrofit2:converter-kotlinx-serialization` (confirmed at 3.0.0;
  published versions include 2.10.0, 2.11.0, 2.12.0, 3.0.0).
- MockWebServer artifact is `mockwebserver3` family. Use `mockwebserver3-junit4` for JUnit 4.
  The legacy `com.squareup.okhttp3:mockwebserver` artifact is **obsolete** (see Risks).
- OkHttp 5.x publishes `okhttp` plus a JVM-specific `okhttp-jvm`; Gradle module metadata selects the
  right variant automatically for an Android library. Do not pin `okhttp-jvm` directly.

Latest published versions at time of research (for awareness, not necessarily what we take):
Retrofit `3.0.0`; OkHttp / logging-interceptor / mockwebserver3 `5.5.1`; kotlinx-serialization-json `1.13.0`.
The project intentionally pins the lower versions above.

---

## Retrofit setup

### Confirmed API

Retrofit 3.0.0 is a stable release (`## [3.0.0] - 2025-05-15`). It is source/binary forward-compatible
with 2.x. Requires minimum Java 8+ or Android API 21+ (satisfied by minSdk 29).

The converter package is `retrofit2.converter.kotlinx.serialization`, exposing `asConverterFactory`:

```kotlin
package retrofit2.converter.kotlinx.serialization
import okhttp3.MediaType

@JvmName("create")
fun StringFormat.asConverterFactory(contentType: MediaType): Converter.Factory

@JvmName("create")
fun BinaryFormat.asConverterFactory(contentType: MediaType): Converter.Factory
```

`Json` is a `StringFormat`, so the `StringFormat` overload applies. The parameter is `okhttp3.MediaType`
(not an Android `MediaType`), so build it with `toMediaType()`.

### Usage

```kotlin
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json

val json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

val retrofit = Retrofit.Builder()
    .baseUrl("https://example.com/")
    .client(okHttpClient)
    .addConverterFactory(
        json.asConverterFactory("application/json; charset=utf-8".toMediaType())
    )
    .build()
```

Important: Retrofit 3.0.0 transitively depends on **OkHttp 4.12.0**. The project pins OkHttp 5.3.2,
which overrides that transitive version via normal Gradle conflict resolution (5.3.2 > 4.12.0). Verify
`./gradlew :core:network:dependencies` resolves `okhttp` to 5.3.2.

---

## OkHttp setup

### Confirmed facts

- OkHttp 5.x supports Android 5.0+ (API 21+) and Java 8+ — compatible with minSdk 29.
- 5.0.0 shipped 2025-07-02; 5.3.2 shipped 2025-11-18. 5.3.2 is a stable release, though not the
  newest (5.5.1 is latest). The 5.x line is the current major.
- `HttpLoggingInterceptor` has `redactHeader(name)` and **`redactQueryParams(vararg name)`** (the latter
  added in 5.0.0-alpha.13). Redacted values are replaced with `██`. `BASIC` level logs
  `--> METHOD <redacted URL>`, so query-string secrets are covered by `redactQueryParams`.

### Client construction (timeouts + HTTPS-only + redaction)

```kotlin
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit

val logging = HttpLoggingInterceptor().apply {
    level = if (BuildConfig.DEBUG) {
        HttpLoggingInterceptor.Level.BASIC  // never BODY in release-influenced paths
    } else {
        HttpLoggingInterceptor.Level.NONE
    }
    // Never log credentials, even at BASIC (query redaction applies to the logged URL)
    redactHeader("Authorization")
    redactHeader("Cookie")
    redactHeader("Set-Cookie")
    redactQueryParams("token", "access_token", "api_key", "key", "secret")
}

val okHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .callTimeout(60, TimeUnit.SECONDS)
    // HTTPS-only: restrict to TLS specs, excluding ConnectionSpec.CLEARTEXT
    .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
    .addInterceptor(logging)
    .addInterceptor(AccessTokenInterceptor(tokenProvider))
    .build()
```

### Access token seam

`AccessTokenProvider` is a `fun interface` the app provides (no dependency on the auth module):

```kotlin
fun interface AccessTokenProvider {
    /** Blocking or suspend-free token fetch; return null to send an unauthenticated request. */
    fun accessToken(): String?
}

class AccessTokenInterceptor(
    private val provider: AccessTokenProvider,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = provider.accessToken()
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}
```

### HTTPS-only enforcement (defense in depth)

Two independent layers are required:

1. **OkHttp `connectionSpecs`** — include only `MODERN_TLS` (and optionally `COMPATIBLE_TLS`); omit
   `CLEARTEXT`. This makes the client refuse `http://` URLs. Per OkHttp docs, `MODERN_TLS` is the
   default and `CLEARTEXT` must be explicitly added to allow plaintext.
2. **Android Network Security Config** (in the app module, since `:core:network` is a library):

   ```xml
   <!-- res/xml/network_security_config.xml -->
   <network-security-config>
       <base-config cleartextTrafficPermitted="false" />
   </network-security-config>
   ```

   ```xml
   <!-- AndroidManifest.xml of the app -->
   <application android:networkSecurityConfig="@xml/network_security_config" ...>
   ```

   Facts: cleartext is allowed by default up to API 27 and denied from API 28+; the explicit
   `<base-config cleartextTrafficPermitted="false">` makes this intentional. `android:usesCleartextTraffic`
   is deprecated/ignored for target API 38+ and is overridden by a Network Security Config, so prefer
   the config file.

---

## Serialization config

kotlinx.serialization `Json` flags, defaults confirmed from official docs:

| Flag | Default | Our value | Rationale |
|---|---|---|---|
| `ignoreUnknownKeys` | `false` | `true` | Third-party feeds/APIs add fields without notice; decoding must not fail. |
| `explicitNulls` | `true` | `false` | Omit `null` properties when encoding requests. Docs warn encode/decode can become asymmetrical — acceptable here. Per-class alternative: `@JsonIgnoreUnknownKeys`. |
| `coerceInputValues` | `false` | `true` | Decoding-only: maps `null` to defaults for non-nullable props and unknown enums to defaults. |

```kotlin
val json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}
```

Caveat: `coerceInputValues` only substitutes an enum's default when the property has a default and,
for nullable enums, `explicitNulls = false` — otherwise an unknown enum still throws. For strictness we
may apply `ignoreUnknownKeys` globally and `coerceInputValues` per-source rather than globally, since it
can mask genuine schema drift.

---

## MockWebServer contract-testing setup

### Confirmed API (OkHttp 5 / `mockwebserver3`)

Packages changed from OkHttp 4's `okhttp3.mockwebserver` to `mockwebserver3`. Key types:
`mockwebserver3.MockWebServer` (`Closeable`, `start()`, `url(path)`, `enqueue()`, `takeRequest()`,
`close()`), `mockwebserver3.MockResponse` (**immutable**; construct or use `MockResponse.Builder`),
`mockwebserver3.RecordedRequest`, and the JUnit 4 rule `mockwebserver3.junit4.MockWebServerRule`
(exposes `.server: MockWebServer`, shuts down automatically).

### JUnit 4 test snippet

```kotlin
import mockwebserver3.MockResponse
import mockwebserver3.junit4.MockWebServerRule
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

class WeatherApiContractTest {

    @JvmField
    @Rule
    val serverRule = MockWebServerRule()

    @Test
    fun `sends bearer token and parses json`() {
        serverRule.server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/json; charset=utf-8")
                .body("""{"temperature": 21.5}""")
                .build()
        )

        // Test-only client: localhost MockWebServer serves http://, so a production
        // HTTPS-only client would reject it. Use a permissive test client here.
        val client = OkHttpClient.Builder().build()
        val request = Request.Builder()
            .url(serverRule.server.url("/weather"))
            .header("Authorization", "Bearer test-token")
            .build()

        client.newCall(request).execute().use { response ->
            assertEquals(200, response.code)
        }

        val recorded = serverRule.server.takeRequest()
        assertEquals("/weather", recorded.url.encodedPath)
        assertNotNull(recorded.headers["Authorization"])
    }
}
```

Notes:
- `MockResponse` is immutable in OkHttp 5 — mutate via `newBuilder()`; do not expect setters.
- `RecordedRequest.body` is now a nullable `ByteString` (was a `Buffer`).
- For a manually managed server: `val server = MockWebServer(); server.start(); ...; server.close()`.
- Test the production client builder by parameterizing the base URL / failing if `CLEARTEXT` is
  configured, rather than feeding `http://localhost` through the HTTPS-only client.

---

## Risks / notes

1. **kotlinx-serialization 1.11.0 is built with Kotlin 2.3.20**, while the project pins Kotlin 2.2.10.
   Its POM requires `kotlin-stdlib 2.3.20` (1.10.0 required 2.3.0) and carries Kotlin metadata
   version 2.3.0. Per the official metadata rule, a compiler reads metadata up to one minor ahead, so
   Kotlin 2.2.x *should* consume 2.3.0 metadata; however, this specific combination is **not explicitly
   guaranteed** by upstream — **[unconfirmed]**. Verify with an actual compile of `:core:network`, and be
   aware Gradle will upgrade `kotlin-stdlib` to 2.3.20 unless constrained. If it fails, either constrain
   stdlib or drop to `kotlinx-serialization-json` 1.10.x. This is the single highest-risk version edge.
2. **Transitive stdlib resolution.** Retrofit 3.0.0 pulls `kotlin-stdlib 2.1.21`; OkHttp 5.3.2 pulls
   `2.2.21`; serialization 1.11.0 pulls `2.3.20`. Highest wins → stdlib 2.3.20. Consider a resolution
   constraint if Kotlin 2.2.10 compatibility issues appear.
3. **Retrofit pins OkHttp 4.12.0 transitively**; our 5.3.2 wins. Confirm in the dependency report. Mixed
   OkHttp 4/5 on the classpath would break.
4. **HTTPS-only vs MockWebServer.** Enforcing `connectionSpecs` without `CLEARTEXT` blocks MockWebServer's
   default `http://localhost`. Tests must use a permissive test client or MockWebServer HTTPS. Do not
   weaken the production client for tests.
5. **`usesCleartextTraffic` is not sufficient.** It is deprecated/ignored for target API 38+ and ignored
   when a Network Security Config exists. Use the config file; keep `connectionSpecs` as the layered guard.
6. **Legacy `okhttp3.mockwebserver` is obsolete** (depends on JUnit 4, deprecated). Use `mockwebserver3*`
   and its new package names, or the code will not compile against OkHttp 5 idioms.
7. **No known documented incompatibility** with minSdk 29 (OkHttp needs 21+) or AGP 9.5.3 for a plain
   JVM/Android library — **[unconfirmed as "proven safe"]**, merely "no documented conflict found".
8. **Logging levels.** Never enable `BODY` on requests carrying tokens; `redactHeader`/`redactQueryParams`
   cover URL and headers but not a token echoed in a JSON body. Prefer `BASIC`.
9. **OkHttp 5.5.1 / serializer 1.13.0 exist but are intentionally not taken**; staying on the pinned
   5.3.2 / 1.11.0 avoids unreviewed churn. Re-evaluate deliberately, not via transitive upgrades.

---

## Sources

- Retrofit releases (Maven Central metadata + changelog):
  - https://repo1.maven.org/maven2/com/squareup/retrofit2/retrofit/maven-metadata.xml
  - https://repo1.maven.org/maven2/com/squareup/retrofit2/converter-kotlinx-serialization/maven-metadata.xml
  - https://raw.githubusercontent.com/square/retrofit/trunk/CHANGELOG.md
- Retrofit converter source (`asConverterFactory`, `okhttp3.MediaType`):
  - https://raw.githubusercontent.com/square/retrofit/trunk/retrofit-converters/kotlinx-serialization/src/main/java/retrofit2/converter/kotlinx/serialization/Factory.kt
- OkHttp changelog (5.0.0 artifact table, 5.3.2 entry, MockWebServer breaking changes):
  - https://raw.githubusercontent.com/square/okhttp/master/CHANGELOG.md
- OkHttp MockWebServer README and `mockwebserver3` API:
  - https://github.com/square/okhttp/tree/master/mockwebserver
- OkHttp HTTPS / connection specs docs:
  - https://lysine.dev/okhttp/features/https/
- OkHttp `HttpLoggingInterceptor` source at tag `parent-5.3.2` (`redactHeader`, `redactQueryParams`, `redactUrl`):
  - https://raw.githubusercontent.com/square/okhttp/parent-5.3.2/okhttp-logging-interceptor/src/main/kotlin/okhttp3/logging/HttpLoggingInterceptor.kt
- OkHttp Maven Central metadata (okhttp, logging-interceptor, mockwebserver3-junit4):
  - https://repo1.maven.org/maven2/com/squareup/okhttp3/okhttp/maven-metadata.xml
  - https://repo1.maven.org/maven2/com/squareup/okhttp3/mockwebserver3-junit4/maven-metadata.xml
- Android Network Security Config / cleartext policy:
  - https://developer.android.com/training/articles/security-config
  - https://developer.android.com/reference/android/R.attr#usesCleartextTraffic
- kotlinx.serialization Json configuration (`ignoreUnknownKeys`, `explicitNulls`, `coerceInputValues`):
  - https://kotlinlang.org/docs/serialization-json-configuration.html
  - https://kotlinlang.org/api/kotlinx.serialization/kotlinx-serialization-json/kotlinx.serialization.json/-json-builder/
- kotlinx.serialization release v1.11.0 (built on Kotlin 2.3.20):
  - https://github.com/Kotlin/kotlinx.serialization/releases/tag/v1.11.0
  - https://repo1.maven.org/maven2/org/jetbrains/kotlinx/kotlinx-serialization-json-jvm/1.11.0/kotlinx-serialization-json-jvm-1.11.0.pom
- Kotlin metadata forward-compatibility (one minor ahead):
  - https://kotlinlang.org/docs/metadata-jvm.html
