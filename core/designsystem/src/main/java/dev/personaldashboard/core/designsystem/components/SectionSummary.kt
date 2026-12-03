package dev.personaldashboard.core.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * One-line description of a collapsed section's current state. Feature sections
 * supply the text from their own state, so the dashboard stays informative
 * without rendering the full body.
 */
@Composable
fun SectionSummary(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
