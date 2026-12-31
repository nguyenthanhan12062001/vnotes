package com.an.notes.feature.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.theme.NOTE_COLOR_COUNT
import com.an.notes.core.ui.theme.noteBorderColor
import com.an.notes.core.ui.theme.noteContainerColor

/**
 * Bảng hành động nhanh kiểu Google Keep khi nhấn giữ ghi chú:
 * có thanh chọn màu 12 ô ngay trong sheet.
 */
@Composable
fun SheetActions(
    row: NoteWithTags,
    filter: NoteFilter,
    onAction: (NoteAction) -> Unit,
    onPickColor: ((Int) -> Unit)? = null,
    onMoveNotebook: (() -> Unit)? = null,
    onStartSelect: (() -> Unit)? = null,
    onQuickTonightReminder: (() -> Unit)? = null,
    onQuickTomorrowReminder: (() -> Unit)? = null,
    onCopyText: (() -> Unit)? = null,
) {
    val note = row.note
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
    ) {
        Text(
            text = note.title.ifBlank { stringResource(CoreR.string.note_untitled) },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (filter != NoteFilter.TRASH && onPickColor != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(NOTE_COLOR_COUNT) { index ->
                    val selected = note.color == index
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(noteContainerColor(index))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else noteBorderColor(index),
                                shape = CircleShape,
                            )
                            .clickable { onPickColor(index) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = stringResource(CoreR.string.note_color_selected),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(6.dp))
        }

        if (filter == NoteFilter.TRASH) {
            SheetItem(
                label = stringResource(R.string.notes_sheet_restore),
                icon = Icons.Default.RestoreFromTrash,
                onClick = { onAction(NoteAction.RESTORE) },
            )
            SheetItem(
                label = stringResource(R.string.notes_sheet_delete_forever),
                icon = Icons.Default.DeleteForever,
                tint = MaterialTheme.colorScheme.error,
                onClick = { onAction(NoteAction.DELETE_FOREVER) },
            )
        } else {
            SheetItem(
                label = stringResource(if (note.pinned) R.string.notes_sheet_unpin else R.string.notes_sheet_pin),
                icon = Icons.Default.PushPin,
                onClick = { onAction(NoteAction.TOGGLE_PIN) },
            )
            SheetItem(
                label = stringResource(
                    if (note.favorite) R.string.notes_sheet_unfavorite else R.string.notes_sheet_favorite,
                ),
                icon = Icons.Default.Star,
                onClick = { onAction(NoteAction.TOGGLE_FAVORITE) },
            )
            SheetItem(
                label = stringResource(
                    if (note.archived) R.string.notes_sheet_unarchive else R.string.notes_sheet_archive,
                ),
                icon = if (note.archived) Icons.Default.Unarchive else Icons.Default.Archive,
                onClick = { onAction(NoteAction.TOGGLE_ARCHIVE) },
            )
            if (onQuickTonightReminder != null) {
                SheetItem(
                    label = stringResource(R.string.notes_sheet_tonight_reminder),
                    icon = Icons.Default.Bedtime,
                    onClick = onQuickTonightReminder,
                )
            }
            if (onQuickTomorrowReminder != null) {
                SheetItem(
                    label = stringResource(R.string.notes_sheet_tomorrow_reminder),
                    icon = Icons.Default.WbSunny,
                    onClick = onQuickTomorrowReminder,
                )
            }
            if (!note.locked && onCopyText != null) {
                SheetItem(
                    label = stringResource(R.string.notes_sheet_copy_text),
                    icon = Icons.Default.ContentCopy,
                    onClick = onCopyText,
                )
            }
            if (onMoveNotebook != null) {
                SheetItem(
                    label = stringResource(R.string.notes_sheet_notebook),
                    icon = Icons.Default.FolderOpen,
                    onClick = onMoveNotebook,
                )
            }
            if (onStartSelect != null) {
                SheetItem(
                    label = stringResource(R.string.notes_sheet_select),
                    icon = Icons.Default.CheckCircleOutline,
                    onClick = onStartSelect,
                )
            }
            SheetItem(
                label = stringResource(R.string.notes_sheet_trash),
                icon = Icons.Default.Delete,
                tint = MaterialTheme.colorScheme.error,
                onClick = { onAction(NoteAction.TRASH) },
            )
        }
    }
}

@Composable
private fun SheetItem(
    label: String,
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = tint,
            )
        }
    }
}
