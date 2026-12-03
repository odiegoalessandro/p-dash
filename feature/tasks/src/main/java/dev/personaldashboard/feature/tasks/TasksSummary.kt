package dev.personaldashboard.feature.tasks

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

/**
 * Builds the one-line summary a collapsed Tasks card shows. Kept out of
 * `TasksScreen.kt` so that screen's function count stays within the Detekt
 * threshold as more sections gain summaries.
 */
internal object TasksSummary {

    @Composable
    fun text(state: TasksUiState): String {
        val pending = state.tasks.count { task -> !task.completed }
        return when {
            state.loading -> stringResource(R.string.tasks_loading)
            state.accountId == null -> stringResource(R.string.tasks_no_account)
            pending == 0 -> stringResource(R.string.tasks_summary_clear)
            else -> pluralStringResource(
                id = R.plurals.tasks_summary_pending,
                count = pending,
                pending,
            )
        }
    }
}
