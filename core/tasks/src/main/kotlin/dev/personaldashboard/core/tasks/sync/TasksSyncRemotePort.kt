package dev.personaldashboard.core.tasks.sync

import dev.personaldashboard.core.synchronization.remote.SyncRemotePort

/**
 * The Google Tasks implementation of the outbox's remote boundary. It is exposed
 * as its own type (not bound as [SyncRemotePort]) so the app can compose one port
 * per integration instead of silently picking a single backend.
 */
interface TasksSyncRemotePort : SyncRemotePort
