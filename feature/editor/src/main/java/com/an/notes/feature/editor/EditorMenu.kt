package com.an.notes.feature.editor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.an.notes.core.ui.R as CoreR

/**
 * Cụm nút trên thanh app bar của màn hình soạn thảo: xem trước, menu "khác",
 * lưu. Tách riêng để [EditorScreen] gọn và mỗi file dưới 500 dòng.
 */
@Composable
fun EditorTopBarActions(
    state: EditorUiState,
    onTogglePreview: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleType: () -> Unit,
    onAddReminder: () -> Unit,
    onLock: () -> Unit,
    onRemoveLock: () -> Unit,
    onAddTag: () -> Unit,
    onSave: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    if (!state.contentHidden && !state.isChecklist) {
        IconButton(onClick = onTogglePreview) {
            Icon(
                if (state.preview) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = stringResource(R.string.editor_cd_toggle_preview),
            )
        }
    }

    IconButton(onClick = { menuExpanded = true }) {
        Icon(
            Icons.Default.MoreVert,
            contentDescription = stringResource(CoreR.string.action_more),
        )
    }

    IconButton(onClick = onSave) {
        Icon(Icons.Default.Done, contentDescription = stringResource(CoreR.string.action_save))
    }

    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
        MenuAction(
            label = stringResource(
                if (state.pinned) R.string.editor_menu_unpin else R.string.editor_menu_pin,
            ),
            onClick = {
                onTogglePin()
                menuExpanded = false
            },
        )
        MenuAction(
            label = stringResource(
                if (state.favorite) R.string.editor_menu_unfavorite else R.string.editor_menu_favorite,
            ),
            onClick = {
                onToggleFavorite()
                menuExpanded = false
            },
        )
        MenuAction(
            label = stringResource(
                if (state.archived) R.string.editor_menu_unarchive else R.string.editor_menu_archive,
            ),
            onClick = {
                onToggleArchive()
                menuExpanded = false
            },
        )
        MenuAction(
            label = stringResource(
                if (state.isChecklist) R.string.editor_menu_to_text else R.string.editor_menu_to_checklist,
            ),
            onClick = {
                onToggleType()
                menuExpanded = false
            },
        )
        MenuAction(
            label = stringResource(R.string.editor_menu_reminder),
            onClick = {
                onAddReminder()
                menuExpanded = false
            },
        )

        // Khoá / bỏ khoá chỉ hiện khi nội dung đang đọc được: không cho thao tác
        // trên ghi chú đã mã hoá mà chưa xác thực (fail-closed).
        if (!state.locked) {
            MenuAction(
                label = stringResource(R.string.editor_menu_lock),
                onClick = {
                    onLock()
                    menuExpanded = false
                },
            )
        } else if (!state.contentHidden) {
            MenuAction(
                label = stringResource(R.string.editor_menu_remove_lock),
                onClick = {
                    onRemoveLock()
                    menuExpanded = false
                },
            )
        }

        MenuAction(
            label = stringResource(R.string.editor_menu_add_tag),
            onClick = {
                onAddTag()
                menuExpanded = false
            },
        )
    }
}

@Composable
private fun MenuAction(label: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(label) }, onClick = onClick)
}
