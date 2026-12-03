package dev.personaldashboard.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.personaldashboard.core.designsystem.R

/**
 * A [SectionCard] whose body and header are driven by the dashboard host. The
 * feature keeps its own header actions on their own wrapping line, while the
 * host controls (expand) stay beside the title so they remain reachable even
 * when a section exposes many actions. When the host marks the section
 * collapsed, the card shows [SectionExtras.summary] in place of the body so the
 * section still conveys its current state in one line; sections without a
 * summary fall back to a generic hint. Switching between the body and the
 * summary animates so the panel does not jump while the user opens a
 * section. When [hostActions] is null the card renders standalone and always
 * expanded, which is the state used by previews and tests.
 */
@Composable
fun DashboardSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    hostActions: SectionHostActions? = null,
    extras: SectionExtras = SectionExtras(),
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
        headerActions = extras.headerActions,
    ) {
        val expanded = hostActions == null || hostActions.expanded
        val summary = extras.summary
        AnimatedContent(
            targetState = expanded,
            transitionSpec = {
                val enter = fadeIn(tween(EXPAND_MILLIS)) + expandVertically(tween(EXPAND_MILLIS))
                val exit = fadeOut(tween(COLLAPSE_MILLIS)) + shrinkVertically(tween(COLLAPSE_MILLIS))
                enter togetherWith exit
            },
            label = "sectionBody",
        ) { isExpanded ->
            Column(modifier = Modifier.fillMaxWidth()) {
                when {
                    isExpanded -> content()
                    summary != null -> summary()
                    else -> Text(
                        text = stringResource(R.string.section_host_collapsed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private const val EXPAND_MILLIS = 220
private const val COLLAPSE_MILLIS = 140
