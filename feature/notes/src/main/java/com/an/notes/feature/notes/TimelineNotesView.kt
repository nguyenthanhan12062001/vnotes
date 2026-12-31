package com.an.notes.feature.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.ui.theme.LocalCardCornerStyle
import com.an.notes.core.ui.theme.cardCornerRadius
import com.an.notes.core.ui.theme.noteBorderColor
import com.an.notes.core.ui.theme.noteContainerColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private data class TimelineGroup(
    val yearMonth: YearMonth,
    val label: String,
    val notes: List<NoteWithTags>,
)

/** Chế độ xem Dòng thời gian (Journal Timeline) nhóm theo Năm–Tháng kèm thanh nhảy nhanh. */
@Composable
fun TimelineNotesView(
    notes: List<NoteWithTags>,
    onNoteClick: (NoteWithTags) -> Unit,
    contentPadding: PaddingValues = PaddingValues(bottom = 120.dp),
    modifier: Modifier = Modifier,
) {
    val zoneId = remember { ZoneId.systemDefault() }
    val monthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val dayFmt = remember { SimpleDateFormat("dd", Locale.getDefault()) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val corner = cardCornerRadius(LocalCardCornerStyle.current)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val groups = remember(notes) {
        notes
            .sortedByDescending { it.note.updatedAt }
            .groupBy { YearMonth.from(Instant.ofEpochMilli(it.note.updatedAt).atZone(zoneId)) }
            .entries
            .sortedByDescending { it.key }
            .map { (ym, list) ->
                TimelineGroup(
                    yearMonth = ym,
                    label = ym.atDay(1).format(monthFmt).replaceFirstChar { it.titlecase() },
                    notes = list,
                )
            }
    }

    if (groups.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.timeline_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val headerIndices = remember(groups) {
        val map = mutableMapOf<YearMonth, Int>()
        var idx = 0
        groups.forEach { g ->
            map[g.yearMonth] = idx
            idx += 1 + g.notes.size
        }
        map
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
            .testTag("timeline_view"),
    ) {
        if (groups.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(groups, key = { it.yearMonth.toString() }) { group ->
                    AssistChip(
                        onClick = {
                            val target = headerIndices[group.yearMonth] ?: 0
                            scope.launch { listState.animateScrollToItem(target) }
                        },
                        label = { Text(group.label, maxLines = 1) },
                        modifier = Modifier.testTag("timeline_jump_${group.yearMonth}"),
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 4.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            groups.forEach { group ->
                item(key = "hdr_${group.yearMonth}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.timeline_month_count, group.notes.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(group.notes, key = { "tl_${it.note.id}" }) { row ->
                    val date = remember(row.note.updatedAt) { Date(row.note.updatedAt) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.Top,
                    ) {
                        // Cột ngày
                        Column(
                            modifier = Modifier.width(38.dp).padding(top = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = dayFmt.format(date),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = timeFmt.format(date),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Trục dòng thời gian
                        Column(
                            modifier = Modifier.width(24.dp).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (row.note.pinned) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline,
                                    ),
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(MaterialTheme.colorScheme.outlineVariant),
                            )
                        }

                        // Thẻ ghi chú
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(corner))
                                .clickable { onNoteClick(row) }
                                .testTag("timeline_card_${row.note.id}"),
                            shape = RoundedCornerShape(corner),
                            color = noteContainerColor(row.note.color),
                            border = BorderStroke(1.dp, noteBorderColor(row.note.color)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    if (row.note.pinned) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = stringResource(R.string.notes_cd_pinned),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = row.note.title.ifBlank { stringResource(R.string.notes_graph_untitled) },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (row.note.locked) {
                                        Icon(
                                            Icons.Outlined.Lock,
                                            contentDescription = stringResource(R.string.notes_cd_locked),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                                val preview = when {
                                    row.note.locked -> ""
                                    row.note.previewText.isNotBlank() -> row.note.previewText
                                    row.note.body.isBlank() || RichDocumentCodec.isEncoded(row.note.body) -> ""
                                    else -> row.note.body
                                }
                                if (preview.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = preview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (row.note.notebook.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = row.note.notebook,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
