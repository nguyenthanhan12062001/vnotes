package com.an.notes.feature.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.ui.R as CoreR

/**
 * Bảng hành động (long-press) cho một ghi chú.
 * Nội dung thao tác phụ thuộc bộ lọc hiện tại: thùng rác chỉ có khôi phục /
 * xoá vĩnh viễn; nơi khác có ghim / yêu thích / lưu trữ / vào thùng rác.
 */
@Composable
fun SheetActions(
    row: NoteWithTags,
    filter: NoteFilter,
    onAction: (NoteAction) -> Unit,
) {
    val note = row.note
    Column(modifier = Modifier.padding(bottom = 24.dp)) {
        Text(
            text = note.title.ifBlank { stringResource(CoreR.string.note_untitled) },
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (filter == NoteFilter.TRASH) {
            SheetItem(stringResource(R.string.notes_sheet_restore), Icons.Default.RestoreFromTrash) {
                onAction(NoteAction.RESTORE)
            }
            SheetItem(
                stringResource(R.string.notes_sheet_delete_forever),
                Icons.Default.DeleteForever,
            ) { onAction(NoteAction.DELETE_FOREVER) }
        } else {
            SheetItem(
                label = stringResource(
                    if (note.pinned) R.string.notes_sheet_unpin else R.string.notes_sheet_pin
                ),
                icon = Icons.Default.PushPin,
            ) { onAction(NoteAction.TOGGLE_PIN) }

            SheetItem(
                label = stringResource(
                    if (note.favorite) {
                        R.string.notes_sheet_unfavorite
                    } else {
                        R.string.notes_sheet_favorite
                    }
                ),
                icon = Icons.Default.Star,
            ) { onAction(NoteAction.TOGGLE_FAVORITE) }

            SheetItem(
                label = stringResource(
                    if (note.archived) R.string.notes_sheet_unarchive else R.string.notes_sheet_archive
                ),
                icon = if (note.archived) Icons.Default.Unarchive else Icons.Default.Archive,
            ) { onAction(NoteAction.TOGGLE_ARCHIVE) }

            SheetItem(stringResource(R.string.notes_sheet_trash), Icons.Default.Delete) {
                onAction(NoteAction.TRASH)
            }
        }
    }
}

@Composable
private fun SheetItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.size(16.dp))
            Text(label)
        }
    }
}
