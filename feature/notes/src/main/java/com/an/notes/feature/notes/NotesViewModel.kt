package com.an.notes.feature.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.an.notes.core.common.text.SearchKey
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    val favoritesOnly: Boolean = false,
    val trashCount: Int = 0,
)

class NotesViewModel(
    private val repository: NotesRepository,
    private val reminders: ReminderScheduler,
) : ViewModel() {

    private data class Filters(
        val query: String,
        val filter: NoteFilter,
        val sort: SortMode,
        val tag: String?,
        val favoritesOnly: Boolean,
    )

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(NoteFilter.ACTIVE)
    private val sort = MutableStateFlow(SortMode.UPDATED_DESC)
    private val selectedTag = MutableStateFlow<String?>(null)
    private val favoritesOnly = MutableStateFlow(false)

    private val filters = combine(query, filter, sort, selectedTag, favoritesOnly) { q, f, s, t, fav ->
        Filters(q, f, s, t, fav)
    }

    val tags: StateFlow<List<String>> = repository.observeTags()
        .map { list -> list.map { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val state: StateFlow<NotesUiState> = combine(repository.observeAll(), filters) { notes, f ->
        buildState(notes, f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesUiState())

    fun setQuery(value: String) {
        query.value = value.take(120)
    }

    fun setFilter(value: NoteFilter) {
        filter.value = value
    }

    fun setSort(value: SortMode) {
        sort.value = value
    }

    fun setTagFilter(value: String?) {
        selectedTag.value = value
    }

    fun setFavoritesOnly(value: Boolean) {
        favoritesOnly.value = value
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
                    repository.deleteForever(id)
                }
            }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch { repository.emptyTrash() }
    }

    private fun buildState(all: List<NoteWithTags>, f: Filters): NotesUiState {
        // Tìm kiếm không dấu: chuẩn hoá truy vấn về cùng dạng với cột searchKey.
        val needle = SearchKey.normalize(f.query)
        val trashCount = all.count { it.note.trashed }

        val visible = all.asSequence()
            .filter { row ->
                when (f.filter) {
                    NoteFilter.ACTIVE -> !row.note.trashed && !row.note.archived
                    NoteFilter.ARCHIVED -> !row.note.trashed && row.note.archived
                    NoteFilter.TRASH -> row.note.trashed
                }
            }
            .filter { !f.favoritesOnly || it.note.favorite }
            .filter { row -> f.tag == null || row.tags.any { it.name == f.tag } }
            .filter { row ->
                if (needle.isEmpty()) return@filter true
                val note = row.note
                // Dùng searchKey đã lưu; nếu trống (ví dụ bản ghi rất cũ) thì tính
                // lại tại chỗ để không bỏ sót ghi chú.
                val key = note.searchKey.ifEmpty {
                    SearchKey.forNote(note.title, note.body, note.locked)
                }
                SearchKey.matches(key, needle)
            }
            .sortedWith(comparator(f.sort))
            .toList()

        return NotesUiState(
            notes = visible,
            query = f.query,
            filter = f.filter,
            sort = f.sort,
            selectedTag = f.tag,
            favoritesOnly = f.favoritesOnly,
            trashCount = trashCount,
        )
    }

    private fun comparator(mode: SortMode): Comparator<NoteWithTags> = when (mode) {
        SortMode.UPDATED_DESC -> compareByDescending<NoteWithTags> { it.note.pinned }
            .thenByDescending { it.note.updatedAt }

        SortMode.UPDATED_ASC -> compareByDescending<NoteWithTags> { it.note.pinned }
            .thenBy { it.note.updatedAt }

        SortMode.CREATED_DESC -> compareByDescending<NoteWithTags> { it.note.pinned }
            .thenByDescending { it.note.createdAt }

        SortMode.TITLE_ASC -> compareByDescending<NoteWithTags> { it.note.pinned }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.note.title }
    }
}
