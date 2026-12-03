package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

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
    DashboardSectionCard(
        title = SectionTitle(text = title),
        modifier = modifier,
        hostActions = hostActions,
        extras = extras,
        content = content,
    )
}

/**
 * [DashboardSectionCard] overload that renders a leading [SectionTitle.icon]
 * before the title text.
 */
@Composable
fun DashboardSectionCard(
    title: SectionTitle,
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
        CollapsibleSectionBody(
            expanded = hostActions == null || hostActions.expanded,
            summary = extras.summary,
            content = content,
        )
    }
}
