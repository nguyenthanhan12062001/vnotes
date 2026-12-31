package com.an.notes.feature.notes

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.text.SearchKey
import com.an.notes.core.common.text.SmartTextAnalyzer
import com.an.notes.core.data.db.NoteTemplateEntity
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.data.db.NotebookEntity
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch

enum class NoteFilter { ACTIVE, ARCHIVED, TRASH }

enum class SortMode { UPDATED_DESC, UPDATED_ASC, CREATED_DESC, TITLE_ASC }

enum class NoteAction { TOGGLE_PIN, TOGGLE_FAVORITE, TOGGLE_ARCHIVE, TRASH, RESTORE, DELETE_FOREVER }

@Immutable
data class NotesUiState(
    val notes: List<NoteWithTags> = emptyList(),
    val query: String = "",
    val filter: NoteFilter = NoteFilter.ACTIVE,
    val sort: SortMode = SortMode.UPDATED_DESC,
    val selectedTag: String? = null,
    val selectedNotebook: String? = null,
    val favoritesOnly: Boolean = false,
    val remindersOnly: Boolean = false,
    val lockedOnly: Boolean = false,
    val colorFilter: Int? = null,
    val selectedIds: Set<Long> = emptySet(),
    val trashCount: Int = 0,
) {
    val isSelectionMode: Boolean get() = selectedIds.isNotEmpty()
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class NotesViewModel(
    private val repository: NotesRepository,
    private val reminders: ReminderScheduler,
    private val onDeleteFiles: (List<String>) -> Unit = {},
) : ViewModel() {

    private data class CoreFilters(
        val query: String,
        val filter: NoteFilter,
        val sort: SortMode,
        val tag: String?,
        val favoritesOnly: Boolean,
    )

    private data class ExtraFilters(
        val notebook: String?,
        val remindersOnly: Boolean,
        val lockedOnly: Boolean,
        val colorFilter: Int?,
        val selectedIds: Set<Long>,
    )

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(NoteFilter.ACTIVE)
    private val sort = MutableStateFlow(SortMode.UPDATED_DESC)
    private val selectedTag = MutableStateFlow<String?>(null)
    private val favoritesOnly = MutableStateFlow(false)
    private val selectedNotebook = MutableStateFlow<String?>(null)
    private val remindersOnly = MutableStateFlow(false)
    private val lockedOnly = MutableStateFlow(false)
    private val colorFilter = MutableStateFlow<Int?>(null)
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val pinnedOrderIds = MutableStateFlow<List<Long>>(emptyList())
    private val _recentQueries = MutableStateFlow<List<String>>(emptyList())

    /** Giá trị ô tìm kiếm tức thời (0 ms độ trễ khi gõ phím). */
    val searchQuery: StateFlow<String> = query.asStateFlow()

    val recentQueries: StateFlow<List<String>> = _recentQueries.asStateFlow()

    /** Debounce 120ms khi gõ, trả về ngay (0ms) khi xoá trắng để lọc mượt không khựng. */
    private val debouncedQuery = query
        .debounce { if (it.isEmpty()) 0L else 120L }
        .distinctUntilChanged()

    private val ftsMatchIds = debouncedQuery
        .mapLatest { q ->
            val parsed = SmartTextAnalyzer.parseSmartSearchQuery(q)
            if (parsed.textQuery.isBlank()) null else repository.searchNoteIdsFts(parsed.textQuery)
        }
        .flowOn(Dispatchers.IO)

    private val coreFilters = combine(debouncedQuery, filter, sort, selectedTag, favoritesOnly) { q, f, s, t, fav ->
        CoreFilters(q, f, s, t, fav)
    }

    private val extraFilters = combine(
        selectedNotebook,
        remindersOnly,
        lockedOnly,
        colorFilter,
        selectedIds,
    ) { nb, rem, lck, col, sel ->
        ExtraFilters(nb, rem, lck, col, sel)
    }

    /** Nguồn duy nhất cho toàn bộ bảng ghi chú — giảm ~3× truy vấn SQL Room khi dữ liệu thay đổi. */
    private val allNotesSource = repository.observeAll()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)

    val tags: StateFlow<List<String>> = repository.observeTags()
        .map { list -> list.map { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notebooks: StateFlow<List<String>> = repository.observeNotebooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notebookCovers: StateFlow<Map<String, NotebookEntity>> = repository.observeNotebookCovers()
        .map { list -> list.associateBy { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val templates: StateFlow<List<NoteTemplateEntity>> = repository.observeTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allNotes: StateFlow<List<NoteWithTags>> = allNotesSource
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dashboardSummary: StateFlow<DashboardSummary> = allNotesSource
        .map { computeDashboardSummary(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardSummary())

    val state: StateFlow<NotesUiState> = combine(
        allNotesSource,
        coreFilters,
        extraFilters,
        pinnedOrderIds,
        ftsMatchIds,
    ) { notes, core, extra, pinOrder, ftsIds ->
        buildState(notes, core, extra, pinOrder, ftsIds)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesUiState())

    fun setQuery(value: String) {
        query.value = value.take(120)
    }

    fun recordRecentQuery(raw: String) {
        val clean = raw.trim().take(80)
        if (clean.length < 2) return
        _recentQueries.value = (listOf(clean) + _recentQueries.value.filterNot {
            it.equals(clean, ignoreCase = true)
        }).take(5)
    }

    fun setFilter(value: NoteFilter) {
        filter.value = value
        selectedIds.value = emptySet()
    }

    fun setSort(value: SortMode) {
        sort.value = value
    }

    fun setTagFilter(value: String?) {
        selectedTag.value = value
    }

    fun setNotebookFilter(value: String?) {
        selectedNotebook.value = value
    }

    fun setFavoritesOnly(value: Boolean) {
        favoritesOnly.value = value
    }

    fun setRemindersOnly(value: Boolean) {
        remindersOnly.value = value
    }

    fun setLockedOnly(value: Boolean) {
        lockedOnly.value = value
    }

    fun setColorFilter(value: Int?) {
        colorFilter.value = value
    }

    fun setPinnedOrder(ids: List<Long>) {
        pinnedOrderIds.value = ids.filter { it > 0L }.distinct()
    }

    fun resetFiltersToAll() {
        filter.value = NoteFilter.ACTIVE
        selectedTag.value = null
        selectedNotebook.value = null
        favoritesOnly.value = false
        remindersOnly.value = false
        lockedOnly.value = false
        colorFilter.value = null
        selectedIds.value = emptySet()
    }

    fun toggleSelection(noteId: Long) {
        val current = selectedIds.value
        selectedIds.value = if (noteId in current) current - noteId else current + noteId
    }

    fun selectAllVisible() {
        selectedIds.value = state.value.notes.map { it.note.id }.toSet()
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun onAction(action: NoteAction, row: NoteWithTags) {
        val id = row.note.id
        viewModelScope.launch {
            when (action) {
                NoteAction.TOGGLE_PIN -> repository.setPinned(id, !row.note.pinned)
                NoteAction.TOGGLE_FAVORITE -> repository.setFavorite(id, !row.note.favorite)
                NoteAction.TOGGLE_ARCHIVE -> repository.setArchived(id, !row.note.archived)
                NoteAction.TRASH -> {
                    reminders.cancel(id)
                    repository.moveToTrash(id)
                }

                NoteAction.RESTORE -> repository.restore(id)
                NoteAction.DELETE_FOREVER -> {
                    reminders.cancel(id)
                    val paths = repository.deleteForever(id)
                    if (paths.isNotEmpty()) onDeleteFiles(paths)
                }
            }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val paths = repository.emptyTrash()
            if (paths.isNotEmpty()) onDeleteFiles(paths)
        }
    }

    fun setColor(noteId: Long, color: Int) {
        viewModelScope.launch { repository.setColor(noteId, color) }
    }

    fun setNotebook(noteId: Long, notebook: String) {
        viewModelScope.launch { repository.setNotebook(noteId, notebook) }
    }

    fun batchPin(pinned: Boolean) {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        selectedIds.value = emptySet()
        viewModelScope.launch { repository.batchSetPinned(ids, pinned) }
    }

    fun batchColor(color: Int) {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        selectedIds.value = emptySet()
        viewModelScope.launch { repository.batchSetColor(ids, color) }
    }

    fun batchNotebook(notebook: String) {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        selectedIds.value = emptySet()
        viewModelScope.launch { repository.batchSetNotebook(ids, notebook) }
    }

    fun batchArchive(archived: Boolean) {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        selectedIds.value = emptySet()
        viewModelScope.launch { repository.batchSetArchived(ids, archived) }
    }

    fun batchTrash() {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        selectedIds.value = emptySet()
        viewModelScope.launch {
            ids.forEach { reminders.cancel(it) }
            repository.batchMoveToTrash(ids)
        }
    }

    fun batchRestore() {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        selectedIds.value = emptySet()
        viewModelScope.launch { repository.batchRestore(ids) }
    }

    fun batchDeleteForever() {
        val ids = selectedIds.value
        if (ids.isEmpty()) return
        selectedIds.value = emptySet()
        viewModelScope.launch {
            ids.forEach { reminders.cancel(it) }
            val paths = repository.batchDeleteForever(ids)
            if (paths.isNotEmpty()) onDeleteFiles(paths)
        }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch { repository.deleteTemplate(id) }
    }

    fun saveNotebookCover(cover: NotebookEntity) {
        viewModelScope.launch { repository.saveNotebookCover(cover) }
    }

    fun toggleChecklistItem(noteId: Long, itemId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleChecklistItem(noteId, itemId)
        }
    }

    fun quickCreate(
        rawText: String,
        asChecklist: Boolean = false,
        reminderAt: Long? = null,
        notebook: String = "",
        onCreated: (Long) -> Unit = {},
    ) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val noteTitleForReminder: String
            val id = if (asChecklist) {
                val title = if (lines.size > 1) lines.first() else ""
                noteTitleForReminder = title.ifBlank { lines.firstOrNull().orEmpty() }
                val itemLines = if (lines.size > 1) lines.drop(1) else lines
                val items = itemLines.mapIndexed { idx, line ->
                    ChecklistItem(
                        id = "qc_${System.nanoTime()}_$idx",
                        text = line.removePrefix("- [ ]").removePrefix("- ").trim(),
                        done = false,
                    )
                }.filter { it.text.isNotEmpty() }
                repository.quickCreateNote(
                    title = title,
                    isChecklist = true,
                    checklistItems = items,
                    notebook = notebook,
                    reminderAt = reminderAt,
                )
            } else {
                val first = lines.firstOrNull().orEmpty()
                val rest = if (lines.size > 1) lines.drop(1).joinToString("\n") else trimmed
                val title = if (lines.size > 1) first else if (trimmed.length <= 48) trimmed else ""
                val body = if (lines.size > 1) rest else if (trimmed.length <= 48) "" else trimmed
                noteTitleForReminder = title.ifBlank { first }
                repository.quickCreateNote(
                    title = title,
                    body = body,
                    isChecklist = false,
                    notebook = notebook,
                    reminderAt = reminderAt,
                )
            }
            if (reminderAt != null && id > 0L) {
                reminders.schedule(id, noteTitleForReminder, reminderAt)
            }
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onCreated(id)
            }
        }
    }

    fun setQuickReminder(noteId: Long, triggerAtMillis: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val note = repository.getNote(noteId)?.note
            repository.setReminderAt(noteId, triggerAtMillis)
            val repeat = com.an.notes.core.common.settings.RepeatMode.fromName(note?.reminderRepeat)
            reminders.schedule(noteId, note?.title.orEmpty(), triggerAtMillis, repeat)
        }
    }

    fun completeReminder(noteId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setReminderAt(noteId, null)
            reminders.cancel(noteId)
        }
    }

    fun snoozeReminder(noteId: Long, delayMillis: Long = 60L * 60L * 1000L) {
        viewModelScope.launch(Dispatchers.IO) {
            val note = repository.getNote(noteId)?.note
            val next = System.currentTimeMillis() + delayMillis
            repository.setReminderAt(noteId, next)
            val repeat = com.an.notes.core.common.settings.RepeatMode.fromName(note?.reminderRepeat)
            reminders.schedule(noteId, note?.title.orEmpty(), next, repeat)
        }
    }

    fun mergeSelectedNotes(
        mergedTitle: String,
        untitledLabel: String,
        onMerged: (Long) -> Unit,
    ) {
        val ids = selectedIds.value
        if (ids.size < 2) return
        selectedIds.value = emptySet()
        viewModelScope.launch(Dispatchers.IO) {
            val newId = repository.mergeNotes(ids, mergedTitle, untitledLabel)
            if (newId != null && newId > 0L) {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    onMerged(newId)
                }
            }
        }
    }

    fun importMarkdownNote(
        title: String,
        rawMarkdown: String,
        onImported: (Long) -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = repository.quickCreateNote(
                title = title,
                body = rawMarkdown,
                isChecklist = false,
            )
            if (id > 0L) {
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    onImported(id)
                }
            }
        }
    }

    private fun buildState(
        all: List<NoteWithTags>,
        f: CoreFilters,
        e: ExtraFilters,
        pinOrder: List<Long>,
        ftsIds: Set<Long>?,
    ): NotesUiState {
        val smartFilters = SmartTextAnalyzer.parseSmartSearchQuery(f.query)
        val needle = SearchKey.normalize(smartFilters.textQuery)
        val trashCount = all.count { it.note.trashed }
        val validIds = all.map { it.note.id }.toSet()
        // Nếu FTS4 tìm thấy tập ID khớp (truy vấn prefix từ tiếng Việt O(log N)), dùng làm bộ lọc nhanh.
        val useFtsFastPath = needle.isNotEmpty() && !ftsIds.isNullOrEmpty()

        val visible = all.asSequence()
            .filter { row ->
                when (f.filter) {
                    NoteFilter.ACTIVE -> !row.note.trashed && !row.note.archived
                    NoteFilter.ARCHIVED -> !row.note.trashed && row.note.archived
                    NoteFilter.TRASH -> row.note.trashed
                }
            }
            .filter { !f.favoritesOnly || it.note.favorite }
            .filter { !e.remindersOnly || it.note.reminderAt != null }
            .filter { !e.lockedOnly || it.note.locked }
            .filter { e.colorFilter == null || it.note.color == e.colorFilter }
            .filter { row -> e.notebook == null || row.note.notebook == e.notebook }
            .filter { row -> f.tag == null || row.tags.any { it.name == f.tag } }
            .filter { row ->
                if (!smartFilters.hasStructuredFilters) return@filter true
                val note = row.note
                if (note.locked) return@filter false
                if (smartFilters.requireImage && note.attachmentCount <= 0) return@filter false
                if (smartFilters.requireAudio && note.audioCount <= 0) return@filter false
                if (smartFilters.requireTable && note.tableCount <= 0) return@filter false
                if (smartFilters.requireChecklist && !note.isChecklist && note.checklistTotal <= 0) return@filter false
                if (smartFilters.requireUndone && note.checklistDone >= note.checklistTotal) return@filter false
                true
            }
            .filter { row ->
                if (needle.isEmpty()) return@filter true
                if (useFtsFastPath && row.note.id in ftsIds!!) return@filter true
                val note = row.note
                val cachedKey = note.searchKey
                val keyToCheck = if (cachedKey.isNotEmpty()) {
                    cachedKey
                } else {
                    SearchKey.forNote(
                        title = note.title,
                        body = note.body,
                        locked = note.locked,
                        checklistJson = note.checklist,
                        tablesJson = note.tablesJson,
                        notebook = note.notebook,
                        tags = row.tags.map { it.name },
                    )
                }
                SearchKey.matches(keyToCheck, needle) ||
                    row.tags.any { SearchKey.matches(SearchKey.normalize(it.name), needle) }
            }
            .sortedWith(comparator(f.sort, pinOrder))
            .toList()

        return NotesUiState(
            notes = visible,
            query = f.query,
            filter = f.filter,
            sort = f.sort,
            selectedTag = f.tag,
            selectedNotebook = e.notebook,
            favoritesOnly = f.favoritesOnly,
            remindersOnly = e.remindersOnly,
            lockedOnly = e.lockedOnly,
            colorFilter = e.colorFilter,
            selectedIds = e.selectedIds.intersect(validIds),
            trashCount = trashCount,
        )
    }

    private fun comparator(mode: SortMode, pinOrder: List<Long>): Comparator<NoteWithTags> {
        val rankMap = pinOrder.withIndex().associate { (i, id) -> id to i }
        val base = compareByDescending<NoteWithTags> { it.note.pinned }
            .thenBy { row -> if (row.note.pinned) rankMap[row.note.id] ?: Int.MAX_VALUE else 0 }
        return when (mode) {
            SortMode.UPDATED_DESC -> base.thenByDescending { it.note.updatedAt }
            SortMode.UPDATED_ASC -> base.thenBy { it.note.updatedAt }
            SortMode.CREATED_DESC -> base.thenByDescending { it.note.createdAt }
            SortMode.TITLE_ASC -> base.thenBy(String.CASE_INSENSITIVE_ORDER) { it.note.title }
        }
    }
}
