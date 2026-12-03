package dev.personaldashboard.core.database.repository

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.personaldashboard.core.database.PDashDatabase
import dev.personaldashboard.core.database.transaction.LocalMutationTransaction
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindTasksRepository(repository: RoomTasksRepository): TasksRepository

    companion object {
        @Provides
        @Singleton
        fun provideClock(): Clock = Clock.systemUTC()

        @Provides
        @Singleton
        fun provideLocalMutationTransaction(database: PDashDatabase): LocalMutationTransaction =
            LocalMutationTransaction(database)
    }
}
