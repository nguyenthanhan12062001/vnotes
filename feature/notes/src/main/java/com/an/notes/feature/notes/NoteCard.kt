package com.an.notes.feature.notes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.theme.noteContainerColor

/**
 * Thẻ ghi chú trong danh sách.
 *
 * Bảo mật: ghi chú đang khoá KHÔNG bao giờ hiển thị nội dung — [buildPreview]
 * trả về chuỗi "đã mã hoá" và không đọc trường body.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    row: NoteWithTags,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val note = row.note
    val preview = notePreview(row)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(containerColor = noteContainerColor(note.color)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = note.title.ifBlank { stringResource(CoreR.string.note_untitled) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (note.locked) {
                    Badge(Icons.Default.Lock, stringResource(R.string.notes_cd_locked))
                }
                if (note.pinned) {
                    Badge(Icons.Default.PushPin, stringResource(R.string.notes_cd_pinned))
                }
                if (note.favorite) {
                    Badge(Icons.Default.Star, stringResource(R.string.notes_cd_favorite))
                }
                if (note.reminderAt != null) {
                    Badge(Icons.Default.Notifications, stringResource(R.string.notes_cd_reminder))
                }
            }

            if (preview.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (row.tags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = row.tags.joinToString(" ") { "#${it.name}" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Badge(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String) {
    Spacer(Modifier.size(4.dp))
    Icon(icon, contentDescription = description, modifier = Modifier.size(16.dp))
}

/**
 * Rút gọn nội dung để hiển thị trong danh sách.
 * Với ghi chú đã khoá, tuyệt đối không đọc `body`.
 */
@Composable
private fun notePreview(row: NoteWithTags): String {
    val note = row.note
    if (note.locked) return stringResource(CoreR.string.note_locked_preview)

    if (note.isChecklist) {
        val items = AppJson.decodeChecklist(note.checklist)
        if (items.isEmpty()) return ""
        val done = items.count { it.done }
        val firstLines = items.take(3).joinToString("\n") { item ->
            (if (item.done) "\u2611 " else "\u2610 ") + item.text
        }
        val progress = stringResource(R.string.notes_checklist_progress, done, items.size)
        return "$progress\n$firstLines"
    }
    return note.body.lineSequence().filter { it.isNotBlank() }.take(4).joinToString("\n")
}
