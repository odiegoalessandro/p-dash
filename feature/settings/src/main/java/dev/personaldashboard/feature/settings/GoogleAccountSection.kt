package dev.personaldashboard.feature.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.personaldashboard.core.authentication.GoogleAuthFailure
import dev.personaldashboard.core.designsystem.components.SectionCard

/**
 * Google account panel. Sign-in and the incremental Tasks/Calendar grants all
 * go through the Play Services consent flow, whose PendingIntent can only be
 * launched from the host Activity.
 */
@Composable
fun GoogleAccountSection(viewModel: GoogleAccountViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val data = result.data
        if (data != null && activity != null) viewModel.completeConsent(activity, data)
    }

    LaunchedEffect(viewModel, consentLauncher) {
        viewModel.consents.collect { pendingIntent ->
            val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
            consentLauncher.launch(request)
        }
    }

    SectionCard(title = stringResource(R.string.settings_google_title)) {
        if (state.signedIn) {
            SignedInContent(state = state, activity = activity, viewModel = viewModel)
        } else {
            Text(
                text = stringResource(R.string.settings_google_signed_out),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(
                onClick = { activity?.let(viewModel::signIn) },
                enabled = activity != null,
            ) {
                Text(text = stringResource(R.string.settings_google_sign_in))
            }
        }
        if (state.consentPending) {
            Text(
                text = stringResource(R.string.settings_google_consent_required),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        state.failure?.let { failure ->
            Text(
                text = stringResource(failure.stringRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SignedInContent(
    state: GoogleAccountUiState,
    activity: Activity?,
    viewModel: GoogleAccountViewModel,
) {
    Text(
        text = stringResource(R.string.settings_google_signed_in, state.accountLabel.orEmpty()),
        style = MaterialTheme.typography.bodyMedium,
    )
    Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
        Button(
            onClick = { activity?.let(viewModel::authorizeTasks) },
            enabled = activity != null,
        ) {
            Text(text = stringResource(R.string.settings_google_authorize_tasks))
        }
        Button(
            onClick = { activity?.let(viewModel::authorizeCalendar) },
            enabled = activity != null,
        ) {
            Text(text = stringResource(R.string.settings_google_authorize_calendar))
        }
        Button(
            onClick = { activity?.let(viewModel::authorizeYouTube) },
            enabled = activity != null,
        ) {
            Text(text = stringResource(R.string.settings_google_authorize_youtube))
        }
    }
    TextButton(onClick = viewModel::signOut) {
        Text(text = stringResource(R.string.settings_google_sign_out))
    }
}

private fun GoogleAuthFailure.stringRes(): Int = when (this) {
    GoogleAuthFailure.DENIED -> R.string.settings_google_failure_denied
    GoogleAuthFailure.AUTHORIZATION_ERROR -> R.string.settings_google_failure_error
    GoogleAuthFailure.MISSING_IDENTITY -> R.string.settings_google_failure_identity
    GoogleAuthFailure.APP_NOT_REGISTERED -> R.string.settings_google_failure_not_registered
}
