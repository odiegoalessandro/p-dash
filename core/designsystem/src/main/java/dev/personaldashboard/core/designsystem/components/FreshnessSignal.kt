package dev.personaldashboard.core.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Test hook for the single freshness signal line of a section card. */
const val FRESHNESS_SIGNAL_TAG: String = "freshness_signal"

/** Semantic tone of a [FreshnessSignal], mapped to a theme color. */
enum class FreshnessTone { NEUTRAL, POSITIVE, WARNING, NEGATIVE }

/**
 * One-line freshness or cache status for a section card. [label] and
 * [timestamp] are joined with a middot so a card never stacks a freshness
 * badge, a separate "updated at" line and an offline notice. Pass null for a
 * missing part; when both are null nothing is rendered. Callers omit the
 * signal entirely while a failure banner is displayed, keeping one signal per
 * card.
 */
@Composable
fun FreshnessSignal(
    label: String?,
    tone: FreshnessTone,
    modifier: Modifier = Modifier,
    timestamp: String? = null,
) {
    val text = listOfNotNull(label, timestamp).joinToString(separator = " · ")
    if (text.isEmpty()) {
        return
    }
    val color = when (tone) {
        FreshnessTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
        FreshnessTone.POSITIVE -> MaterialTheme.colorScheme.primary
        FreshnessTone.WARNING -> MaterialTheme.colorScheme.tertiary
        FreshnessTone.NEGATIVE -> MaterialTheme.colorScheme.error
    }
    Text(
        text = text,
        modifier = modifier.testTag(tag = FRESHNESS_SIGNAL_TAG),
        color = color,
        style = MaterialTheme.typography.labelSmall,
    )
}
