package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.designsystem.R

/**
 * A [SectionCard] whose body and header are driven by the dashboard host. The
 * feature keeps its own header actions; the host controls (order, expand) are
 * appended after them, and the body is replaced by a hint when the host marks
 * the section collapsed. When [hostActions] is null the card renders standalone
 * and always expanded, which is the state used by previews and tests.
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
        headerActions = {
            headerActions()
            if (hostActions != null) {
                Spacer(modifier = Modifier.width(width = 4.dp))
                SectionHostControls(hostActions)
            }
        },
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
