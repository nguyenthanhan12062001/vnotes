package com.an.notes.feature.notes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.ui.R as CoreR

/**
 * Màn hình danh sách ghi chú.
 *
 * Screen chỉ nhận state + callback (không tự tạo ViewModel) để module feature
 * không phụ thuộc vào navigation của app và dễ test/preview.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotesScreen(
    state: NotesUiState,
    tags: List<String>,
    onQuery: (String) -> Unit,
    onFilter: (NoteFilter) -> Unit,
    onSort: (SortMode) -> Unit,
    onTagFilter: (String?) -> Unit,
    onFavoritesOnly: (Boolean) -> Unit,
    onOpen: (Long) -> Unit,
    onNew: () -> Unit,
    onAction: (NoteAction, NoteWithTags) -> Unit,
    onEmptyTrash: () -> Unit,
    onSettings: () -> Unit,
) {
    var sheetNote by remember { mutableStateOf<NoteWithTags?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreR.string.app_name)) },
                actions = {
                    if (state.filter == NoteFilter.TRASH && state.notes.isNotEmpty()) {
                        IconButton(onClick = onEmptyTrash) {
                            Icon(
                                Icons.Default.DeleteForever,
                                contentDescription = stringResource(R.string.notes_cd_empty_trash),
                            )
                        }
                    }
                    IconButton(onClick = onSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = stringResource(CoreR.string.action_settings),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.notes_new)) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SearchField(query = state.query, onQuery = onQuery)

            NotesFilterRow(
                filter = state.filter,
                trashCount = state.trashCount,
                favoritesOnly = state.favoritesOnly,
                sort = state.sort,
                onFilter = onFilter,
                onFavoritesOnly = onFavoritesOnly,
                onSort = onSort,
            )

            if (tags.isNotEmpty()) {
                TagFilterRow(
                    tags = tags,
                    selectedTag = state.selectedTag,
                    onTagFilter = onTagFilter,
                )
            }

            if (state.notes.isEmpty()) {
                EmptyState(filter = state.filter, hasQuery = state.query.isNotBlank())
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items = state.notes, key = { it.note.id }) { row ->
                        NoteCard(
                            row = row,
                            onClick = { onOpen(row.note.id) },
                            onLongClick = { sheetNote = row },
                        )
                    }
                }
            }
        }
    }

    val target = sheetNote
    if (target != null) {
        ModalBottomSheet(
            onDismissRequest = { sheetNote = null },
            sheetState = sheetState,
        ) {
            SheetActions(
                row = target,
                filter = state.filter,
                onAction = { action ->
                    onAction(action, target)
                    sheetNote = null
                },
            )
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text(stringResource(R.string.notes_search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.notes_search_clear),
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagFilterRow(
    tags: List<String>,
    selectedTag: String?,
    onTagFilter: (String?) -> Unit,
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            FilterChip(
                selected = selectedTag == tag,
                onClick = { onTagFilter(if (selectedTag == tag) null else tag) },
                label = { Text("#$tag") },
            )
        }
    }
}

@Composable
private fun EmptyState(filter: NoteFilter, hasQuery: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = when {
                hasQuery -> stringResource(R.string.notes_empty_search)
                filter == NoteFilter.TRASH -> stringResource(R.string.notes_empty_trash_hint)
                filter == NoteFilter.ARCHIVED -> stringResource(R.string.notes_empty_archived)
                else -> stringResource(R.string.notes_empty_all)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Hàng chip lọc + menu sắp xếp; cuộn ngang nên không tràn trên màn hình nhỏ. */
@Composable
private fun NotesFilterRow(
    filter: NoteFilter,
    trashCount: Int,
    favoritesOnly: Boolean,
    sort: SortMode,
    onFilter: (NoteFilter) -> Unit,
    onFavoritesOnly: (Boolean) -> Unit,
    onSort: (SortMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = filter == NoteFilter.ACTIVE,
            onClick = { onFilter(NoteFilter.ACTIVE) },
            label = { Text(stringResource(R.string.notes_filter_active)) },
        )
        FilterChip(
            selected = filter == NoteFilter.ARCHIVED,
            onClick = { onFilter(NoteFilter.ARCHIVED) },
            label = { Text(stringResource(R.string.notes_filter_archived)) },
        )
        FilterChip(
            selected = filter == NoteFilter.TRASH,
            onClick = { onFilter(NoteFilter.TRASH) },
            label = { Text(stringResource(R.string.notes_filter_trash, trashCount)) },
        )
        FilterChip(
            selected = favoritesOnly,
            onClick = { onFavoritesOnly(!favoritesOnly) },
            label = { Text(stringResource(R.string.notes_filter_favorites)) },
            leadingIcon = {
                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
            },
        )
        SortMenu(current = sort, onSelect = onSort)
    }
}
