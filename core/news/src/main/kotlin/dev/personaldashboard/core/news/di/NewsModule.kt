package dev.personaldashboard.core.news.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.core.news.fetch.FeedFetcher
import dev.personaldashboard.core.news.fetch.HttpFeedFetcher
import dev.personaldashboard.core.news.model.NewsRepository
import dev.personaldashboard.core.news.parser.FeedParser
import dev.personaldashboard.core.news.parser.RssFeedParser
import dev.personaldashboard.core.news.repository.RoomNewsRepository
import okhttp3.OkHttpClient
import javax.inject.Singleton

/**
 * Wires the safe feed parser and the shared-client fetcher. The parser never
 * inherits the network client and the fetcher never touches Room; both are
 * stateless and singleton-scoped.
 */
@Module
@InstallIn(SingletonComponent::class)
object NewsProviderModule {
    @Provides
    @Singleton
    fun provideFeedParser(): FeedParser = RssFeedParser()

    @Provides
    @Singleton
    fun provideFeedFetcher(client: OkHttpClient): FeedFetcher = HttpFeedFetcher(client)
}

/** Binds the Room-first repository exposed to the feature layer. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class NewsBindingsModule {
    @Binds
    @Singleton
    internal abstract fun bindNewsRepository(repository: RoomNewsRepository): NewsRepository
}
