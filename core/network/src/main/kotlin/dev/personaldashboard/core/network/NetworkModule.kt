package dev.personaldashboard.core.network

import dagger.BindsOptionalOf
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.Optional
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import javax.inject.Singleton

/**
 * The token seam stays unbound until the authentication module provides an
 * implementation, so the network module has no dependency on authorization.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class AccessTokenSeamModule {
    @BindsOptionalOf
    abstract fun accessTokenProvider(): AccessTokenProvider
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private const val CONNECT_TIMEOUT_SECONDS = 10L
    private const val READ_TIMEOUT_SECONDS = 30L
    private const val WRITE_TIMEOUT_SECONDS = 30L
    private const val CALL_TIMEOUT_SECONDS = 60L
    private const val AUTHORIZATION_HEADER = "Authorization"
    private const val COOKIE_HEADER = "Cookie"
    private const val SET_COOKIE_HEADER = "Set-Cookie"

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    /**
     * The token provider is injected as `Optional<Provider<…>>` so building the
     * client does not instantiate the authentication session. The session itself
     * depends on this client through its user-info source, so resolving the token
     * eagerly would close a dependency cycle; deferring it to request time keeps
     * network independent of authorization while still supplying the bearer token.
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(
        tokenProvider: Optional<Provider<AccessTokenProvider>>,
    ): OkHttpClient = buildClient(tokenProvider.orElse(null))

    @Provides
    @Singleton
    fun provideRetrofitFactory(client: OkHttpClient, json: Json): RetrofitFactory =
        RetrofitFactory(client, json)

    /** Builds the single production client: TLS-only, bounded timeouts, redacted logging. */
    fun buildClient(tokenProvider: Provider<AccessTokenProvider>?): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader(AUTHORIZATION_HEADER)
            redactHeader(COOKIE_HEADER)
            redactHeader(SET_COOKIE_HEADER)
            redactQueryParams("token", "access_token", "api_key", "key", "secret")
        }
        return OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
            .addInterceptor(AuthHeaderInterceptor(tokenProvider))
            .addInterceptor(logging)
            .build()
    }
}
