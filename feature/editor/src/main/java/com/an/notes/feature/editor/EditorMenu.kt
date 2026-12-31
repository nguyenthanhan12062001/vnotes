package com.an.notes.feature.editor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.locale.LocalAppLanguage
import com.an.notes.core.ui.locale.ProvideAppLocale

/** Cụm nút trên AppBar của Editor: Undo / Redo / Preview / Menu / Save. */
@Composable
fun EditorTopBarActions(
    state: EditorUiState,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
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
    onPickNotebook: () -> Unit = {},
    onAddPhoto: () -> Unit = {},
    onAddDrawing: () -> Unit = {},
    onRecordAudio: () -> Unit = {},
    onDictate: () -> Unit = {},
    onInsertTable: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onExport: () -> Unit = {},
    onSaveTemplate: () -> Unit = {},
    onDecorate: () -> Unit = {},
    onOpenOutlineLinks: () -> Unit = {},
    onToggleZen: () -> Unit = {},
    onOpenReader: () -> Unit = {},
    onImportMarkdown: () -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val showingRendered = state.preview || state.markdownMode == MarkdownViewMode.RENDERED
    if (!state.contentHidden && !state.isChecklist && !showingRendered) {
        IconButton(onClick = onUndo, enabled = state.canUndo) {
            Icon(
                Icons.AutoMirrored.Filled.Undo,
                contentDescription = stringResource(R.string.editor_cd_undo),
            )
        }
        IconButton(onClick = onRedo, enabled = state.canRedo) {
            Icon(
                Icons.AutoMirrored.Filled.Redo,
                contentDescription = stringResource(R.string.editor_cd_redo),
            )
        }
    }

    if (!state.contentHidden && !state.isChecklist) {
        IconButton(
            onClick = onTogglePreview,
            modifier = Modifier.testTag("toggle_preview_button"),
        ) {
            Icon(
                if (showingRendered) Icons.Default.Edit else Icons.Default.Visibility,
                contentDescription = stringResource(R.string.editor_cd_toggle_preview),
                tint = if (showingRendered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    IconButton(onClick = { menuExpanded = true }) {
        Icon(
            Icons.Default.MoreVert,
            contentDescription = stringResource(CoreR.string.action_more),
        )
    }

    IconButton(
        onClick = onSave,
        modifier = Modifier.testTag("save_note_button"),
    ) {
        Icon(
            Icons.Default.Done,
            contentDescription = stringResource(CoreR.string.action_save),
            tint = MaterialTheme.colorScheme.primary,
        )
    }

    val appLanguage = LocalAppLanguage.current
    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
        ProvideAppLocale(language = appLanguage) {
        MenuAction(
            icon = Icons.Default.PushPin,
            label = stringResource(
                if (state.pinned) R.string.editor_menu_unpin else R.string.editor_menu_pin,
            ),
            onClick = {
                onTogglePin()
                menuExpanded = false
            },
        )
        MenuAction(
            icon = Icons.Default.Star,
            label = stringResource(
                if (state.favorite) R.string.editor_menu_unfavorite else R.string.editor_menu_favorite,
            ),
            onClick = {
                onToggleFavorite()
                menuExpanded = false
            },
        )
        MenuAction(
            icon = if (state.archived) Icons.Default.Unarchive else Icons.Default.Archive,
            label = stringResource(
                if (state.archived) R.string.editor_menu_unarchive else R.string.editor_menu_archive,
            ),
            onClick = {
                onToggleArchive()
                menuExpanded = false
            },
        )
        MenuAction(
            icon = if (state.isChecklist) Icons.Default.TextFields else Icons.Default.Checklist,
            label = stringResource(
                if (state.isChecklist) R.string.editor_menu_to_text else R.string.editor_menu_to_checklist,
            ),
            onClick = {
                onToggleType()
                menuExpanded = false
            },
        )
        MenuAction(
            icon = Icons.Default.Notifications,
            label = stringResource(R.string.editor_menu_reminder),
            onClick = {
                onAddReminder()
                menuExpanded = false
            },
        )
        if (!state.locked) {
            MenuAction(
                icon = Icons.Default.Lock,
                label = stringResource(R.string.editor_menu_lock),
                onClick = {
                    onLock()
                    menuExpanded = false
                },
            )
        } else if (!state.contentHidden) {
            MenuAction(
                icon = Icons.Default.LockOpen,
                label = stringResource(R.string.editor_menu_remove_lock),
                onClick = {
                    onRemoveLock()
                    menuExpanded = false
                },
            )
        }
        MenuAction(
            icon = Icons.Default.Label,
            label = stringResource(R.string.editor_menu_add_tag),
            onClick = {
                onAddTag()
                menuExpanded = false
            },
        )
        MenuAction(
            icon = Icons.Default.FolderOpen,
            label = stringResource(R.string.editor_menu_notebook),
            onClick = {
                onPickNotebook()
                menuExpanded = false
            },
        )
        if (!state.contentHidden) {
            HorizontalDivider()
            MenuAction(
                icon = Icons.Default.Image,
                label = stringResource(R.string.editor_menu_add_photo),
                onClick = {
                    onAddPhoto()
                    menuExpanded = false
                },
            )
            MenuAction(
                icon = Icons.Default.Draw,
                label = stringResource(R.string.editor_menu_add_drawing),
                onClick = {
                    onAddDrawing()
                    menuExpanded = false
                },
            )
            MenuAction(
                icon = Icons.Default.Mic,
                label = stringResource(R.string.editor_menu_record_audio),
                onClick = {
                    onRecordAudio()
                    menuExpanded = false
                },
            )
            if (!state.isChecklist) {
                MenuAction(
                    icon = Icons.Default.RecordVoiceOver,
                    label = stringResource(R.string.editor_menu_dictate),
                    onClick = {
                        onDictate()
                        menuExpanded = false
                    },
                )
            }
            MenuAction(
                icon = Icons.Default.TableChart,
                label = stringResource(R.string.editor_menu_insert_table),
                onClick = {
                    onInsertTable()
                    menuExpanded = false
                },
            )
            HorizontalDivider()
            MenuAction(
                icon = Icons.Default.AutoAwesome,
                label = stringResource(R.string.editor_decorate_title),
                onClick = {
                    onDecorate()
                    menuExpanded = false
                },
            )
            MenuAction(
                icon = Icons.Default.Link,
                label = stringResource(R.string.editor_outline_sheet_title),
                onClick = {
                    onOpenOutlineLinks()
                    menuExpanded = false
                },
            )
            MenuAction(
                icon = Icons.Default.CenterFocusStrong,
                label = stringResource(R.string.editor_zen_enter),
                onClick = {
                    onToggleZen()
                    menuExpanded = false
                },
            )
            if (!state.isChecklist) {
                MenuAction(
                    icon = Icons.Default.MenuBook,
                    label = stringResource(R.string.reader_title),
                    onClick = {
                        onOpenReader()
                        menuExpanded = false
                    },
                )
            }
            HorizontalDivider()
            if (state.id > 0L && !state.locked) {
                MenuAction(
                    icon = Icons.Default.History,
                    label = stringResource(R.string.editor_menu_history),
                    onClick = {
                        onOpenHistory()
                        menuExpanded = false
                    },
                )
            }
            MenuAction(
                icon = Icons.Default.BookmarkAdd,
                label = stringResource(R.string.editor_menu_save_template),
                onClick = {
                    onSaveTemplate()
                    menuExpanded = false
                },
            )
            MenuAction(
                icon = Icons.Default.FileOpen,
                label = stringResource(R.string.editor_menu_import_markdown),
                onClick = {
                    onImportMarkdown()
                    menuExpanded = false
                },
            )
            MenuAction(
                icon = Icons.Default.IosShare,
                label = stringResource(R.string.editor_menu_export),
                onClick = {
                    onExport()
                    menuExpanded = false
                },
            )
            }
        }
    }
}

@Composable
private fun MenuAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    DropdownMenuItem(
        leadingIcon = { Icon(icon, contentDescription = null) },
        text = { Text(label) },
        onClick = onClick,
    )
}
