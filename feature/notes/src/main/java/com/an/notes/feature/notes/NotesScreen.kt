package com.an.notes.feature.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.ViewKanban
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import android.content.ClipData
import android.content.ClipboardManager
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.common.text.MarkdownDetector
import com.an.notes.core.common.text.Sanitizer
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.NotebookCoverStyle
import com.an.notes.core.common.settings.NotesViewMode
import com.an.notes.core.data.db.NoteTemplateEntity
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.data.db.NotebookEntity
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.theme.LocalAppStyle
import com.an.notes.core.ui.theme.LocalIsDarkTheme
import com.an.notes.core.ui.theme.LocalPaperPattern
import com.an.notes.core.ui.theme.NotebookCoverCard
import com.an.notes.core.ui.theme.NotebookShelfLedge
import com.an.notes.core.ui.theme.notebookPaper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Màn hình chính phong cách **Google Keep**:
 * - Thanh tìm kiếm dạng viên thuốc nổi tích hợp logo VNotes, chuyển Lưới/Danh sách, Cài đặt.
 * - Phân tách rõ nhóm Đã ghim (PINNED) & Khác (OTHERS).
 * - Lưới so le 2 cột (Staggered Grid) hoặc danh sách 1 cột.
 * - Thanh thao tác nhanh phía dưới (tạo Checklist / Ghi chú định dạng / Nút + nổi).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    state: NotesUiState,
    tags: List<String>,
    viewMode: NotesViewMode,
    onToggleViewMode: () -> Unit,
    onQuery: (String) -> Unit,
    onFilter: (NoteFilter) -> Unit,
    onSort: (SortMode) -> Unit,
    onTagFilter: (String?) -> Unit,
    onFavoritesOnly: (Boolean) -> Unit,
    onOpen: (Long) -> Unit,
    onNew: () -> Unit,
    onNewChecklist: () -> Unit,
    onAction: (NoteAction, NoteWithTags) -> Unit,
    onPickColor: (Long, Int) -> Unit,
    onEmptyTrash: () -> Unit,
    onSettings: () -> Unit,
    notebooks: List<String> = emptyList(),
    templates: List<NoteTemplateEntity> = emptyList(),
    onNotebookFilter: (String?) -> Unit = {},
    onRemindersOnly: (Boolean) -> Unit = {},
    onLockedOnly: (Boolean) -> Unit = {},
    onColorFilter: (Int?) -> Unit = {},
    onToggleSelect: (Long) -> Unit = {},
    onSelectAll: () -> Unit = {},
    onClearSelect: () -> Unit = {},
    onMoveNotebook: (Long, String) -> Unit = { _, _ -> },
    onBatchPin: () -> Unit = {},
    onBatchColor: (Int) -> Unit = {},
    onBatchNotebook: (String) -> Unit = {},
    onBatchArchive: () -> Unit = {},
    onBatchTrash: () -> Unit = {},
    onBatchRestore: () -> Unit = {},
    onBatchDeleteForever: () -> Unit = {},
    onNewFromTemplate: (Long) -> Unit = {},
    onDeleteTemplate: (Long) -> Unit = {},
    notebookCovers: Map<String, NotebookEntity> = emptyMap(),
    onSaveNotebookCover: (NotebookEntity) -> Unit = {},
    requestFocusSearch: Boolean = false,
    onSearchFocusConsumed: () -> Unit = {},
    bottomDockStyle: BottomDockStyle = BottomDockStyle.CLASSIC,
    onNewDrawing: () -> Unit = {},
    onNewAudio: () -> Unit = {},
    graphNotes: List<NoteWithTags> = state.notes,
    dashboardSummary: DashboardSummary = DashboardSummary(),
    showDashboard: Boolean = true,
    onResetFilters: () -> Unit = { onFilter(NoteFilter.ACTIVE) },
    onSavePinnedOrder: (List<Long>) -> Unit = {},
    onToggleThemeMode: () -> Unit = {},
    onSelectViewMode: (NotesViewMode) -> Unit = { onToggleViewMode() },
    searchQuery: String = state.query,
    recentQueries: List<String> = emptyList(),
    onRecordQuery: (String) -> Unit = {},
    onToggleChecklistItem: (Long, String) -> Unit = { _, _ -> },
    onQuickCreate: (String, Boolean, Long?) -> Unit = { _, _, _ -> },
    onQuickReminder: (Long, Long) -> Unit = { _, _ -> },
    onCompleteReminder: (Long) -> Unit = {},
    onSnoozeReminder: (Long) -> Unit = {},
    onMergeSelected: (String) -> Unit = {},
    onImportMarkdown: (String, String) -> Unit = { _, _ -> },
    onCreateNoteWithReminder: (Long) -> Unit = {},
) {
    var sheetNote by remember { mutableStateOf<NoteWithTags?>(null) }
    var notebookTargetId by remember { mutableStateOf<Long?>(null) }
    var editingNotebookCover by remember { mutableStateOf<String?>(null) }
    var showBatchNotebookDialog by remember { mutableStateOf(false) }
    var showBatchColorSheet by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var showTaskHub by remember { mutableStateOf(false) }
    var showColorFilters by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showCalendarView by remember { mutableStateOf(false) }
    var showGraphDialog by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }
    var showPinnedReorder by remember { mutableStateOf(false) }
    var searchExpanded by remember { mutableStateOf(false) }
    var speedDialOpen by remember { mutableStateOf(false) }
    val isSearchOpen = searchExpanded || searchQuery.isNotEmpty()
    val searchFocusRequester = remember { FocusRequester() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isFloatingDock = bottomDockStyle == BottomDockStyle.FLOATING_DOCK
    val archivedMsg = stringResource(R.string.swipe_snackbar_archived)
    val trashedMsg = stringResource(R.string.swipe_snackbar_trashed)
    val undoLabel = stringResource(R.string.swipe_undo)
    val copiedToastMsg = stringResource(R.string.notes_copied_toast)
    val mdErrorMsg = stringResource(R.string.notes_import_md_error)
    val mergedDoneMsg = stringResource(R.string.notes_merge_done)
    val reminderFmt = remember { SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()) }

    val mdLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    var fileName: String? = null
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) fileName = c.getString(0)
                    }
                    val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader().use { reader ->
                            val buf = CharArray(Sanitizer.MAX_BODY)
                            val read = reader.read(buf)
                            if (read > 0) String(buf, 0, read) else ""
                        }
                    }
                    if (text == null) null else fileName to text
                }.getOrNull()
            }
            if (loaded == null) {
                snackbarHostState.showSnackbar(mdErrorMsg)
            } else {
                val (fileName, rawContent) = loaded
                val cleanBody = Sanitizer.body(rawContent)
                val title = MarkdownDetector.suggestTitleFromMarkdown(fileName, cleanBody)
                onImportMarkdown(title, cleanBody)
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = isSearchOpen && !state.isSelectionMode && !speedDialOpen && !drawerState.isOpen) {
        onQuery("")
        searchExpanded = false
    }

    LaunchedEffect(requestFocusSearch) {
        if (requestFocusSearch) {
            searchExpanded = true
            onSearchFocusConsumed()
        }
    }
    val appStyle = LocalAppStyle.current
    val paperPattern = LocalPaperPattern.current
    val isNotebookMode = appStyle == AppStyle.NOTEBOOK
    val darkTheme = LocalIsDarkTheme.current

    val pinnedNotes = remember(state.notes) { state.notes.filter { it.note.pinned } }
    val otherNotes = remember(state.notes) { state.notes.filterNot { it.note.pinned } }
    val showSections = pinnedNotes.isNotEmpty() && otherNotes.isNotEmpty() && state.filter != NoteFilter.TRASH

    val gridSpacing = com.an.notes.core.ui.theme.cardGridSpacing(
        com.an.notes.core.ui.theme.LocalCardDensity.current,
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !state.isSelectionMode && !isSearchOpen,
        drawerContent = {
            NotesDrawerSheet(
                state = state,
                summary = dashboardSummary,
                notebooks = notebooks,
                tags = tags,
                isOpen = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open,
                onSelectAll = {
                    scope.launch { drawerState.close() }
                    showCalendarView = false
                    onResetFilters()
                },
                onSelectFavorites = {
                    scope.launch { drawerState.close() }
                    showCalendarView = false
                    onResetFilters()
                    onFavoritesOnly(true)
                },
                onSelectReminders = {
                    scope.launch { drawerState.close() }
                    showCalendarView = false
                    onResetFilters()
                    onRemindersOnly(true)
                },
                onSelectLocked = {
                    scope.launch { drawerState.close() }
                    showCalendarView = false
                    onResetFilters()
                    onLockedOnly(true)
                },
                onSelectArchived = {
                    scope.launch { drawerState.close() }
                    showCalendarView = false
                    onResetFilters()
                    onFilter(NoteFilter.ARCHIVED)
                },
                onSelectTrash = {
                    scope.launch { drawerState.close() }
                    showCalendarView = false
                    onResetFilters()
                    onFilter(NoteFilter.TRASH)
                },
                onSelectNotebook = { nb ->
                    scope.launch { drawerState.close() }
                    showCalendarView = false
                    onResetFilters()
                    onNotebookFilter(nb)
                },
                onSelectTag = { tag ->
                    scope.launch { drawerState.close() }
                    showCalendarView = false
                    onResetFilters()
                    onTagFilter(tag)
                },
                onOpenTemplates = {
                    scope.launch { drawerState.close() }
                    showTemplatesSheet = true
                },
                onOpenGraph = {
                    scope.launch { drawerState.close() }
                    showGraphDialog = true
                },
                onOpenCommandPalette = {
                    scope.launch { drawerState.close() }
                    showCommandPalette = true
                },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    onSettings()
                },
            )
        },
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isFloatingDock) {
                    KeepBottomBar(
                        onNewChecklist = onNewChecklist,
                        onNewRichNote = onNew,
                        onOpenTemplates = { showTemplatesSheet = true },
                        onEmptyTrash = if (state.filter == NoteFilter.TRASH && state.notes.isNotEmpty()) onEmptyTrash else null,
                    )
                }
            },
            floatingActionButton = {
                if (!isFloatingDock) {
                    FloatingActionButton(
                        onClick = onNew,
                        shape = RoundedCornerShape(if (isNotebookMode) 14.dp else 18.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                        modifier = Modifier.testTag("new_note_fab"),
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = stringResource(R.string.notes_new),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
            if (state.isSelectionMode) {
                MultiSelectTopBar(
                    selectedCount = state.selectedIds.size,
                    isTrash = state.filter == NoteFilter.TRASH,
                    onClose = onClearSelect,
                    onSelectAll = onSelectAll,
                    onPin = onBatchPin,
                    onColor = { showBatchColorSheet = true },
                    onMoveNotebook = { showBatchNotebookDialog = true },
                    onArchive = onBatchArchive,
                    onTrash = onBatchTrash,
                    onRestore = onBatchRestore,
                    onDeleteForever = onBatchDeleteForever,
                    onMerge = { showMergeDialog = true },
                )
            } else {
                KeepHeaderBar(
                    query = searchQuery,
                    searchExpanded = isSearchOpen,
                    viewMode = viewMode,
                    showCalendarView = showCalendarView,
                    sort = state.sort,
                    searchFocusRequester = searchFocusRequester,
                    onExpandSearch = { searchExpanded = true },
                    onCollapseSearch = {
                        onQuery("")
                        searchExpanded = false
                    },
                    onQuery = onQuery,
                    onToggleViewMode = {
                        showCalendarView = false
                        onToggleViewMode()
                    },
                    onSelectViewMode = { mode ->
                        showCalendarView = false
                        onSelectViewMode(mode)
                    },
                    onToggleCalendarView = { showCalendarView = !showCalendarView },
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onOpenCommandPalette = { showCommandPalette = true },
                    onOpenGraph = { showGraphDialog = true },
                    onSort = onSort,
                    onSettings = onSettings,
                    onImportMarkdown = {
                        mdLauncher.launch(arrayOf("text/markdown", "text/plain", "text/*", "*/*"))
                    },
                )
                if (isSearchOpen) {
                    SearchAssistantBar(
                        query = searchQuery,
                        recentQueries = recentQueries,
                        onQueryChange = onQuery,
                    )
                }
            }

            NotesFilterRow(
                filter = state.filter,
                trashCount = state.trashCount,
                favoritesOnly = state.favoritesOnly,
                remindersOnly = state.remindersOnly,
                lockedOnly = state.lockedOnly,
                colorFilterActive = state.colorFilter != null || showColorFilters,
                onFilter = onFilter,
                onFavoritesOnly = onFavoritesOnly,
                onRemindersOnly = onRemindersOnly,
                onLockedOnly = onLockedOnly,
                onToggleColorFilters = { showColorFilters = !showColorFilters },
            )

            if (showColorFilters || state.colorFilter != null) {
                ColorFilterRow(
                    selectedColor = state.colorFilter,
                    onSelect = onColorFilter,
                )
            }

            if (notebooks.isNotEmpty()) {
                if (isNotebookMode && !showCalendarView) {
                    NotebookCoversShelf(
                        notebooks = notebooks,
                        notes = state.notes,
                        covers = notebookCovers,
                        selectedNotebook = state.selectedNotebook,
                        onSelectNotebook = onNotebookFilter,
                        onEditCover = { editingNotebookCover = it },
                    )
                } else {
                    NotebookFilterRow(
                        notebooks = notebooks,
                        selectedNotebook = state.selectedNotebook,
                        onNotebookFilter = onNotebookFilter,
                        onEditSelectedCover = { state.selectedNotebook?.let { editingNotebookCover = it } },
                    )
                }
            }

            if (tags.isNotEmpty()) {
                TagFilterRow(
                    tags = tags,
                    selectedTag = state.selectedTag,
                    onTagFilter = onTagFilter,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (isNotebookMode) {
                            Modifier.notebookPaper(
                                pattern = paperPattern,
                                darkTheme = darkTheme,
                                showMarginLine = false,
                                showBindingHoles = false,
                                lineSpacingDp = 32.dp,
                            )
                        } else {
                            Modifier
                        },
                    ),
            ) {
            Column(modifier = Modifier.fillMaxSize()) {
            val shouldShowDashboard = showDashboard &&
                !isSearchOpen &&
                !showCalendarView &&
                state.filter == NoteFilter.ACTIVE &&
                state.selectedTag == null &&
                state.selectedNotebook == null &&
                !state.favoritesOnly && !state.remindersOnly && !state.lockedOnly &&
                state.colorFilter == null &&
                graphNotes.isNotEmpty()

            if (shouldShowDashboard) {
                BentoDashboardCard(
                    summary = dashboardSummary,
                    onOpenNote = onOpen,
                    onOpenReminders = {
                        onResetFilters()
                        onRemindersOnly(true)
                    },
                    onOpenTaskHub = { showTaskHub = true },
                    onCompleteReminder = onCompleteReminder,
                    onSnoozeReminder = onSnoozeReminder,
                )
            }

            if (state.filter == NoteFilter.ACTIVE && !isSearchOpen && !showCalendarView && !state.isSelectionMode) {
                InlineQuickCaptureBar(
                    onSubmit = onQuickCreate,
                )
            }

            AnimatedContent(
                targetState = Triple(showCalendarView, state.notes.isEmpty(), viewMode),
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "notes_body_mode",
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { (calOpen, isEmpty, mode) ->
            if (calOpen) {
                CalendarNotesView(
                    notes = state.notes,
                    onOpen = { id ->
                        if (searchQuery.isNotBlank()) onRecordQuery(searchQuery)
                        onOpen(id)
                    },
                    onLongClick = { row ->
                        if (state.isSelectionMode) onToggleSelect(row.note.id) else sheetNote = row
                    },
                    onCreateNoteForDay = onCreateNoteWithReminder,
                )
            } else if (isEmpty) {
                EmptyState(
                    filter = state.filter,
                    hasQuery = state.query.isNotBlank(),
                    isNotebookMode = isNotebookMode,
                )
            } else when (mode) {
                NotesViewMode.KANBAN -> KanbanNotesView(
                    notes = state.notes,
                    notebooks = notebooks,
                    onNoteClick = { row ->
                        if (state.isSelectionMode) onToggleSelect(row.note.id)
                        else {
                            if (searchQuery.isNotBlank()) onRecordQuery(searchQuery)
                            onOpen(row.note.id)
                        }
                    },
                    onMoveToNotebook = onMoveNotebook,
                    onToggleChecklistItem = onToggleChecklistItem,
                    contentPadding = PaddingValues(
                        top = 4.dp,
                        bottom = if (isFloatingDock) 104.dp else 24.dp,
                    ),
                )
                NotesViewMode.TIMELINE -> TimelineNotesView(
                    notes = state.notes,
                    onNoteClick = { row ->
                        if (state.isSelectionMode) onToggleSelect(row.note.id) else onOpen(row.note.id)
                    },
                    contentPadding = PaddingValues(
                        top = 4.dp,
                        bottom = if (isFloatingDock) 104.dp else 24.dp,
                    ),
                )
                NotesViewMode.GRID -> LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 8.dp,
                        bottom = if (isFloatingDock) 104.dp else 24.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gridSpacing),
                    verticalItemSpacing = gridSpacing,
                ) {
                    if (showSections) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                SectionLabel(stringResource(R.string.notes_section_pinned))
                                if (pinnedNotes.size >= 2) {
                                    IconButton(
                                        onClick = { showPinnedReorder = true },
                                        modifier = Modifier.testTag("reorder_pinned_button"),
                                    ) {
                                        Icon(
                                            Icons.Default.SwapVert,
                                            contentDescription = stringResource(R.string.pinned_reorder_cd),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                        staggeredItems(items = pinnedNotes, key = { it.note.id }) { row ->
                            NoteCard(
                                row = row,
                                isSelected = row.note.id in state.selectedIds,
                                searchQuery = state.query,
                                onClick = {
                                    if (state.isSelectionMode) onToggleSelect(row.note.id)
                                    else {
                                        if (searchQuery.isNotBlank()) onRecordQuery(searchQuery)
                                        onOpen(row.note.id)
                                    }
                                },
                                onLongClick = {
                                    if (state.isSelectionMode) onToggleSelect(row.note.id) else sheetNote = row
                                },
                                onToggleChecklistItem = if (!row.note.locked) { itemId ->
                                    onToggleChecklistItem(row.note.id, itemId)
                                } else null,
                            )
                        }
                        item(span = StaggeredGridItemSpan.FullLine) {
                            SectionLabel(
                                stringResource(R.string.notes_section_others),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        staggeredItems(items = otherNotes, key = { it.note.id }) { row ->
                            NoteCard(
                                row = row,
                                isSelected = row.note.id in state.selectedIds,
                                searchQuery = state.query,
                                onClick = {
                                    if (state.isSelectionMode) onToggleSelect(row.note.id)
                                    else {
                                        if (searchQuery.isNotBlank()) onRecordQuery(searchQuery)
                                        onOpen(row.note.id)
                                    }
                                },
                                onLongClick = {
                                    if (state.isSelectionMode) onToggleSelect(row.note.id) else sheetNote = row
                                },
                                onToggleChecklistItem = if (!row.note.locked) { itemId ->
                                    onToggleChecklistItem(row.note.id, itemId)
                                } else null,
                            )
                        }
                    } else {
                        staggeredItems(items = state.notes, key = { it.note.id }) { row ->
                            NoteCard(
                                row = row,
                                isSelected = row.note.id in state.selectedIds,
                                searchQuery = state.query,
                                onClick = {
                                    if (state.isSelectionMode) onToggleSelect(row.note.id)
                                    else {
                                        if (searchQuery.isNotBlank()) onRecordQuery(searchQuery)
                                        onOpen(row.note.id)
                                    }
                                },
                                onLongClick = {
                                    if (state.isSelectionMode) onToggleSelect(row.note.id) else sheetNote = row
                                },
                                onToggleChecklistItem = if (!row.note.locked) { itemId ->
                                    onToggleChecklistItem(row.note.id, itemId)
                                } else null,
                            )
                        }
                    }
                }
                NotesViewMode.LIST -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 8.dp,
                        bottom = if (isFloatingDock) 104.dp else 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(gridSpacing),
                ) {
                    val renderSwipeRow: @Composable (NoteWithTags) -> Unit = { row ->
                        SwipeableNoteRow(
                            row = row,
                            isTrashMode = state.filter == NoteFilter.ARCHIVED,
                            onSwipePin = { onAction(NoteAction.TOGGLE_PIN, row) },
                            onSwipeArchiveOrTrash = {
                                val trashAction = state.filter == NoteFilter.ARCHIVED
                                val act = if (trashAction) NoteAction.TRASH else NoteAction.TOGGLE_ARCHIVE
                                onAction(act, row)
                                scope.launch {
                                    val res = snackbarHostState.showSnackbar(
                                        message = if (trashAction) trashedMsg else archivedMsg,
                                        actionLabel = undoLabel,
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        onAction(
                                            if (trashAction) NoteAction.RESTORE else NoteAction.TOGGLE_ARCHIVE,
                                            row,
                                        )
                                    }
                                }
                            },
                        ) {
                            NoteCard(
                                row = row,
                                isSelected = row.note.id in state.selectedIds,
                                searchQuery = state.query,
                                onClick = {
                                    if (state.isSelectionMode) onToggleSelect(row.note.id)
                                    else {
                                        if (searchQuery.isNotBlank()) onRecordQuery(searchQuery)
                                        onOpen(row.note.id)
                                    }
                                },
                                onLongClick = {
                                    if (state.isSelectionMode) onToggleSelect(row.note.id) else sheetNote = row
                                },
                                onToggleChecklistItem = if (!row.note.locked) { itemId ->
                                    onToggleChecklistItem(row.note.id, itemId)
                                } else null,
                            )
                        }
                    }
                    if (showSections) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                SectionLabel(stringResource(R.string.notes_section_pinned))
                                if (pinnedNotes.size >= 2) {
                                    IconButton(onClick = { showPinnedReorder = true }) {
                                        Icon(
                                            Icons.Default.SwapVert,
                                            contentDescription = stringResource(R.string.pinned_reorder_cd),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                        items(items = pinnedNotes, key = { it.note.id }) { row -> renderSwipeRow(row) }
                        item {
                            SectionLabel(
                                stringResource(R.string.notes_section_others),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        items(items = otherNotes, key = { it.note.id }) { row -> renderSwipeRow(row) }
                    } else {
                        items(items = state.notes, key = { it.note.id }) { row -> renderSwipeRow(row) }
                    }
                }
            }
            }
            }
            }
        }
        }

        if (isFloatingDock && !state.isSelectionMode) {
            FloatingNotesDockOverlay(
                speedDialOpen = speedDialOpen,
                isNotebookMode = isNotebookMode,
                onToggleSpeedDial = { speedDialOpen = it },
                onNewText = onNew,
                onNewChecklist = onNewChecklist,
                onNewDrawing = onNewDrawing,
                onNewAudio = onNewAudio,
                onOpenTemplates = { showTemplatesSheet = true },
                onEmptyTrash = if (state.filter == NoteFilter.TRASH && state.notes.isNotEmpty()) onEmptyTrash else null,
            )
        }
    }
    }

    val target = sheetNote
    if (target != null) {
        ModalBottomSheet(
            onDismissRequest = { sheetNote = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            SheetActions(
                row = target,
                filter = state.filter,
                onAction = { action ->
                    onAction(action, target)
                    sheetNote = null
                },
                onPickColor = { color ->
                    onPickColor(target.note.id, color)
                    sheetNote = target.copy(note = target.note.copy(color = color))
                },
                onMoveNotebook = {
                    notebookTargetId = target.note.id
                    sheetNote = null
                },
                onStartSelect = {
                    onToggleSelect(target.note.id)
                    sheetNote = null
                },
                onQuickTonightReminder = {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 20)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                    }
                    onQuickReminder(target.note.id, cal.timeInMillis)
                    sheetNote = null
                    val label = reminderFmt.format(Date(cal.timeInMillis))
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.notes_reminder_set_toast, label),
                        )
                    }
                },
                onQuickTomorrowReminder = {
                    val cal = Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                        set(Calendar.HOUR_OF_DAY, 9)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onQuickReminder(target.note.id, cal.timeInMillis)
                    sheetNote = null
                    val label = reminderFmt.format(Date(cal.timeInMillis))
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            context.getString(R.string.notes_reminder_set_toast, label),
                        )
                    }
                },
                onCopyText = {
                    val plain = RichDocumentCodec.extractPlainText(target.note.body)
                    val combined = buildString {
                        if (target.note.title.isNotBlank()) append(target.note.title)
                        if (plain.isNotBlank()) {
                            if (isNotEmpty()) append("\n\n")
                            append(plain)
                        }
                    }
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText(target.note.title, combined))
                    sheetNote = null
                    scope.launch { snackbarHostState.showSnackbar(copiedToastMsg) }
                },
            )
        }
    }

    val singleNotebookId = notebookTargetId
    if (singleNotebookId != null) {
        MoveToNotebookDialog(
            notebooks = notebooks,
            onDismiss = { notebookTargetId = null },
            onSelect = { nb ->
                onMoveNotebook(singleNotebookId, nb)
                notebookTargetId = null
            },
        )
    }

    if (showBatchNotebookDialog) {
        MoveToNotebookDialog(
            notebooks = notebooks,
            onDismiss = { showBatchNotebookDialog = false },
            onSelect = { nb ->
                onBatchNotebook(nb)
                showBatchNotebookDialog = false
            },
        )
    }

    if (showBatchColorSheet) {
        BatchColorSheet(
            onDismiss = { showBatchColorSheet = false },
            onPick = { color ->
                onBatchColor(color)
                showBatchColorSheet = false
            },
        )
    }

    if (showTemplatesSheet) {
        TemplatesPickerSheet(
            templates = templates,
            onDismiss = { showTemplatesSheet = false },
            onPickTemplate = { tplId ->
                showTemplatesSheet = false
                onNewFromTemplate(tplId)
            },
            onDeleteTemplate = onDeleteTemplate,
        )
    }

    val coverTarget = editingNotebookCover
    if (coverTarget != null) {
        val count = remember(state.notes, coverTarget) {
            state.notes.count { it.note.notebook == coverTarget }
        }
        NotebookCoverDialog(
            notebookName = coverTarget,
            noteCount = count,
            existing = notebookCovers[coverTarget],
            onDismiss = { editingNotebookCover = null },
            onSave = { updated ->
                onSaveNotebookCover(updated)
                editingNotebookCover = null
            },
        )
    }

    if (showGraphDialog) {
        NoteGraphDialog(
            notes = graphNotes,
            onDismiss = { showGraphDialog = false },
            onOpenNote = onOpen,
        )
    }

    if (showCommandPalette) {
        CommandPaletteDialog(
            notes = graphNotes,
            notebooks = notebooks,
            tags = tags,
            templates = templates,
            onDismiss = { showCommandPalette = false },
            onOpenNote = onOpen,
            onSelectNotebook = { nb ->
                showCalendarView = false
                onResetFilters()
                onNotebookFilter(nb)
            },
            onSelectTag = { tag ->
                showCalendarView = false
                onResetFilters()
                onTagFilter(tag)
            },
            onApplyTemplate = onNewFromTemplate,
            onNewNote = onNew,
            onNewChecklist = onNewChecklist,
            onNewDrawing = onNewDrawing,
            onOpenGraph = { showGraphDialog = true },
            onCycleViewMode = {
                showCalendarView = false
                onToggleViewMode()
            },
            onToggleTheme = onToggleThemeMode,
            onOpenSettings = onSettings,
            onFilterUndone = {
                showCalendarView = false
                onResetFilters()
                searchExpanded = true
                onQuery("undone")
            },
            onImportMarkdown = {
                mdLauncher.launch(arrayOf("text/markdown", "text/plain", "text/*", "*/*"))
            },
            onCreateSmartReminder = { text, triggerAt ->
                onQuickCreate(text, false, triggerAt)
                val label = reminderFmt.format(Date(triggerAt))
                scope.launch {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.notes_reminder_set_toast, label),
                    )
                }
            },
        )
    }

    if (showTaskHub) {
        BentoTaskHubDialog(
            notes = graphNotes,
            onDismiss = { showTaskHub = false },
            onToggleItem = onToggleChecklistItem,
            onOpenNote = onOpen,
        )
    }

    if (showMergeDialog && state.selectedIds.size >= 2) {
        MergeNotesDialog(
            selectedCount = state.selectedIds.size,
            onDismiss = { showMergeDialog = false },
            onConfirm = { mergedTitle ->
                showMergeDialog = false
                onMergeSelected(mergedTitle)
                scope.launch { snackbarHostState.showSnackbar(mergedDoneMsg) }
            },
        )
    }

    if (showPinnedReorder && pinnedNotes.size >= 2) {
        PinnedReorderSheet(
            pinnedNotes = pinnedNotes,
            onDismiss = { showPinnedReorder = false },
            onSaveOrder = onSavePinnedOrder,
        )
    }
}

@Composable
private fun KeepHeaderBar(
    query: String,
    searchExpanded: Boolean,
    viewMode: NotesViewMode,
    showCalendarView: Boolean,
    sort: SortMode,
    searchFocusRequester: FocusRequester,
    onExpandSearch: () -> Unit,
    onCollapseSearch: () -> Unit,
    onQuery: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onSelectViewMode: (NotesViewMode) -> Unit,
    onToggleCalendarView: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenGraph: () -> Unit,
    onSort: (SortMode) -> Unit,
    onSettings: () -> Unit,
    onImportMarkdown: (() -> Unit)? = null,
) {
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (searchExpanded) 10.dp else 4.dp,
                vertical = 6.dp,
            ),
        shape = if (searchExpanded) RoundedCornerShape(24.dp) else RoundedCornerShape(0.dp),
        color = if (searchExpanded) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        AnimatedContent(
            targetState = searchExpanded,
            transitionSpec = {
                if (targetState) {
                    (fadeIn(tween(durationMillis = 240, delayMillis = 90)) +
                        slideInHorizontally(tween(durationMillis = 280, delayMillis = 70)) { it / 5 }) togetherWith
                        (fadeOut(tween(durationMillis = 220, delayMillis = 70)) +
                            slideOutHorizontally(tween(durationMillis = 240, delayMillis = 40)) { -it / 6 })
                } else {
                    (fadeIn(tween(durationMillis = 240)) +
                        slideInHorizontally(tween(durationMillis = 260)) { -it / 8 }) togetherWith
                        fadeOut(tween(durationMillis = 180))
                }
            },
            label = "notes_header_search",
        ) { expanded ->
            if (!expanded) {
                val brandRevealed = !searchExpanded
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("open_drawer_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = stringResource(R.string.notes_cd_menu),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    AnimatedVNotesBrand(
                        isRevealed = brandRevealed,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onExpandSearch,
                        modifier = Modifier.testTag("open_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = stringResource(R.string.notes_cd_search),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    NotesHeaderOverflowMenu(
                        viewMode = viewMode,
                        showCalendarView = showCalendarView,
                        sort = sort,
                        onSelectViewMode = onSelectViewMode,
                        onToggleCalendarView = onToggleCalendarView,
                        onOpenCommandPalette = onOpenCommandPalette,
                        onOpenGraph = onOpenGraph,
                        onSort = onSort,
                        onSettings = onSettings,
                        onImportMarkdown = onImportMarkdown,
                    )
                }
            } else {
                LaunchedEffect(Unit) {
                    runCatching { searchFocusRequester.requestFocus() }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(start = 2.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onCollapseSearch,
                        modifier = Modifier.testTag("close_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.notes_cd_close_search),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.notes_search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQuery,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .testTag("search_input"),
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQuery("") },
                            modifier = Modifier.testTag("clear_search_button"),
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.notes_search_clear),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleCalendarView,
                        modifier = Modifier.testTag("toggle_calendar_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = stringResource(R.string.notes_cd_calendar),
                            tint = if (showCalendarView) primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    SortIconButton(
                        current = sort,
                        onSelect = onSort,
                    )
                }
            }
        }
    }
}

/**
 * Logo + chữ **VNotes** với hiệu ứng Text Reveal Animation (chạy chữ từng ký tự kèm
 * quét vùng lộ chữ từ trái sang phải) mỗi khi đóng/mở thanh tìm kiếm.
 */
@Composable
private fun AnimatedVNotesBrand(
    isRevealed: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val displayFont = MaterialTheme.typography.headlineMedium.fontFamily
    val revealProgress = remember { Animatable(0f) }

    LaunchedEffect(isRevealed) {
        if (isRevealed) {
            revealProgress.snapTo(0f)
            revealProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing),
            )
        } else {
            revealProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 220, easing = FastOutLinearInEasing),
            )
        }
    }

    val progress = revealProgress.value
    val word = "VNotes"

    BoxWithConstraints(modifier = modifier) {
        val isCompactBrand = maxWidth < 126.dp
        val logoSize = if (isCompactBrand) 28.dp else 32.dp
        val vFontSize = if (isCompactBrand) 21.sp else 25.sp
        val notesFontSize = if (isCompactBrand) 19.5.sp else 23.sp

        val animatedWordmark = remember(progress, primary, secondary, tertiary, displayFont, isCompactBrand) {
            buildAnnotatedString {
                word.forEachIndexed { index, ch ->
                    val charAlpha = ((progress * 1.65f) - index * 0.11f).coerceIn(0f, 1f)
                    val color = if (index == 0) {
                        secondary
                    } else {
                        lerp(primary, tertiary, (index - 1) / 4f)
                    }
                    withStyle(
                        SpanStyle(
                            color = color.copy(alpha = charAlpha),
                            fontFamily = displayFont,
                            fontWeight = if (index == 0) FontWeight.Black else FontWeight.ExtraBold,
                            fontSize = if (index == 0) vFontSize else notesFontSize,
                            letterSpacing = if (index == 0) (-0.2).sp else (-0.5).sp,
                        ),
                    ) {
                        append(ch)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(CoreR.drawable.img_vnotes_logo),
                contentDescription = stringResource(CoreR.string.app_name),
                modifier = Modifier
                    .size(logoSize)
                    .graphicsLayer {
                        val scale = 0.84f + 0.16f * progress
                        scaleX = scale
                        scaleY = scale
                        alpha = progress.coerceIn(0.15f, 1f)
                    }
                    .clip(RoundedCornerShape(9.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(7.dp))
            Box(modifier = Modifier.clipToBounds()) {
                Text(
                    text = animatedWordmark,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = (1f - progress) * 10.dp.toPx()
                        }
                        .drawWithContent {
                            val revealFraction = (progress * 1.15f).coerceIn(0f, 1f)
                            clipRect(right = size.width * revealFraction) {
                                this@drawWithContent.drawContent()
                            }
                        }
                        .testTag("brand_wordmark"),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 6.dp, bottom = 2.dp),
    )
}

@Composable
private fun KeepBottomBar(
    onNewChecklist: () -> Unit,
    onNewRichNote: () -> Unit,
    onOpenTemplates: () -> Unit,
    onEmptyTrash: (() -> Unit)?,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onNewChecklist,
                modifier = Modifier.testTag("quick_checklist_button"),
            ) {
                Icon(
                    Icons.Default.CheckBox,
                    contentDescription = stringResource(R.string.notes_new_checklist),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onNewRichNote,
                modifier = Modifier.testTag("quick_rich_note_button"),
            ) {
                Icon(
                    Icons.Default.TextFields,
                    contentDescription = stringResource(R.string.notes_new_formatted),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onOpenTemplates,
                modifier = Modifier.testTag("open_templates_button"),
            ) {
                Icon(
                    Icons.Default.Bookmarks,
                    contentDescription = stringResource(R.string.notes_templates_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onEmptyTrash != null) {
                IconButton(
                    onClick = onEmptyTrash,
                    modifier = Modifier.testTag("empty_trash_button"),
                ) {
                    Icon(
                        Icons.Default.DeleteForever,
                        contentDescription = stringResource(R.string.notes_cd_empty_trash),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(CoreR.string.app_name),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.padding(end = 16.dp),
            )
        }
    }
}

@Composable
private fun NotesFilterRow(
    filter: NoteFilter,
    trashCount: Int,
    favoritesOnly: Boolean,
    remindersOnly: Boolean,
    lockedOnly: Boolean,
    colorFilterActive: Boolean,
    onFilter: (NoteFilter) -> Unit,
    onFavoritesOnly: (Boolean) -> Unit,
    onRemindersOnly: (Boolean) -> Unit,
    onLockedOnly: (Boolean) -> Unit,
    onToggleColorFilters: () -> Unit,
) {
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = filter == NoteFilter.ACTIVE,
            onClick = { onFilter(NoteFilter.ACTIVE) },
            shape = RoundedCornerShape(999.dp),
            colors = chipColors,
            label = { Text(stringResource(R.string.notes_filter_active)) },
        )
        FilterChip(
            selected = favoritesOnly,
            onClick = { onFavoritesOnly(!favoritesOnly) },
            shape = RoundedCornerShape(999.dp),
            colors = chipColors,
            label = { Text(stringResource(R.string.notes_filter_favorites)) },
            leadingIcon = {
                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
            },
        )
        FilterChip(
            selected = remindersOnly,
            onClick = { onRemindersOnly(!remindersOnly) },
            shape = RoundedCornerShape(999.dp),
            colors = chipColors,
            label = { Text(stringResource(R.string.notes_filter_reminders)) },
            leadingIcon = {
                Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
            },
        )
        FilterChip(
            selected = lockedOnly,
            onClick = { onLockedOnly(!lockedOnly) },
            shape = RoundedCornerShape(999.dp),
            colors = chipColors,
            label = { Text(stringResource(R.string.notes_filter_locked)) },
            leadingIcon = {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            },
        )
        FilterChip(
            selected = colorFilterActive,
            onClick = onToggleColorFilters,
            shape = RoundedCornerShape(999.dp),
            colors = chipColors,
            label = { Text(stringResource(R.string.notes_filter_color)) },
            leadingIcon = {
                Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
            },
        )
        FilterChip(
            selected = filter == NoteFilter.ARCHIVED,
            onClick = { onFilter(NoteFilter.ARCHIVED) },
            shape = RoundedCornerShape(999.dp),
            colors = chipColors,
            label = { Text(stringResource(R.string.notes_filter_archived)) },
        )
        FilterChip(
            selected = filter == NoteFilter.TRASH,
            onClick = { onFilter(NoteFilter.TRASH) },
            shape = RoundedCornerShape(999.dp),
            colors = chipColors,
            label = { Text(stringResource(R.string.notes_filter_trash, trashCount)) },
        )
    }
}

@Composable
private fun NotebookCoversShelf(
    notebooks: List<String>,
    notes: List<NoteWithTags>,
    covers: Map<String, NotebookEntity>,
    selectedNotebook: String?,
    onSelectNotebook: (String?) -> Unit,
    onEditCover: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 4.dp),
    ) {
        Text(
            text = stringResource(R.string.notebook_covers_title),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 18.dp, bottom = 4.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            notebooks.forEachIndexed { idx, nb ->
                val meta = covers[nb]
                val count = remember(notes, nb) { notes.count { it.note.notebook == nb } }
                val isSelected = selectedNotebook == nb
                Box {
                    NotebookCoverCard(
                        name = nb,
                        noteCount = count,
                        coverColorIndex = meta?.coverColor ?: (idx % 12),
                        coverStyle = NotebookCoverStyle.fromName(meta?.coverStyle),
                        spineLabel = meta?.spineLabel ?: "",
                        selected = isSelected,
                        onClick = { onSelectNotebook(if (isSelected) null else nb) },
                    )
                    IconButton(
                        onClick = { onEditCover(nb) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("edit_notebook_cover_$idx"),
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = stringResource(R.string.notebook_cover_edit_cd),
                            tint = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        NotebookShelfLedge(
            darkTheme = LocalIsDarkTheme.current,
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}

@Composable
private fun NotebookFilterRow(
    notebooks: List<String>,
    selectedNotebook: String?,
    onNotebookFilter: (String?) -> Unit,
    onEditSelectedCover: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        notebooks.forEach { nb ->
            val selected = selectedNotebook == nb
            FilterChip(
                selected = selected,
                onClick = { onNotebookFilter(if (selected) null else nb) },
                shape = RoundedCornerShape(999.dp),
                leadingIcon = {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                label = { Text(nb) },
            )
        }
        if (selectedNotebook != null) {
            IconButton(
                onClick = onEditSelectedCover,
                modifier = Modifier.testTag("edit_selected_notebook_cover_button"),
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = stringResource(R.string.notebook_cover_edit_cd),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TagFilterRow(
    tags: List<String>,
    selectedTag: String?,
    onTagFilter: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            val selected = selectedTag == tag
            FilterChip(
                selected = selected,
                onClick = { onTagFilter(if (selected) null else tag) },
                shape = RoundedCornerShape(999.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                label = { Text("#$tag") },
            )
        }
    }
}

@Composable
private fun EmptyState(
    filter: NoteFilter,
    hasQuery: Boolean,
    isNotebookMode: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(180.dp),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        ) {
            Image(
                painter = painterResource(CoreR.drawable.img_empty_notes),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Spacer(Modifier.height(20.dp))
        val titleText = when {
            hasQuery -> stringResource(R.string.notes_empty_search)
            filter == NoteFilter.TRASH -> stringResource(R.string.notes_empty_trash_hint)
            filter == NoteFilter.ARCHIVED -> stringResource(R.string.notes_empty_archived)
            else -> stringResource(R.string.notes_empty_all)
        }
        if (isNotebookMode) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.notes_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.notes_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
