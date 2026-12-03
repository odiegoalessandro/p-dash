package dev.personaldashboard.feature.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import dev.personaldashboard.core.designsystem.components.SectionCard

/**
 * Notification permission surface. On API 33+ it launches the runtime dialog and
 * persists the outcome; a permanent denial deep-links to the system notification
 * settings. On API 29-32 there is no runtime dialog, so only the app-level
 * notification toggle applies.
 */
@Composable
fun NotificationsSection(state: SettingsUiState, actions: NotificationActions) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val requestPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val rationale = activity?.shouldShowRequestPermissionRationale(
            Manifest.permission.POST_NOTIFICATIONS,
        ) == true
        actions.onPermissionResult(granted, rationale)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { actions.onRefreshPermission() }

    SectionCard(title = stringResource(R.string.settings_notifications_title)) {
        Text(
            text = stringResource(R.string.settings_notifications_description),
            style = MaterialTheme.typography.bodyMedium,
        )
        Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
            when {
                state.notificationsPermanentlyDenied ->
                    PermanentDenial(actions = actions)
                state.notificationsEnabled ->
                    Text(
                        text = stringResource(R.string.settings_notifications_enabled),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                state.notificationRequired ->
                    Button(
                        onClick = {
                            requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                    ) {
                        Text(text = stringResource(R.string.settings_notifications_request))
                    }
                else -> NotificationSettingsButton(actions = actions)
            }
        }
    }
}

@Composable
private fun PermanentDenial(actions: NotificationActions) {
    Text(
        text = stringResource(R.string.settings_notifications_blocked),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
    NotificationSettingsButton(actions = actions)
}

@Composable
private fun NotificationSettingsButton(actions: NotificationActions) {
    Button(onClick = actions.onOpenNotificationSettings) {
        Text(text = stringResource(R.string.settings_notifications_open_settings))
    }
}
