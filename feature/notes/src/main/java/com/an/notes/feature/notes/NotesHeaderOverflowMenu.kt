package com.an.notes.feature.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.ViewKanban
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.NotesViewMode
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.locale.LocalAppLanguage
import com.an.notes.core.ui.locale.ProvideAppLocale

/** Menu xổ xuống gọn gàng trên thanh tiêu đề màn hình chính (nhường chỗ cho thương hiệu VNotes). */
@Composable
fun NotesHeaderOverflowMenu(
    viewMode: NotesViewMode,
    showCalendarView: Boolean,
    sort: SortMode,
    onSelectViewMode: (NotesViewMode) -> Unit,
    onToggleCalendarView: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenGraph: () -> Unit,
    onSort: (SortMode) -> Unit,
    onSettings: () -> Unit,
    onImportMarkdown: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val appLanguage = LocalAppLanguage.current

    // Giải quyết toàn bộ chuỗi ở scope cha (ngoài Popup window của DropdownMenu) để không bị rơi về ngôn ngữ hệ thống.
    val actionMoreCd = stringResource(CoreR.string.action_more)
    val layoutTitle = stringResource(R.string.notes_cd_toggle_layout)
    val viewGridCd = stringResource(R.string.view_mode_grid)
    val viewListCd = stringResource(R.string.view_mode_list)
    val viewKanbanCd = stringResource(R.string.view_mode_kanban)
    val viewTimelineCd = stringResource(R.string.view_mode_timeline)
    val calendarLabel = stringResource(R.string.notes_cd_calendar)
    val commandPaletteLabel = stringResource(R.string.cmd_palette_title)
    val graphLabel = stringResource(R.string.notes_graph_title)
    val sortHeader = stringResource(R.string.notes_cd_sort)
    val sortLabels = listOf(
        SortMode.UPDATED_DESC to stringResource(R.string.notes_sort_updated_desc),
        SortMode.UPDATED_ASC to stringResource(R.string.notes_sort_updated_asc),
        SortMode.CREATED_DESC to stringResource(R.string.notes_sort_created_desc),
        SortMode.TITLE_ASC to stringResource(R.string.notes_sort_title_asc),
    )
    val settingsLabel = stringResource(CoreR.string.action_settings)
    val importMdLabel = stringResource(R.string.notes_import_md)

    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("header_more_menu_button"),
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = actionMoreCd,
                modifier = Modifier.size(22.dp),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.testTag("header_more_menu"),
        ) {
            ProvideAppLocale(language = appLanguage) {
                Text(
                    text = layoutTitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val modes = listOf(
                        Triple(NotesViewMode.GRID, Icons.Default.GridView, viewGridCd),
                        Triple(NotesViewMode.LIST, Icons.AutoMirrored.Filled.ViewList, viewListCd),
                        Triple(NotesViewMode.KANBAN, Icons.Default.ViewKanban, viewKanbanCd),
                        Triple(NotesViewMode.TIMELINE, Icons.Default.Timeline, viewTimelineCd),
                    )
                    modes.forEach { (mode, icon, label) ->
                        val active = !showCalendarView && viewMode == mode
                        IconToggleButton(
                            checked = active,
                            onCheckedChange = {
                                expanded = false
                                onSelectViewMode(mode)
                            },
                            modifier = Modifier.testTag("menu_view_${mode.name}"),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = if (showCalendarView) primary else MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    trailingIcon = if (showCalendarView) {
                        { Icon(Icons.Default.Check, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    text = { Text(calendarLabel) },
                    onClick = {
                        expanded = false
                        onToggleCalendarView()
                    },
                    modifier = Modifier.testTag("menu_calendar_button"),
                )
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                    text = { Text(commandPaletteLabel) },
                    onClick = {
                        expanded = false
                        onOpenCommandPalette()
                    },
                    modifier = Modifier.testTag("open_command_palette_button"),
                )
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Default.Hub, contentDescription = null) },
                    text = { Text(graphLabel) },
                    onClick = {
                        expanded = false
                        onOpenGraph()
                    },
                    modifier = Modifier.testTag("open_graph_button"),
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    text = sortHeader,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                sortLabels.forEach { (mode, label) ->
                    val selected = sort == mode
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        trailingIcon = if (selected) {
                            { Icon(Icons.Default.Check, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp)) }
                        } else {
                            null
                        },
                        onClick = {
                            expanded = false
                            onSort(mode)
                        },
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                if (onImportMarkdown != null) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) },
                        text = { Text(importMdLabel) },
                        onClick = {
                            expanded = false
                            onImportMarkdown()
                        },
                        modifier = Modifier.testTag("import_md_button"),
                    )
                }
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    text = { Text(settingsLabel) },
                    onClick = {
                        expanded = false
                        onSettings()
                    },
                    modifier = Modifier.testTag("settings_button"),
                )
            }
        }
    }
}
