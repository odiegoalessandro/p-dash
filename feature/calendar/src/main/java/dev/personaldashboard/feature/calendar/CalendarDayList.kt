package dev.personaldashboard.feature.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.personaldashboard.core.calendar.CalendarSyncStatus
import dev.personaldashboard.core.designsystem.components.SyncStateBadge
import dev.personaldashboard.core.designsystem.components.SyncStateKind
import dev.personaldashboard.core.model.CalendarEvent
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun CalendarDaySection(
    day: CalendarDay,
    today: LocalDate,
    onEdit: (CalendarEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
        Text(
            text = dayTitle(day.date, today),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        day.events.forEach { item ->
            CalendarEventRow(item = item, onEdit = onEdit)
        }
    }
}

@Composable
private fun CalendarEventRow(item: CalendarEventItem, onEdit: (CalendarEvent) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit(item.event) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(
                text = item.event.summary,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.timeLabel} · ${item.calendarLabel}",
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        item.syncStatus?.let { status ->
            SyncStateBadge(
                kind = status.toSyncStateKind(),
                label = syncLabel(status),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun dayTitle(date: LocalDate, today: LocalDate): String = when {
    date == today -> stringResource(id = R.string.calendar_day_today)
    date == today.plusDays(1) -> stringResource(id = R.string.calendar_day_tomorrow)
    else -> {
        val locale = LocalLocale.current.platformLocale
        date.format(remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM", locale) })
    }
}

private fun CalendarSyncStatus.toSyncStateKind(): SyncStateKind = when (this) {
    CalendarSyncStatus.PENDING -> SyncStateKind.PENDING
    CalendarSyncStatus.RETRYING -> SyncStateKind.RETRYING
    CalendarSyncStatus.CONFLICT -> SyncStateKind.CONFLICT
    CalendarSyncStatus.FAILED -> SyncStateKind.FAILED
}

@Composable
private fun syncLabel(status: CalendarSyncStatus): String = stringResource(
    id = when (status) {
        CalendarSyncStatus.PENDING -> R.string.calendar_sync_pending
        CalendarSyncStatus.RETRYING -> R.string.calendar_sync_retrying
        CalendarSyncStatus.CONFLICT -> R.string.calendar_sync_conflict
        CalendarSyncStatus.FAILED -> R.string.calendar_sync_failed
    },
)
