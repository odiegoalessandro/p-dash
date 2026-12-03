package dev.personaldashboard.core.authentication

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.core.network.AccessTokenProvider
import javax.inject.Singleton

/** Binds the Play Services adapter and the token seam consumed by `:core:network`. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class AuthenticationModule {
    @Binds
    @Singleton
    abstract fun bindAccessTokenProvider(session: GoogleAuthSession): AccessTokenProvider

    @Binds
    @Singleton
    abstract fun bindGoogleAuthorizer(authorizer: PlayServicesGoogleAuthorizer): GoogleAuthorizer

    @Binds
    @Singleton
    abstract fun bindGoogleIdentityClient(client: PlayServicesIdentityClient): GoogleIdentityClient

    @Binds
    @Singleton
    abstract fun bindAccountInfoSource(source: GoogleUserInfoSource): AccountInfoSource

    @Binds
    @Singleton
    abstract fun bindActiveAccountStore(store: SharedPreferencesActiveAccountStore): ActiveAccountStore
}
