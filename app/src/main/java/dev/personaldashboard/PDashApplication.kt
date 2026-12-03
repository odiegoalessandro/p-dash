package dev.personaldashboard

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import dev.personaldashboard.core.notifications.channel.NotificationChannels
import javax.inject.Inject

/**
 * Hosts the Hilt graph and supplies the WorkManager configuration that lets the
 * `@HiltWorker` entry points run. WorkManager is initialized on demand: the
 * default startup provider is removed in the manifest and the configuration here
 * is consulted the first time a job is enqueued.
 */
@HiltAndroidApp
class PDashApplication : Application(), Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var notificationChannels: NotificationChannels

    @Inject
    lateinit var integrationActivation: IntegrationActivation

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        notificationChannels.createAll()
        AppBootstrap.enqueue(this)
        integrationActivation.start()
    }
}
