package com.an.notes.feature.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.model.SecretContent
import com.an.notes.core.common.text.Sanitizer
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.reminder.ReminderScheduler
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.security.CryptoManager
import com.an.notes.core.ui.text.UiText
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import java.util.UUID

data class EditorUiState(
    val id: Long = 0L,
    val title: String = "",
    val body: String = "",
    val type: String = NoteEntity.TYPE_TEXT,
    val items: List<ChecklistItem> = emptyList(),
    val color: Int = 0,
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val locked: Boolean = false,
    val unlocked: Boolean = true,
    val reminderAt: Long? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val loaded: Boolean = false,
    val preview: Boolean = false,
    /** Thông báo cho người dùng; là resource id để UI dịch theo ngôn ngữ đang chọn. */
    val message: UiText? = null,
) {
    val isNew: Boolean get() = id == 0L
    val isChecklist: Boolean get() = type == NoteEntity.TYPE_CHECKLIST
    val contentHidden: Boolean get() = locked && !unlocked
}

class EditorViewModel(
    private val repository: NotesRepository,
    private val crypto: CryptoManager,
    private val reminders: ReminderScheduler,
    private val noteId: Long,
) : ViewModel() {

    var state by mutableStateOf(EditorUiState())
        private set

    /** Ciphertext đang giữ trong RAM; rời khỏi màn hình là mất. */
    private var cipherPayload: String = ""

    init {
        load()
    }

    private fun load() {
        if (noteId <= 0L) {
            val now = System.currentTimeMillis()
            state = EditorUiState(createdAt = now, updatedAt = now, loaded = true, unlocked = true)
            return
        }
        viewModelScope.launch {
            val row = runCatching { repository.getNote(noteId) }.getOrNull()
            if (row == null) {
                state = EditorUiState(
                    loaded = true,
                    message = UiText.res(R.string.editor_error_not_found),
                )
                return@launch
            }
            val n = row.note
            cipherPayload = if (n.locked) n.body else ""
            state = EditorUiState(
                id = n.id,
                title = n.title,
                body = if (n.locked) "" else n.body,
                type = n.type,
                items = if (n.locked) emptyList() else AppJson.decodeChecklist(n.checklist),
                color = n.color.coerceIn(0, COLOR_COUNT - 1),
                tags = row.tags.map { it.name },
                pinned = n.pinned,
                favorite = n.favorite,
                archived = n.archived,
                locked = n.locked,
                unlocked = !n.locked,
                reminderAt = n.reminderAt,
                createdAt = n.createdAt,
                updatedAt = n.updatedAt,
                loaded = true,
            )
        }
    }

    // ---------- Chỉnh sửa nội dung ----------

    fun setTitle(value: String) {
        if (state.contentHidden) return
        state = state.copy(title = value.take(Sanitizer.MAX_TITLE))
    }

    fun setBody(value: String) {
        if (state.contentHidden) return
        state = state.copy(body = value.take(Sanitizer.MAX_BODY))
    }

    fun addItem() {
        if (state.contentHidden) return
        if (state.items.size >= Sanitizer.MAX_CHECKLIST_ITEMS) {
            state = state.copy(
                message = UiText.res(R.string.editor_error_item_limit, Sanitizer.MAX_CHECKLIST_ITEMS),
            )
            return
        }
        state = state.copy(
            items = state.items + ChecklistItem(id = UUID.randomUUID().toString(), text = ""),
        )
    }

    fun setItemText(id: String, value: String) {
        if (state.contentHidden) return
        state = state.copy(
            items = state.items.map { item ->
                if (item.id == id) {
                    item.copy(text = value.take(Sanitizer.MAX_CHECKLIST_TEXT))
                } else {
                    item
                }
            },
        )
    }

    fun toggleItem(id: String) {
        if (state.contentHidden) return
        state = state.copy(
            items = state.items.map { item ->
                if (item.id == id) item.copy(done = !item.done) else item
            },
        )
    }

    fun removeItem(id: String) {
        if (state.contentHidden) return
        state = state.copy(items = state.items.filterNot { it.id == id })
    }

    fun setType(type: String) {
        if (state.contentHidden || type == state.type) return
        if (type == NoteEntity.TYPE_CHECKLIST) {
            val converted = state.body.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { line ->
                    ChecklistItem(
                        id = UUID.randomUUID().toString(),
                        text = Sanitizer.itemText(line.removePrefix("- ").removePrefix("* ")),
                    )
                }
                .filter { it.text.isNotEmpty() }
                .take(Sanitizer.MAX_CHECKLIST_ITEMS)
                .toList()
            state = state.copy(type = NoteEntity.TYPE_CHECKLIST, items = converted, body = "")
        } else {
            val text = state.items.joinToString("\n") { item ->
                (if (item.done) "- [x] " else "- [ ] ") + item.text
            }
            state = state.copy(type = NoteEntity.TYPE_TEXT, body = text, items = emptyList())
        }
    }

    fun setColor(index: Int) {
        state = state.copy(color = index.coerceIn(0, COLOR_COUNT - 1))
    }

    // ---------- Thẻ ----------

    fun addTag(raw: String) {
        val name = Sanitizer.tag(raw) ?: return
        if (state.tags.size >= Sanitizer.MAX_TAGS) {
            state = state.copy(message = UiText.res(R.string.editor_error_tag_limit, Sanitizer.MAX_TAGS))
            return
        }
        if (state.tags.any { it.equals(name, ignoreCase = true) }) return
        state = state.copy(tags = state.tags + name)
    }

    fun removeTag(name: String) {
        state = state.copy(tags = state.tags.filterNot { it == name })
    }

    // ---------- Thuộc tính ----------

    fun togglePinned() {
        state = state.copy(pinned = !state.pinned)
    }

    fun toggleFavorite() {
        state = state.copy(favorite = !state.favorite)
    }

    fun toggleArchived() {
        state = state.copy(archived = !state.archived)
    }

    fun setReminder(atMillis: Long?) {
        state = state.copy(reminderAt = atMillis)
    }

    fun togglePreview() {
        state = state.copy(preview = !state.preview)
    }

    // ---------- Khoá / mã hoá ----------

    fun lockNote() {
        if (state.locked || state.contentHidden) return
        cipherPayload = crypto.encrypt(
            AppJson.encodeSecret(SecretContent(body = state.body, checklist = state.items)),
        )
        state = state.copy(
            locked = true,
            unlocked = false,
            body = "",
            items = emptyList(),
            preview = false,
        )
    }

    /** Chỉ gọi sau khi BiometricGate xác thực thành công. */
    fun unlockNote() {
        if (!state.locked) {
            state = state.copy(unlocked = true)
            return
        }
        val plain = crypto.decrypt(cipherPayload)
        if (plain == null) {
            state = state.copy(message = UiText.res(R.string.editor_error_decrypt))
            return
        }
        val secret = AppJson.decodeSecret(plain) ?: SecretContent()
        state = state.copy(body = secret.body, items = secret.checklist, unlocked = true)
    }

    fun removeLock() {
        if (state.contentHidden) return
        cipherPayload = ""
        state = state.copy(locked = false, unlocked = true)
    }

    fun clearMessage() {
        state = state.copy(message = null)
    }

    // ---------- Lưu ----------

    /**
     * Lưu trong scope không bị huỷ khi ViewModel bị clear, để không mất dữ liệu
     * khi người dùng bấm Back ngay sau khi sửa.
     */
    fun save() {
        val snapshot = state
        viewModelScope.launch(NonCancellable) {
            val id = try {
                persist(snapshot)
            } catch (t: Throwable) {
                state = state.copy(message = UiText.res(R.string.editor_error_save))
                return@launch
            }
            if (id > 0L) {
                state = state.copy(id = id, updatedAt = System.currentTimeMillis())
            }
        }
    }

    private suspend fun persist(snapshot: EditorUiState): Long {
        val items = snapshot.items
            .map { it.copy(text = Sanitizer.itemText(it.text)) }
            .filter { it.text.isNotEmpty() }
            .take(Sanitizer.MAX_CHECKLIST_ITEMS)

        val title = Sanitizer.title(snapshot.title)

        val bodyToStore: String
        val checklistToStore: String
        if (snapshot.locked) {
            if (snapshot.unlocked) {
                cipherPayload = crypto.encrypt(
                    AppJson.encodeSecret(SecretContent(body = snapshot.body, checklist = items)),
                )
            }
            if (cipherPayload.isEmpty()) return 0L
            bodyToStore = cipherPayload
            checklistToStore = NoteEntity.EMPTY_LIST
        } else {
            bodyToStore = Sanitizer.body(snapshot.body)
            checklistToStore = AppJson.encodeChecklist(items)
        }

        val isEmpty = title.isEmpty() && bodyToStore.isEmpty() && items.isEmpty() && !snapshot.locked
        if (isEmpty && snapshot.id == 0L) return 0L

        val now = System.currentTimeMillis()
        val entity = NoteEntity(
            id = snapshot.id,
            title = title,
            body = bodyToStore,
            type = snapshot.type,
            checklist = checklistToStore,
            color = snapshot.color.coerceIn(0, COLOR_COUNT - 1),
            pinned = snapshot.pinned,
            favorite = snapshot.favorite,
            archived = snapshot.archived,
            trashed = false,
            trashedAt = null,
            locked = snapshot.locked,
            reminderAt = snapshot.reminderAt,
            createdAt = if (snapshot.createdAt > 0L) snapshot.createdAt else now,
            updatedAt = now,
        )

        val id = repository.saveNote(entity, snapshot.tags)

        val reminderAt = snapshot.reminderAt
        if (reminderAt != null && reminderAt > now) {
            // Tiêu đề ghi chú có thể chứa nội dung nhạy cảm: cắt ngắn trước khi
            // đưa vào notification (notification hiển thị cả trên màn hình khoá).
            reminders.schedule(id, title.take(REMINDER_TITLE_MAX), reminderAt)
        } else {
            reminders.cancel(id)
        }
        return id
    }

    companion object {
        /** Số nhãn màu; phải khớp với UI (noteContainerColor). */
        const val COLOR_COUNT = 8

        /** Tiêu đề nhắc hẹn tối đa; để trống sẽ dùng tiêu đề mặc định ở tầng app. */
        const val REMINDER_TITLE_MAX = 60
    }
}
