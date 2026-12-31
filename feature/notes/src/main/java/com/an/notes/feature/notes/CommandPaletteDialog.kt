package com.an.notes.feature.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.an.notes.core.common.text.SearchKey
import com.an.notes.core.common.text.SmartTextAnalyzer
import com.an.notes.core.data.db.NoteTemplateEntity
import com.an.notes.core.data.db.NoteWithTags
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PaletteItem(
    val key: String,
    val title: String,
    val subtitle: String?,
    val category: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/** Bảng lệnh nhanh (Command Palette) kiểu Raycast/Notion tìm ghi chú, sổ tay, nhãn, mẫu & thao tác nhanh. */
@Composable
fun CommandPaletteDialog(
    notes: List<NoteWithTags>,
    notebooks: List<String>,
    tags: List<String>,
    templates: List<NoteTemplateEntity>,
    onDismiss: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onSelectNotebook: (String) -> Unit,
    onSelectTag: (String) -> Unit,
    onApplyTemplate: (Long) -> Unit,
    onNewNote: () -> Unit,
    onNewChecklist: () -> Unit,
    onNewDrawing: () -> Unit,
    onOpenGraph: () -> Unit,
    onCycleViewMode: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onFilterUndone: () -> Unit = {},
    onImportMarkdown: (() -> Unit)? = null,
    onCreateSmartReminder: ((String, Long) -> Unit)? = null,
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    val catAction = stringResource(R.string.cmd_cat_actions)
    val catNote = stringResource(R.string.cmd_cat_notes)
    val catNotebook = stringResource(R.string.cmd_cat_notebooks)
    val catTag = stringResource(R.string.cmd_cat_tags)
    val catTemplate = stringResource(R.string.cmd_cat_templates)
    val untitled = stringResource(R.string.notes_graph_untitled)
    val timeFormat = remember { SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()) }

    val longestNote = remember(notes) {
        notes.asSequence().filter { !it.note.trashed && !it.note.locked }.maxByOrNull { it.note.wordCount }
    }
    val smartReminder = remember(query) {
        if (query.trim().length >= 4) SmartTextAnalyzer.extractSuggestedReminder(query) else null
    }
    val smartReminderLabel = smartReminder?.let {
        stringResource(R.string.cmd_natural_create_reminder, query.trim(), timeFormat.format(Date(it.triggerAtMillis)))
    }

    val actions = buildList {
        add(
            PaletteItem("a_new", stringResource(R.string.notes_new), null, catAction, Icons.Rounded.Add) {
                onDismiss(); onNewNote()
            },
        )
        add(
            PaletteItem("a_chk", stringResource(R.string.notes_new_checklist), null, catAction, Icons.Rounded.Checklist) {
                onDismiss(); onNewChecklist()
            },
        )
        add(
            PaletteItem("a_draw", stringResource(R.string.notes_dial_drawing), null, catAction, Icons.Rounded.Draw) {
                onDismiss(); onNewDrawing()
            },
        )
        add(
            PaletteItem("a_undone", stringResource(R.string.cmd_action_filter_undone), null, catAction, Icons.Rounded.PendingActions) {
                onDismiss(); onFilterUndone()
            },
        )
        if (longestNote != null) {
            add(
                PaletteItem(
                    "a_longest",
                    stringResource(R.string.cmd_action_open_longest),
                    longestNote.note.title.ifBlank { untitled },
                    catAction,
                    Icons.Rounded.MenuBook,
                ) {
                    onDismiss(); onOpenNote(longestNote.note.id)
                },
            )
        }
        if (onImportMarkdown != null) {
            add(
                PaletteItem("a_md", stringResource(R.string.cmd_action_import_md), null, catAction, Icons.Rounded.Code) {
                    onDismiss(); onImportMarkdown()
                },
            )
        }
        add(
            PaletteItem("a_graph", stringResource(R.string.notes_graph_title), null, catAction, Icons.Outlined.Hub) {
                onDismiss(); onOpenGraph()
            },
        )
        add(
            PaletteItem("a_view", stringResource(R.string.cmd_action_cycle_view), null, catAction, Icons.Rounded.ViewModule) {
                onDismiss(); onCycleViewMode()
            },
        )
        add(
            PaletteItem("a_theme", stringResource(R.string.cmd_action_toggle_theme), null, catAction, Icons.Rounded.DarkMode) {
                onDismiss(); onToggleTheme()
            },
        )
        add(
            PaletteItem("a_set", stringResource(R.string.drawer_settings), null, catAction, Icons.Outlined.Settings) {
                onDismiss(); onOpenSettings()
            },
        )
    }

    val needle = remember(query) { SearchKey.normalize(query) }
    val items = remember(needle, notes, notebooks, tags, templates, smartReminder, smartReminderLabel) {
        val out = mutableListOf<PaletteItem>()
        if (smartReminder != null && smartReminderLabel != null && onCreateSmartReminder != null) {
            out += PaletteItem(
                key = "smart_reminder",
                title = smartReminderLabel,
                subtitle = null,
                category = catAction,
                icon = Icons.Rounded.AlarmAdd,
                onClick = {
                    val text = query.trim()
                    onDismiss()
                    onCreateSmartReminder(text, smartReminder.triggerAtMillis)
                },
            )
        }
        out += actions.filter { needle.isEmpty() || SearchKey.matches(SearchKey.normalize(it.title), needle) }

        val activeNotes = notes.filter { !it.note.trashed }
        out += activeNotes
            .filter { row ->
                if (needle.isEmpty()) true
                else {
                    val key = row.note.searchKey.ifEmpty {
                        SearchKey.normalize("${row.note.title} ${if (row.note.locked) "" else row.note.body}")
                    }
                    SearchKey.matches(key, needle)
                }
            }
            .take(if (needle.isEmpty()) 5 else 15)
            .map { row ->
                PaletteItem(
                    key = "n_${row.note.id}",
                    title = row.note.title.ifBlank { untitled },
                    subtitle = if (row.note.locked) "•••" else row.note.notebook.ifBlank { null },
                    category = catNote,
                    icon = Icons.Outlined.Description,
                    onClick = { onDismiss(); onOpenNote(row.note.id) },
                )
            }

        out += notebooks
            .filter { needle.isEmpty() || SearchKey.matches(SearchKey.normalize(it), needle) }
            .take(6)
            .map { nb ->
                PaletteItem("nb_$nb", nb, null, catNotebook, Icons.Outlined.Folder) {
                    onDismiss(); onSelectNotebook(nb)
                }
            }

        out += tags
            .filter { needle.isEmpty() || SearchKey.matches(SearchKey.normalize(it), needle) }
            .take(6)
            .map { t ->
                PaletteItem("t_$t", "#$t", null, catTag, Icons.Outlined.Label) {
                    onDismiss(); onSelectTag(t)
                }
            }

        out += templates
            .filter { needle.isEmpty() || SearchKey.matches(SearchKey.normalize(it.name), needle) }
            .take(5)
            .map { tpl ->
                PaletteItem("tpl_${tpl.id}", tpl.name, null, catTemplate, Icons.Rounded.AutoAwesome) {
                    onDismiss(); onApplyTemplate(tpl.id)
                }
            }
        out
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 520.dp)
                .testTag("command_palette_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(100) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .focusRequester(focusRequester)
                        .testTag("command_palette_input"),
                    placeholder = { Text(stringResource(R.string.cmd_palette_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { if (query.isNotEmpty()) query = "" else onDismiss() }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.notes_cd_close_search))
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                )
                HorizontalDivider()
                if (items.isEmpty()) {
                    Text(
                        text = stringResource(R.string.notes_empty_search),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp).align(Alignment.CenterHorizontally),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    ) {
                        items(items, key = { it.key }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = item.onClick)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("cmd_item_${item.key}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!item.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        item { Spacer(Modifier.height(6.dp)) }
                    }
                }
            }
        }
    }
}
