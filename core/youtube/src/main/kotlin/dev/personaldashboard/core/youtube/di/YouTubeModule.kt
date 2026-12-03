package dev.personaldashboard.core.youtube.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.core.network.RetrofitFactory
import dev.personaldashboard.core.youtube.DefaultYouTubeRepository
import dev.personaldashboard.core.youtube.YouTubeEndpoints
import dev.personaldashboard.core.youtube.YouTubeRepository
import dev.personaldashboard.core.youtube.api.YouTubeApi
import javax.inject.Singleton

/**
 * Builds the read-only YouTube Data API client from the shared Retrofit factory,
 * so the Authorization header and JSON policy stay in `:core:network`. The
 * `Clock` used by the repository and scheduler is provided by `:core:database`.
 */
@Module
@InstallIn(SingletonComponent::class)
internal object YouTubeApiModule {
    @Provides
    @Singleton
    internal fun provideYouTubeApi(factory: RetrofitFactory): YouTubeApi =
        factory.create(YouTubeEndpoints.BASE_URL, YouTubeApi::class.java)
}

/** Binds the Room-first, account-scoped YouTube cache implementation. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class YouTubeBindingsModule {
    @Binds
    @Singleton
    internal abstract fun bindYouTubeRepository(repository: DefaultYouTubeRepository): YouTubeRepository
}
