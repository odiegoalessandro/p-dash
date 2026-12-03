package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.designsystem.theme.DARK_ON_WARNING_CONTAINER
import dev.personaldashboard.core.designsystem.theme.DARK_WARNING
import dev.personaldashboard.core.designsystem.theme.DARK_WARNING_CONTAINER
import dev.personaldashboard.core.designsystem.theme.LIGHT_ON_WARNING_CONTAINER
import dev.personaldashboard.core.designsystem.theme.LIGHT_WARNING
import dev.personaldashboard.core.designsystem.theme.LIGHT_WARNING_CONTAINER
import dev.personaldashboard.core.designsystem.theme.LocalPDashDarkTheme

/** Semantic weight of a sync state, independent of where it is rendered. */
enum class SyncStateTone { NEUTRAL, WARNING, ERROR }

/** The four outbox states a surface can show to the user. */
enum class SyncStateKind { PENDING, RETRYING, CONFLICT, FAILED }

/** Pending stays calm; retrying warns; conflicts and failures read as errors. */
val SyncStateKind.tone: SyncStateTone
    get() = when (this) {
        SyncStateKind.PENDING -> SyncStateTone.NEUTRAL
        SyncStateKind.RETRYING -> SyncStateTone.WARNING
        SyncStateKind.CONFLICT,
        SyncStateKind.FAILED,
        -> SyncStateTone.ERROR
    }

/** A decorative icon that reinforces the tone; pending needs none. */
val SyncStateKind.icon: ImageVector?
    get() = when (this) {
        SyncStateKind.PENDING -> null
        SyncStateKind.RETRYING -> Icons.Filled.Refresh
        SyncStateKind.CONFLICT -> Icons.Filled.Warning
        SyncStateKind.FAILED -> Icons.Filled.Clear
    }

/** Test hook: each rendered icon carries `SYNC_STATE_ICON_TAG:<kind>`. */
const val SYNC_STATE_ICON_TAG = "syncStateIcon"

/**
 * Inline sync badge: tone-coloured icon + label, no background. Used inside
 * event and task rows where a pill would add clutter.
 */
@Composable
fun SyncStateBadge(
    kind: SyncStateKind,
    label: String,
    modifier: Modifier = Modifier,
) {
    SyncStateContent(
        kind = kind,
        label = label,
        color = syncStateContentColor(tone = kind.tone),
        modifier = modifier,
    )
}

/**
 * Discreet pill used by the dashboard header (D10). The calm state keeps the
 * neutral surface variant; warning and error states tint the container so the
 * state is unmistakable before reading the label.
 */
@Composable
fun SyncStateChip(
    kind: SyncStateKind,
    label: String,
    modifier: Modifier = Modifier,
) {
    val tone = kind.tone
    Row(
        modifier = modifier
            .clip(shape = RoundedCornerShape(percent = 50))
            .background(color = syncStateContainerColor(tone = tone))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
    ) {
        SyncStateContent(
            kind = kind,
            label = label,
            color = syncStateOnContainerColor(tone = tone),
        )
    }
}

@Composable
private fun SyncStateContent(
    kind: SyncStateKind,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
    ) {
        kind.icon?.let { image ->
            Icon(
                imageVector = image,
                contentDescription = null,
                tint = color,
                modifier = Modifier
                    .size(14.dp)
                    .testTag(tag = "$SYNC_STATE_ICON_TAG:${kind.name}"),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

@Composable
private fun syncStateContentColor(tone: SyncStateTone): Color = when (tone) {
    SyncStateTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    SyncStateTone.WARNING -> warningColor()
    SyncStateTone.ERROR -> MaterialTheme.colorScheme.error
}

@Composable
private fun syncStateContainerColor(tone: SyncStateTone): Color = when (tone) {
    SyncStateTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant
    SyncStateTone.WARNING -> warningContainerColor()
    SyncStateTone.ERROR -> MaterialTheme.colorScheme.errorContainer
}

@Composable
private fun syncStateOnContainerColor(tone: SyncStateTone): Color = when (tone) {
    SyncStateTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    SyncStateTone.WARNING -> warningContentColor()
    SyncStateTone.ERROR -> MaterialTheme.colorScheme.onErrorContainer
}

@Composable
private fun warningColor(): Color = Color(if (LocalPDashDarkTheme.current) DARK_WARNING else LIGHT_WARNING)

@Composable
private fun warningContainerColor(): Color =
    Color(if (LocalPDashDarkTheme.current) DARK_WARNING_CONTAINER else LIGHT_WARNING_CONTAINER)

@Composable
private fun warningContentColor(): Color =
    Color(if (LocalPDashDarkTheme.current) DARK_ON_WARNING_CONTAINER else LIGHT_ON_WARNING_CONTAINER)
