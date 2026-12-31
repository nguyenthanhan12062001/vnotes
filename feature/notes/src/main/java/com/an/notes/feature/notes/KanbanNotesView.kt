package com.an.notes.feature.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.cache.NoteParseCache
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.ui.locale.LocalAppLanguage
import com.an.notes.core.ui.locale.ProvideAppLocale
import com.an.notes.core.ui.theme.LocalCardCornerStyle
import com.an.notes.core.ui.theme.cardCornerRadius
import com.an.notes.core.ui.theme.noteBorderColor
import com.an.notes.core.ui.theme.noteContainerColor

enum class KanbanGroupMode { NOTEBOOK, STATUS }

private data class KanbanColumnData(
    val key: String,
    val title: String,
    val items: List<NoteWithTags>,
)

/** Bảng Kanban cuộn ngang theo Sổ tay hoặc Tiến độ Checklist, có nút chuyển cột nhanh. */
@Composable
fun KanbanNotesView(
    notes: List<NoteWithTags>,
    notebooks: List<String>,
    onNoteClick: (NoteWithTags) -> Unit,
    onMoveToNotebook: (Long, String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(bottom = 120.dp),
    onToggleChecklistItem: ((Long, String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var groupMode by remember { mutableStateOf(KanbanGroupMode.NOTEBOOK) }
    val inboxLabel = stringResource(R.string.kanban_no_notebook)
    val todoLabel = stringResource(R.string.kanban_status_todo)
    val progressLabel = stringResource(R.string.kanban_status_progress)
    val doneLabel = stringResource(R.string.kanban_status_done)
    val haptics = LocalHapticFeedback.current

    val columns = remember(notes, notebooks, groupMode, inboxLabel, todoLabel, progressLabel, doneLabel) {
        if (groupMode == KanbanGroupMode.NOTEBOOK) {
            val allNb = (listOf("") + notebooks + notes.map { it.note.notebook.trim() })
                .distinct()
                .filter { nb -> nb.isNotEmpty() || notes.any { it.note.notebook.isBlank() } }
            allNb.map { nb ->
                KanbanColumnData(
                    key = nb.ifEmpty { "__inbox__" },
                    title = nb.ifEmpty { inboxLabel },
                    items = notes.filter { it.note.notebook.trim() == nb },
                )
            }.ifEmpty { listOf(KanbanColumnData("__inbox__", inboxLabel, notes)) }
        } else {
            val todo = mutableListOf<NoteWithTags>()
            val inProgress = mutableListOf<NoteWithTags>()
            val done = mutableListOf<NoteWithTags>()
            notes.forEach { row ->
                val total = if (row.note.locked) 0 else row.note.checklistTotal
                val doneCount = if (row.note.locked) 0 else row.note.checklistDone
                when {
                    total == 0 -> todo += row
                    doneCount >= total -> done += row
                    doneCount > 0 -> inProgress += row
                    else -> todo += row
                }
            }
            listOf(
                KanbanColumnData("todo", todoLabel, todo),
                KanbanColumnData("progress", progressLabel, inProgress),
                KanbanColumnData("done", doneLabel, done),
            )
        }
    }

    val moveTargets = remember(notebooks, inboxLabel) {
        (listOf("" to inboxLabel) + notebooks.filter { it.isNotBlank() }.distinct().map { it to it })
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
            .testTag("kanban_board"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = groupMode == KanbanGroupMode.NOTEBOOK,
                onClick = { groupMode = KanbanGroupMode.NOTEBOOK },
                label = { Text(stringResource(R.string.kanban_group_notebook)) },
                modifier = Modifier.testTag("kanban_group_notebook"),
            )
            FilterChip(
                selected = groupMode == KanbanGroupMode.STATUS,
                onClick = { groupMode = KanbanGroupMode.STATUS },
                label = { Text(stringResource(R.string.kanban_group_status)) },
                modifier = Modifier.testTag("kanban_group_status"),
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(columns, key = { it.key }) { col ->
                Surface(
                    modifier = Modifier.width(268.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = col.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = col.items.size.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        if (col.items.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(92.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.kanban_empty_column),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                            ) {
                                items(col.items, key = { it.note.id }) { row ->
                                    KanbanCard(
                                        row = row,
                                        showMoveMenu = groupMode == KanbanGroupMode.NOTEBOOK && moveTargets.size > 1,
                                        moveTargets = moveTargets,
                                        onClick = { onNoteClick(row) },
                                        onMove = { targetNb ->
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onMoveToNotebook(row.note.id, targetNb)
                                        },
                                        onToggleChecklistItem = onToggleChecklistItem,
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

@Composable
private fun KanbanCard(
    row: NoteWithTags,
    showMoveMenu: Boolean,
    moveTargets: List<Pair<String, String>>,
    onClick: () -> Unit,
    onMove: (String) -> Unit,
    onToggleChecklistItem: ((Long, String) -> Unit)? = null,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val appLanguage = LocalAppLanguage.current
    val corner = cardCornerRadius(LocalCardCornerStyle.current)
    val checkTotal = if (row.note.locked) 0 else row.note.checklistTotal
    val checkDone = if (row.note.locked) 0 else row.note.checklistDone
    val nextUndone = remember(row.note.id, row.note.updatedAt, row.note.checklist, row.note.locked, checkDone, checkTotal) {
        if (row.note.locked || checkTotal <= 0 || checkDone >= checkTotal) null
        else NoteParseCache.checklist(row.note.id, row.note.updatedAt, row.note.checklist)
            .firstOrNull { !it.done }
    }
    val preview = remember(row.note.previewText, row.note.body, row.note.locked) {
        when {
            row.note.locked -> ""
            row.note.previewText.isNotBlank() -> row.note.previewText
            row.note.body.isBlank() || RichDocumentCodec.isEncoded(row.note.body) -> ""
            else -> row.note.body
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .clickable(onClick = onClick)
            .testTag("kanban_card_${row.note.id}"),
        shape = RoundedCornerShape(corner),
        color = noteContainerColor(row.note.color),
        border = BorderStroke(1.dp, noteBorderColor(row.note.color)),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (row.note.pinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.notes_cd_pinned),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp).padding(end = 2.dp),
                    )
                }
                Text(
                    text = row.note.title.ifBlank { stringResource(R.string.notes_graph_untitled) },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (row.note.locked) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = stringResource(R.string.notes_cd_locked),
                        modifier = Modifier.size(14.dp),
                    )
                } else if (showMoveMenu) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DriveFileMove,
                                contentDescription = stringResource(R.string.kanban_move_column),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            ProvideAppLocale(language = appLanguage) {
                                moveTargets.filter { it.first != row.note.notebook.trim() }.forEach { (value, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            menuExpanded = false
                                            onMove(value)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (preview.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (checkTotal > 0) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(13.dp))
                    Text(
                        text = "$checkDone/$checkTotal",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (nextUndone != null && onToggleChecklistItem != null) {
                        IconButton(
                            onClick = { onToggleChecklistItem(row.note.id, nextUndone.id) },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = stringResource(R.string.reminder_mark_done),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { (checkDone.toFloat() / checkTotal).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                )
            }
        }
    }
}
