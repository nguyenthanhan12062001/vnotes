package com.an.notes.feature.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.an.notes.core.common.text.SearchKey
import com.an.notes.core.data.db.NoteTemplateEntity
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.data.db.NotebookEntity
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class NoteFilter { ACTIVE, ARCHIVED, TRASH }

enum class SortMode { UPDATED_DESC, UPDATED_ASC, CREATED_DESC, TITLE_ASC }

enum class NoteAction { TOGGLE_PIN, TOGGLE_FAVORITE, TOGGLE_ARCHIVE, TRASH, RESTORE, DELETE_FOREVER }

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

    private val coreFilters = combine(query, filter, sort, selectedTag, favoritesOnly) { q, f, s, t, fav ->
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

    val allNotes: StateFlow<List<NoteWithTags>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dashboardSummary: StateFlow<DashboardSummary> = repository.observeAll()
        .map { computeDashboardSummary(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardSummary())

    val state: StateFlow<NotesUiState> = combine(
        repository.observeAll(),
        coreFilters,
        extraFilters,
        pinnedOrderIds,
    ) { notes, core, extra, pinOrder ->
        buildState(notes, core, extra, pinOrder)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesUiState())

    fun setQuery(value: String) {
        query.value = value.take(120)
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

    private fun buildState(
        all: List<NoteWithTags>,
        f: CoreFilters,
        e: ExtraFilters,
        pinOrder: List<Long>,
    ): NotesUiState {
        val needle = SearchKey.normalize(f.query)
        val trashCount = all.count { it.note.trashed }
        val validIds = all.map { it.note.id }.toSet()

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
                if (needle.isEmpty()) return@filter true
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
