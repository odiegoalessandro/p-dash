package dev.personaldashboard.core.tasks.settings

import javax.inject.Qualifier

/** Separates the Tasks preferences file from the unqualified UI DataStore. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class TasksDataStore
