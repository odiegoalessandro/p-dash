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
 * Animated disclosure shared by dashboard and settings sections. When
 * [expanded] it renders [content]; otherwise it renders the one-line [summary]
 * so a collapsed section still conveys its state, falling back to a generic
 * hint when no summary is supplied. Switching between the two animates so the
 * panel does not jump while the user opens a section.
 */
@Composable
fun CollapsibleSectionBody(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    summary: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedContent(
        targetState = expanded,
        modifier = modifier,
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

private const val EXPAND_MILLIS = 220
private const val COLLAPSE_MILLIS = 140
