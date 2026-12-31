package com.an.notes.feature.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.model.NoteAttachment
import com.an.notes.core.common.model.NoteTable
import com.an.notes.core.common.model.SecretContent
import com.an.notes.core.common.rich.InlineStyleMask
import com.an.notes.core.common.rich.RichAlign
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichCase
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.common.rich.RichEditResult
import com.an.notes.core.common.rich.RichEditorEngine
import com.an.notes.core.common.rich.RichScript
import com.an.notes.core.common.rich.RichSpanStyle
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.RepeatMode
import java.util.Locale
import com.an.notes.core.common.text.Sanitizer
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.db.NoteRevisionEntity
import com.an.notes.core.data.db.NoteTemplateEntity
import com.an.notes.core.data.reminder.ReminderScheduler
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.security.CryptoManager
import com.an.notes.core.ui.text.UiText
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class EditorUiState(
    val id: Long = 0L,
    val title: String = "",
    val body: String = "",
    val richDoc: RichDocument = RichDocument(),
    val type: String = NoteEntity.TYPE_TEXT,
    val items: List<ChecklistItem> = emptyList(),
    val color: Int = 0,
    /** Tên enum NoteFont (rỗng = dùng phông mặc định của app). */
    val fontKey: String = "",
    val notebook: String = "",
    val bookmarkColor: Int = 0,
    val washiTape: Int = 0,
    val sticker: String = "",
    val tags: List<String> = emptyList(),
    val attachments: List<NoteAttachment> = emptyList(),
    val tables: List<NoteTable> = emptyList(),
    val pinned: Boolean = false,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val locked: Boolean = false,
    val unlocked: Boolean = true,
    val reminderAt: Long? = null,
    val reminderRepeat: RepeatMode = RepeatMode.NONE,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val loaded: Boolean = false,
    val preview: Boolean = false,
    val typingStyle: InlineStyleMask = InlineStyleMask(),
    val copiedStyle: InlineStyleMask? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    /** Thông báo cho người dùng; là resource id để UI dịch theo ngôn ngữ đang chọn. */
    val message: UiText? = null,
) {
    val isNew: Boolean get() = id == 0L
    val isChecklist: Boolean get() = type == NoteEntity.TYPE_CHECKLIST
    val contentHidden: Boolean get() = locked && !unlocked
    val noteFont: NoteFont? get() = NoteFont.fromName(fontKey)
}

class EditorViewModel(
    private val repository: NotesRepository,
    private val crypto: CryptoManager,
    private val reminders: ReminderScheduler,
    private val noteId: Long,
    private val initialType: String = NoteEntity.TYPE_TEXT,
    private val initialTemplateId: Long = 0L,
    private val initialTitle: String = "",
    private val initialBody: String = "",
) : ViewModel() {

    val revisionsFlow: Flow<List<NoteRevisionEntity>> =
        if (noteId > 0L) repository.observeRevisions(noteId) else emptyFlow()

    val notebooksFlow: Flow<List<String>> = repository.observeNotebooks()

    val allNotesFlow = repository.observeAll()

    var state by mutableStateOf(EditorUiState())
        private set

    /** Ciphertext đang giữ trong RAM; rời khỏi màn hình là mất. */
    private var cipherPayload: String = ""

    private val undoStack = ArrayDeque<RichDocument>()
    private val redoStack = ArrayDeque<RichDocument>()
    private var lastUndoPushMs = 0L

    init {
        load()
    }

    private fun load() {
        if (noteId <= 0L) {
            if (initialTemplateId > 0L) {
                viewModelScope.launch {
                    val tpl = runCatching { repository.getTemplate(initialTemplateId) }.getOrNull()
                    val now = System.currentTimeMillis()
                    if (tpl != null) {
                        val decodedDoc = RichDocumentCodec.decode(tpl.body)
                        state = EditorUiState(
                            title = tpl.title,
                            body = tpl.body,
                            richDoc = decodedDoc,
                            type = tpl.type,
                            items = AppJson.decodeChecklist(tpl.checklist),
                            tables = AppJson.decodeTables(tpl.tablesJson),
                            color = tpl.color.coerceIn(0, COLOR_COUNT - 1),
                            fontKey = NoteFont.fromName(tpl.fontKey)?.name ?: "",
                            createdAt = now,
                            updatedAt = now,
                            loaded = true,
                            unlocked = true,
                        )
                    } else {
                        state = EditorUiState(
                            type = if (initialType == NoteEntity.TYPE_CHECKLIST) NoteEntity.TYPE_CHECKLIST else NoteEntity.TYPE_TEXT,
                            createdAt = now,
                            updatedAt = now,
                            loaded = true,
                            unlocked = true,
                        )
                    }
                }
                return
            }
            val now = System.currentTimeMillis()
            val startItems = if (initialType == NoteEntity.TYPE_CHECKLIST) {
                listOf(ChecklistItem(id = UUID.randomUUID().toString(), text = ""))
            } else {
                emptyList()
            }
            val initDoc = if (initialBody.isNotBlank()) RichDocumentCodec.decode(initialBody) else RichDocument()
            state = EditorUiState(
                title = initialTitle.take(Sanitizer.MAX_TITLE),
                body = if (initialBody.isNotBlank()) RichDocumentCodec.encode(initDoc) else "",
                richDoc = initDoc,
                type = if (initialType == NoteEntity.TYPE_CHECKLIST) {
                    NoteEntity.TYPE_CHECKLIST
                } else {
                    NoteEntity.TYPE_TEXT
                },
                items = startItems,
                createdAt = now,
                updatedAt = now,
                loaded = true,
                unlocked = true,
            )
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
            val decodedDoc = if (n.locked) RichDocument() else RichDocumentCodec.decode(n.body)
            state = EditorUiState(
                id = n.id,
                title = n.title,
                body = if (n.locked) "" else n.body,
                richDoc = decodedDoc,
                type = n.type,
                items = if (n.locked) emptyList() else AppJson.decodeChecklist(n.checklist),
                color = n.color.coerceIn(0, COLOR_COUNT - 1),
                fontKey = NoteFont.fromName(n.fontKey)?.name ?: "",
                notebook = n.notebook,
                bookmarkColor = n.bookmarkColor.coerceIn(0, 6),
                washiTape = n.washiTape.coerceIn(0, 6),
                sticker = n.sticker,
                tags = row.tags.map { it.name },
                attachments = if (n.locked) emptyList() else AppJson.decodeAttachments(n.attachmentsJson),
                tables = if (n.locked) emptyList() else AppJson.decodeTables(n.tablesJson),
                pinned = n.pinned,
                favorite = n.favorite,
                archived = n.archived,
                locked = n.locked,
                unlocked = !n.locked,
                reminderAt = n.reminderAt,
                reminderRepeat = RepeatMode.fromName(n.reminderRepeat),
                createdAt = n.createdAt,
                updatedAt = n.updatedAt,
                loaded = true,
            )
        }
    }

    // ---------- Chỉnh sửa nội dung & Rich Text kiểu Word ----------

    fun setTitle(value: String) {
        if (state.contentHidden) return
        state = state.copy(title = value.take(Sanitizer.MAX_TITLE))
    }

    fun setBody(value: String) {
        if (state.contentHidden) return
        val clamped = value.take(Sanitizer.MAX_BODY)
        state = state.copy(
            body = clamped,
            richDoc = RichDocumentCodec.decode(clamped),
        )
    }

    fun setFontKey(fontKey: String) {
        if (state.contentHidden) return
        val valid = NoteFont.fromName(fontKey)?.name ?: ""
        state = state.copy(fontKey = valid)
    }

    fun onRichTextChanged(
        newText: String,
        newSelStart: Int,
        newSelEnd: Int,
    ): RichEditResult {
        if (state.contentHidden) {
            return RichEditResult(state.richDoc, newSelStart, newSelEnd)
        }
        val current = state.richDoc
        val safeNew = newText.take(Sanitizer.MAX_BODY)
        val result = RichEditorEngine.applyTextChange(
            oldDoc = current,
            newText = safeNew,
            newSelStart = newSelStart,
            newSelEnd = newSelEnd,
            activeTypingStyle = state.typingStyle,
        )
        if (result.document != current) {
            pushUndoSnapshot(current, debounced = true)
            updateRichDocument(result.document)
        }
        return result
    }

    fun syncTypingStyleFromCursor(selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val detected = RichEditorEngine.activeInlineStyle(state.richDoc, selStart, selEnd)
        if (detected != state.typingStyle) {
            state = state.copy(typingStyle = detected)
        }
    }

    fun toggleBold(selStart: Int, selEnd: Int) = toggleInlineFlag(
        selStart = selStart,
        selEnd = selEnd,
        getter = { it.bold },
        setter = { s, v -> s.copy(bold = v) },
        maskToggle = { it.copy(bold = !it.bold) },
    )

    fun toggleItalic(selStart: Int, selEnd: Int) = toggleInlineFlag(
        selStart = selStart,
        selEnd = selEnd,
        getter = { it.italic },
        setter = { s, v -> s.copy(italic = v) },
        maskToggle = { it.copy(italic = !it.italic) },
    )

    fun toggleUnderline(selStart: Int, selEnd: Int) = toggleInlineFlag(
        selStart = selStart,
        selEnd = selEnd,
        getter = { it.underline },
        setter = { s, v -> s.copy(underline = v) },
        maskToggle = { it.copy(underline = !it.underline) },
    )

    fun toggleStrike(selStart: Int, selEnd: Int) = toggleInlineFlag(
        selStart = selStart,
        selEnd = selEnd,
        getter = { it.strikethrough },
        setter = { s, v -> s.copy(strikethrough = v) },
        maskToggle = { it.copy(strikethrough = !it.strikethrough) },
    )

    fun toggleCode(selStart: Int, selEnd: Int) = toggleInlineFlag(
        selStart = selStart,
        selEnd = selEnd,
        getter = { it.code },
        setter = { s, v -> s.copy(code = v) },
        maskToggle = { it.copy(code = !it.code) },
    )

    fun setTextColor(colorIndex: Int, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val clamped = colorIndex.coerceIn(0, RichDocument.TEXT_COLOR_COUNT - 1)
        if (selStart != selEnd) {
            pushUndoSnapshot(state.richDoc, debounced = false)
            val updated = RichEditorEngine.updateInline(state.richDoc, selStart, selEnd) {
                it.copy(textColor = clamped)
            }
            updateRichDocument(updated, state.typingStyle.copy(textColor = clamped))
        } else {
            state = state.copy(typingStyle = state.typingStyle.copy(textColor = clamped))
        }
    }

    fun setHighlightColor(colorIndex: Int, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val clamped = colorIndex.coerceIn(0, RichDocument.HIGHLIGHT_COLOR_COUNT - 1)
        if (selStart != selEnd) {
            pushUndoSnapshot(state.richDoc, debounced = false)
            val updated = RichEditorEngine.updateInline(state.richDoc, selStart, selEnd) {
                it.copy(highlightColor = clamped)
            }
            updateRichDocument(updated, state.typingStyle.copy(highlightColor = clamped))
        } else {
            state = state.copy(typingStyle = state.typingStyle.copy(highlightColor = clamped))
        }
    }

    fun setFontSizeScale(scale: Float, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val clamped = scale.coerceIn(0.68f, 2.4f)
        if (selStart != selEnd) {
            pushUndoSnapshot(state.richDoc, debounced = false)
            val updated = RichEditorEngine.updateInline(state.richDoc, selStart, selEnd) {
                it.copy(sizeScale = clamped)
            }
            updateRichDocument(updated, state.typingStyle.copy(sizeScale = clamped))
        } else {
            state = state.copy(typingStyle = state.typingStyle.copy(sizeScale = clamped))
        }
    }

    fun toggleSuperscript(selStart: Int, selEnd: Int) = toggleScript(selStart, selEnd, RichScript.SUPERSCRIPT)

    fun toggleSubscript(selStart: Int, selEnd: Int) = toggleScript(selStart, selEnd, RichScript.SUBSCRIPT)

    private fun toggleScript(selStart: Int, selEnd: Int, target: RichScript) {
        if (state.contentHidden) return
        if (selStart != selEnd) {
            pushUndoSnapshot(state.richDoc, debounced = false)
            val updated = RichEditorEngine.toggleScript(state.richDoc, selStart, selEnd, target)
            val nextMask = RichEditorEngine.activeInlineStyle(updated, selStart, selEnd)
            updateRichDocument(updated, nextMask)
        } else {
            val next = if (state.typingStyle.script == target) RichScript.NORMAL else target
            state = state.copy(typingStyle = state.typingStyle.copy(script = next))
        }
    }

    fun setSpanFontKey(fontKey: String, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val valid = if (fontKey.isEmpty()) "" else NoteFont.fromName(fontKey)?.name ?: ""
        if (selStart != selEnd) {
            pushUndoSnapshot(state.richDoc, debounced = false)
            val updated = RichEditorEngine.updateInline(state.richDoc, selStart, selEnd) {
                it.copy(fontKey = valid)
            }
            updateRichDocument(updated, state.typingStyle.copy(fontKey = valid))
        } else {
            state = state.copy(typingStyle = state.typingStyle.copy(fontKey = valid))
        }
    }

    fun setLetterSpacing(spacing: Float, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val clamped = spacing.coerceIn(-0.05f, 0.25f)
        if (selStart != selEnd) {
            pushUndoSnapshot(state.richDoc, debounced = false)
            val updated = RichEditorEngine.updateInline(state.richDoc, selStart, selEnd) {
                it.copy(letterSpacing = clamped)
            }
            updateRichDocument(updated, state.typingStyle.copy(letterSpacing = clamped))
        } else {
            state = state.copy(typingStyle = state.typingStyle.copy(letterSpacing = clamped))
        }
    }

    fun transformCase(mode: RichCase, selStart: Int, selEnd: Int, locale: Locale = Locale("vi", "VN")): RichEditResult {
        if (state.contentHidden) return RichEditResult(state.richDoc, selStart, selEnd)
        val result = RichEditorEngine.transformCase(state.richDoc, selStart, selEnd, mode, locale)
        if (result.document != state.richDoc) {
            pushUndoSnapshot(state.richDoc, debounced = false)
            updateRichDocument(result.document)
        }
        return result
    }

    fun setLineSpacing(spacing: Float, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val clamped = spacing.coerceIn(0.85f, 2.5f)
        pushUndoSnapshot(state.richDoc, debounced = false)
        val updated = RichEditorEngine.updateParagraphs(state.richDoc, selStart, selEnd) {
            it.copy(lineSpacing = clamped)
        }
        updateRichDocument(updated)
    }

    fun setParagraphShading(colorIndex: Int, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val clamped = colorIndex.coerceIn(0, RichDocument.SHADING_COLOR_COUNT - 1)
        pushUndoSnapshot(state.richDoc, debounced = false)
        val updated = RichEditorEngine.updateParagraphs(state.richDoc, selStart, selEnd) {
            it.copy(shadingColor = clamped)
        }
        updateRichDocument(updated)
    }

    fun setParagraphLeftBorder(colorIndex: Int, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val clamped = colorIndex.coerceIn(0, RichDocument.BORDER_COLOR_COUNT - 1)
        pushUndoSnapshot(state.richDoc, debounced = false)
        val updated = RichEditorEngine.updateParagraphs(state.richDoc, selStart, selEnd) {
            it.copy(leftBorderColor = clamped)
        }
        updateRichDocument(updated)
    }

    fun applyQuickStylePreset(
        blockType: RichBlockType,
        sizeScale: Float,
        bold: Boolean,
        italic: Boolean,
        textColor: Int,
        selStart: Int,
        selEnd: Int,
    ) {
        if (state.contentHidden) return
        pushUndoSnapshot(state.richDoc, debounced = false)
        var updated = RichEditorEngine.updateParagraphs(state.richDoc, selStart, selEnd) {
            it.copy(blockType = blockType)
        }
        val nextMask = InlineStyleMask(
            bold = bold,
            italic = italic,
            sizeScale = sizeScale,
            textColor = textColor,
        )
        if (selStart != selEnd) {
            updated = RichEditorEngine.applyInlineMask(updated, selStart, selEnd, nextMask)
        }
        updateRichDocument(updated, nextMask)
    }

    /** Sao chép định dạng (Format Painter) kiểu Microsoft Word. */
    fun copyFormat(selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        val captured = RichEditorEngine.activeInlineStyle(state.richDoc, selStart, selEnd)
        state = state.copy(copiedStyle = captured)
    }

    fun applyCopiedFormat(selStart: Int, selEnd: Int) {
        val copied = state.copiedStyle ?: return
        if (state.contentHidden || selStart == selEnd) return
        pushUndoSnapshot(state.richDoc, debounced = false)
        val updated = RichEditorEngine.applyInlineMask(state.richDoc, selStart, selEnd, copied)
        updateRichDocument(updated, copied)
        state = state.copy(copiedStyle = null)
    }

    fun clearCopiedFormat() {
        state = state.copy(copiedStyle = null)
    }

    fun insertSnippet(snippet: String, selStart: Int, selEnd: Int): RichEditResult {
        if (state.contentHidden || snippet.isEmpty()) return RichEditResult(state.richDoc, selStart, selEnd)
        pushUndoSnapshot(state.richDoc, debounced = false)
        val result = RichEditorEngine.insertTextAt(
            doc = state.richDoc,
            selStart = selStart,
            selEnd = selEnd,
            snippet = snippet,
            activeTypingStyle = state.typingStyle,
        )
        updateRichDocument(result.document)
        return result
    }

    fun replaceMatch(range: IntRange, replacement: String): RichEditResult {
        if (state.contentHidden) return RichEditResult(state.richDoc, range.first, range.first)
        pushUndoSnapshot(state.richDoc, debounced = false)
        val result = RichEditorEngine.replaceRange(state.richDoc, range, replacement)
        updateRichDocument(result.document)
        return result
    }

    fun replaceAllMatches(query: String, replacement: String): Int {
        if (state.contentHidden || query.isEmpty()) return 0
        val (updated, count) = RichEditorEngine.replaceAll(state.richDoc, query, replacement, ignoreCase = true)
        if (count > 0) {
            pushUndoSnapshot(state.richDoc, debounced = false)
            updateRichDocument(updated)
        }
        return count
    }

    fun clearFormatting(selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        pushUndoSnapshot(state.richDoc, debounced = false)
        val updated = RichEditorEngine.clearFormatting(state.richDoc, selStart, selEnd)
        updateRichDocument(updated, InlineStyleMask())
    }

    fun clearAllFormatting() {
        if (state.contentHidden) return
        pushUndoSnapshot(state.richDoc, debounced = false)
        updateRichDocument(RichEditorEngine.clearAllFormatting(state.richDoc), InlineStyleMask())
    }

    fun toggleBlockType(blockType: RichBlockType, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        pushUndoSnapshot(state.richDoc, debounced = false)
        val updated = RichEditorEngine.toggleBlockType(state.richDoc, selStart, selEnd, blockType)
        updateRichDocument(updated)
    }

    fun setAlignment(align: RichAlign, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        pushUndoSnapshot(state.richDoc, debounced = false)
        val updated = RichEditorEngine.updateParagraphs(state.richDoc, selStart, selEnd) {
            it.copy(align = align)
        }
        updateRichDocument(updated)
    }

    fun changeIndent(delta: Int, selStart: Int, selEnd: Int) {
        if (state.contentHidden) return
        pushUndoSnapshot(state.richDoc, debounced = false)
        val updated = RichEditorEngine.updateParagraphs(state.richDoc, selStart, selEnd) {
            it.copy(indent = (it.indent + delta).coerceIn(0, RichDocument.MAX_INDENT))
        }
        updateRichDocument(updated)
    }

    fun insertDivider(cursor: Int): RichEditResult {
        if (state.contentHidden) return RichEditResult(state.richDoc, cursor, cursor)
        pushUndoSnapshot(state.richDoc, debounced = false)
        val result = RichEditorEngine.insertDivider(state.richDoc, cursor)
        updateRichDocument(result.document)
        return result
    }

    fun togglePreviewCheckbox(paragraphIndex: Int) {
        if (state.contentHidden) return
        pushUndoSnapshot(state.richDoc, debounced = false)
        updateRichDocument(RichEditorEngine.toggleCheckboxAtParagraph(state.richDoc, paragraphIndex))
    }

    fun undo() {
        if (state.contentHidden || undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        redoStack.addLast(state.richDoc)
        state = state.copy(
            richDoc = prev,
            body = RichDocumentCodec.encode(prev),
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
        )
    }

    fun redo() {
        if (state.contentHidden || redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        undoStack.addLast(state.richDoc)
        state = state.copy(
            richDoc = next,
            body = RichDocumentCodec.encode(next),
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
        )
    }

    private fun toggleInlineFlag(
        selStart: Int,
        selEnd: Int,
        getter: (RichSpanStyle) -> Boolean,
        setter: (RichSpanStyle, Boolean) -> RichSpanStyle,
        maskToggle: (InlineStyleMask) -> InlineStyleMask,
    ) {
        if (state.contentHidden) return
        if (selStart != selEnd) {
            pushUndoSnapshot(state.richDoc, debounced = false)
            val updated = RichEditorEngine.toggleInlineFlag(state.richDoc, selStart, selEnd, getter, setter)
            val nextMask = RichEditorEngine.activeInlineStyle(updated, selStart, selEnd)
            updateRichDocument(updated, nextMask)
        } else {
            state = state.copy(typingStyle = maskToggle(state.typingStyle))
        }
    }

    private fun pushUndoSnapshot(snapshot: RichDocument, debounced: Boolean) {
        val now = System.currentTimeMillis()
        if (debounced && undoStack.isNotEmpty() && now - lastUndoPushMs < 700L) {
            return
        }
        if (undoStack.lastOrNull() == snapshot) return
        undoStack.addLast(snapshot)
        while (undoStack.size > MAX_UNDO_STEPS) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        lastUndoPushMs = now
    }

    private fun updateRichDocument(
        doc: RichDocument,
        typingStyle: InlineStyleMask = state.typingStyle,
    ) {
        state = state.copy(
            richDoc = doc,
            body = RichDocumentCodec.encode(doc),
            typingStyle = typingStyle,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
        )
    }

    // ---------- Checklist ----------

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
            val plain = state.richDoc.text
            val converted = plain.lineSequence()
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
            state = state.copy(
                type = NoteEntity.TYPE_CHECKLIST,
                items = converted,
                body = "",
                richDoc = RichDocument(),
            )
        } else {
            val text = state.items.joinToString("\n") { it.text }
            val paragraphs = state.items.map { item ->
                com.an.notes.core.common.rich.RichParagraphStyle(
                    blockType = if (item.done) RichBlockType.CHECK_ON else RichBlockType.CHECK_OFF,
                )
            }
            val doc = RichDocumentCodec.normalize(RichDocument(text = text, paragraphs = paragraphs))
            state = state.copy(
                type = NoteEntity.TYPE_TEXT,
                richDoc = doc,
                body = RichDocumentCodec.encode(doc),
                items = emptyList(),
            )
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

    fun setReminder(atMillis: Long?, repeatMode: RepeatMode = state.reminderRepeat) {
        state = state.copy(
            reminderAt = atMillis,
            reminderRepeat = if (atMillis == null) RepeatMode.NONE else repeatMode,
        )
    }

    fun setNotebook(name: String) {
        state = state.copy(notebook = name.trim().take(40))
    }

    fun setBookmarkColor(color: Int) {
        state = state.copy(bookmarkColor = color.coerceIn(0, 6))
    }

    fun setWashiTape(style: Int) {
        state = state.copy(washiTape = style.coerceIn(0, 6))
    }

    fun setSticker(sticker: String) {
        state = state.copy(sticker = sticker.trim().take(8))
    }

    fun addAttachment(attachment: NoteAttachment) {
        if (state.contentHidden) return
        if (state.attachments.size >= AppJson.MAX_ATTACHMENTS) return
        state = state.copy(attachments = state.attachments + attachment)
    }

    fun replaceAttachment(attachment: NoteAttachment) {
        if (state.contentHidden) return
        state = state.copy(
            attachments = state.attachments.map { if (it.id == attachment.id) attachment else it },
        )
    }

    fun removeAttachment(id: String) {
        if (state.contentHidden) return
        state = state.copy(attachments = state.attachments.filterNot { it.id == id })
    }

    // ---------- Bảng tương tác ----------

    fun addTable(rows: Int = 2, cols: Int = 3) {
        if (state.contentHidden || state.tables.size >= AppJson.MAX_TABLES) return
        val r = rows.coerceIn(1, 12)
        val c = cols.coerceIn(1, 8)
        val newTable = NoteTable(
            id = UUID.randomUUID().toString(),
            rows = List(r) { List(c) { "" } },
            hasHeader = true,
        )
        state = state.copy(tables = state.tables + newTable)
    }

    fun updateTableCell(tableId: String, row: Int, col: Int, value: String) {
        if (state.contentHidden) return
        state = state.copy(
            tables = state.tables.map { t ->
                if (t.id != tableId) t
                else t.copy(
                    rows = t.rows.mapIndexed { rIdx, r ->
                        if (rIdx != row) r
                        else r.mapIndexed { cIdx, cell -> if (cIdx == col) value.take(120) else cell }
                    },
                )
            },
        )
    }

    fun addTableRow(tableId: String) {
        if (state.contentHidden) return
        state = state.copy(
            tables = state.tables.map { t ->
                if (t.id != tableId || t.rows.size >= 20) t
                else t.copy(rows = t.rows + listOf(List(t.columnCount.coerceAtLeast(1)) { "" }))
            },
        )
    }

    fun removeTableRow(tableId: String) {
        if (state.contentHidden) return
        state = state.copy(
            tables = state.tables.map { t ->
                if (t.id != tableId || t.rows.size <= 1) t
                else t.copy(rows = t.rows.dropLast(1))
            },
        )
    }

    fun addTableColumn(tableId: String) {
        if (state.contentHidden) return
        state = state.copy(
            tables = state.tables.map { t ->
                if (t.id != tableId || t.columnCount >= 8) t
                else t.copy(rows = t.rows.map { it + "" })
            },
        )
    }

    fun removeTableColumn(tableId: String) {
        if (state.contentHidden) return
        state = state.copy(
            tables = state.tables.map { t ->
                if (t.id != tableId || t.columnCount <= 1) t
                else t.copy(rows = t.rows.map { it.dropLast(1) })
            },
        )
    }

    fun toggleTableHeader(tableId: String) {
        if (state.contentHidden) return
        state = state.copy(
            tables = state.tables.map { t ->
                if (t.id != tableId) t else t.copy(hasHeader = !t.hasHeader)
            },
        )
    }

    fun removeTable(tableId: String) {
        if (state.contentHidden) return
        state = state.copy(tables = state.tables.filterNot { it.id == tableId })
    }

    // ---------- Lịch sử phiên bản & Mẫu ghi chú ----------

    fun restoreRevision(revision: NoteRevisionEntity) {
        if (state.contentHidden) return
        pushUndoSnapshot(state.richDoc, debounced = false)
        val decodedDoc = RichDocumentCodec.decode(revision.body)
        state = state.copy(
            title = revision.title,
            body = revision.body,
            richDoc = decodedDoc,
            items = AppJson.decodeChecklist(revision.checklist),
            tables = AppJson.decodeTables(revision.tablesJson),
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            message = UiText.res(R.string.editor_history_restored),
        )
    }

    fun saveAsTemplate(name: String) {
        if (state.contentHidden) return
        val cleanName = name.trim().take(48)
        if (cleanName.isEmpty()) return
        val snapshot = state
        viewModelScope.launch {
            val tpl = NoteTemplateEntity(
                name = cleanName,
                title = snapshot.title,
                body = if (snapshot.isChecklist) "" else RichDocumentCodec.encode(snapshot.richDoc),
                type = snapshot.type,
                checklist = AppJson.encodeChecklist(snapshot.items),
                tablesJson = AppJson.encodeTables(snapshot.tables),
                color = snapshot.color,
                fontKey = NoteFont.fromName(snapshot.fontKey)?.name ?: "",
                createdAt = System.currentTimeMillis(),
            )
            repository.saveTemplate(tpl)
            state = state.copy(message = UiText.res(R.string.editor_template_saved))
        }
    }

    fun togglePreview() {
        state = state.copy(preview = !state.preview)
    }

    // ---------- Khoá / mã hoá ----------

    /** Mã hoá / giải mã tệp đính kèm trên đĩa khi khoá/mở khoá ghi chú. */
    val cryptoManager: CryptoManager get() = crypto

    fun lockNote(onFilesToEncrypt: (List<NoteAttachment>) -> Unit = {}) {
        if (state.locked || state.contentHidden) return
        val encodedBody = if (state.isChecklist) "" else RichDocumentCodec.encode(state.richDoc)
        val attachmentsToProtect = state.attachments
        cipherPayload = crypto.encrypt(
            AppJson.encodeSecret(
                SecretContent(
                    body = encodedBody,
                    checklist = state.items,
                    tables = state.tables,
                    attachments = attachmentsToProtect,
                ),
            ),
        )
        val idToPurge = state.id
        if (idToPurge > 0L) {
            viewModelScope.launch { repository.clearRevisionsForNote(idToPurge) }
        }
        if (attachmentsToProtect.isNotEmpty()) {
            onFilesToEncrypt(attachmentsToProtect)
        }
        undoStack.clear()
        redoStack.clear()
        state = state.copy(
            locked = true,
            unlocked = false,
            body = "",
            richDoc = RichDocument(),
            items = emptyList(),
            tables = emptyList(),
            attachments = emptyList(),
            preview = false,
            canUndo = false,
            canRedo = false,
        )
    }

    /** Chỉ gọi sau khi BiometricGate xác thực thành công. */
    fun unlockNote(onFilesToDecrypt: (List<NoteAttachment>) -> Unit = {}) {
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
        if (secret.attachments.isNotEmpty()) {
            onFilesToDecrypt(secret.attachments)
        }
        state = state.copy(
            body = secret.body,
            richDoc = RichDocumentCodec.decode(secret.body),
            items = secret.checklist,
            tables = secret.tables,
            attachments = secret.attachments,
            unlocked = true,
        )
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
        val encodedBody = if (snapshot.isChecklist) {
            ""
        } else {
            RichDocumentCodec.encode(snapshot.richDoc)
        }

        val bodyToStore: String
        val checklistToStore: String
        val tablesToStore: String
        val attachmentsToStore: String
        if (snapshot.locked) {
            if (snapshot.unlocked) {
                cipherPayload = crypto.encrypt(
                    AppJson.encodeSecret(
                        SecretContent(
                            body = encodedBody,
                            checklist = items,
                            tables = snapshot.tables,
                            attachments = snapshot.attachments,
                        ),
                    ),
                )
            }
            if (cipherPayload.isEmpty()) return 0L
            bodyToStore = cipherPayload
            checklistToStore = NoteEntity.EMPTY_LIST
            tablesToStore = NoteEntity.EMPTY_LIST
            attachmentsToStore = NoteEntity.EMPTY_LIST
        } else {
            bodyToStore = Sanitizer.body(encodedBody)
            checklistToStore = AppJson.encodeChecklist(items)
            tablesToStore = AppJson.encodeTables(snapshot.tables)
            attachmentsToStore = AppJson.encodeAttachments(snapshot.attachments)
        }

        val plainContentEmpty = snapshot.richDoc.text.isEmpty() &&
            snapshot.richDoc.paragraphs.all { it.isDefault } &&
            snapshot.attachments.isEmpty() &&
            snapshot.tables.isEmpty()
        val isEmpty = title.isEmpty() &&
            (if (snapshot.isChecklist) items.isEmpty() && snapshot.attachments.isEmpty() && snapshot.tables.isEmpty() else plainContentEmpty) &&
            !snapshot.locked
        if (isEmpty && snapshot.id == 0L) return 0L

        val now = System.currentTimeMillis()
        val entity = NoteEntity(
            id = snapshot.id,
            title = title,
            body = bodyToStore,
            type = snapshot.type,
            checklist = checklistToStore,
            color = snapshot.color.coerceIn(0, COLOR_COUNT - 1),
            fontKey = NoteFont.fromName(snapshot.fontKey)?.name ?: "",
            notebook = snapshot.notebook.trim().take(40),
            bookmarkColor = snapshot.bookmarkColor.coerceIn(0, 6),
            washiTape = snapshot.washiTape.coerceIn(0, 6),
            sticker = snapshot.sticker.trim().take(8),
            attachmentsJson = attachmentsToStore,
            tablesJson = tablesToStore,
            pinned = snapshot.pinned,
            favorite = snapshot.favorite,
            archived = snapshot.archived,
            trashed = false,
            trashedAt = null,
            locked = snapshot.locked,
            reminderAt = snapshot.reminderAt,
            reminderRepeat = snapshot.reminderRepeat.name,
            createdAt = if (snapshot.createdAt > 0L) snapshot.createdAt else now,
            updatedAt = now,
        )

        val id = repository.saveNote(entity, snapshot.tags)

        val reminderAt = snapshot.reminderAt
        if (reminderAt != null && reminderAt > now) {
            reminders.schedule(id, title.take(REMINDER_TITLE_MAX), reminderAt, snapshot.reminderRepeat)
        } else {
            reminders.cancel(id)
        }
        return id
    }

    companion object {
        /** Số nhãn màu kiểu Google Keep; phải khớp với UI (noteContainerColor). */
        const val COLOR_COUNT = 12

        /** Tiêu đề nhắc hẹn tối đa; để trống sẽ dùng tiêu đề mặc định ở tầng app. */
        const val REMINDER_TITLE_MAX = 60

        private const val MAX_UNDO_STEPS = 40
    }
}
