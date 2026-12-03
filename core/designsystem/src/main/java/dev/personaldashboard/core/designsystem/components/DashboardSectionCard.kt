package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.personaldashboard.core.designsystem.R

/**
 * A [SectionCard] whose body and header are driven by the dashboard host. The
 * feature keeps its own header actions on their own wrapping line, while the
 * host controls (order, expand) stay beside the title so they remain reachable
 * even when a section exposes many actions. The body is replaced by a hint when
 * the host marks the section collapsed. When [hostActions] is null the card
 * renders standalone and always expanded, which is the state used by previews
 * and tests.
 */
@Composable
fun DashboardSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
    headerActions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    SectionCard(
        title = title,
        modifier = modifier,
        titleActions = {
            if (hostActions != null) {
                SectionHostControls(hostActions)
            }
        },
        headerActions = headerActions,
    ) {
        if (hostActions == null || hostActions.expanded) {
            content()
        } else {
            Text(
                text = stringResource(R.string.section_host_collapsed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
