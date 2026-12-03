package dev.personaldashboard.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Test hook for a section title's leading icon. */
const val SECTION_TITLE_ICON_TAG: String = "section_title_icon"

/**
 * A section heading: the display [text] plus an optional leading [icon] that
 * makes each dashboard card recognizable at a glance.
 */
data class SectionTitle(
    val text: String,
    val icon: ImageVector? = null,
)

/**
 * Standard dashboard section container: a Material 3 card with an optional
 * title, an optional title action slot (reorder/expand controls always stay
 * beside the title) and a header action slot that wraps onto its own line.
 * Keeping the two slots apart prevents a section with many actions (for example
 * Google Tasks) from squeezing the title and the controls to zero width on
 * narrow screens. A null [title] omits the header row, for cards whose parent
 * already renders the heading.
 */
@Composable
fun SectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    titleActions: @Composable RowScope.() -> Unit = {},
    headerActions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    SectionCardBody(
        title = title?.let { text -> SectionTitle(text = text) },
        modifier = modifier,
        titleActions = titleActions,
        headerActions = headerActions,
        content = content,
    )
}

/**
 * [SectionCard] overload that renders a leading [SectionTitle.icon] before the
 * title text, so dashboard sections can carry an identifying icon.
 */
@Composable
fun SectionCard(
    title: SectionTitle,
    modifier: Modifier = Modifier,
    titleActions: @Composable RowScope.() -> Unit = {},
    headerActions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    SectionCardBody(
        title = title,
        modifier = modifier,
        titleActions = titleActions,
        headerActions = headerActions,
        content = content,
    )
}

@Composable
private fun SectionCardBody(
    title: SectionTitle?,
    modifier: Modifier,
    titleActions: @Composable RowScope.() -> Unit,
    headerActions: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(all = 16.dp)) {
            if (title != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    title.icon?.let { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(size = 20.dp)
                                .testTag(tag = SECTION_TITLE_ICON_TAG),
                        )
                    }
                    Text(
                        text = title.text,
                        modifier = Modifier.weight(weight = 1f),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    titleActions()
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                headerActions()
            }
            Spacer(modifier = Modifier.height(height = 8.dp))
            content()
        }
    }
}
