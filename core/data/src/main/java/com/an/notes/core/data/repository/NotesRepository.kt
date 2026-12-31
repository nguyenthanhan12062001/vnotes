package com.an.notes.core.data.repository

import androidx.room.withTransaction
import com.an.notes.core.common.model.NoteSummaryExtractor
import com.an.notes.core.common.text.Sanitizer
import com.an.notes.core.common.text.SearchKey
import com.an.notes.core.data.db.NoteDao
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.db.NoteInsightsAggregate
import com.an.notes.core.data.db.NoteRevisionDao
import com.an.notes.core.data.db.NoteRevisionEntity
import com.an.notes.core.data.db.NoteTagCrossRef
import com.an.notes.core.data.db.NoteTemplateDao
import com.an.notes.core.data.db.NoteTemplateEntity
import com.an.notes.core.data.db.NoteTimestampRow
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.data.db.NotebookDao
import com.an.notes.core.data.db.NotebookEntity
import com.an.notes.core.data.db.NotesDatabase
import com.an.notes.core.data.db.TagDao
import com.an.notes.core.data.db.TagEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class NotesRepository(
    private val database: NotesDatabase,
    private val noteDao: NoteDao,
    private val tagDao: TagDao,
    private val revisionDao: NoteRevisionDao? = null,
    private val templateDao: NoteTemplateDao? = null,
    private val notebookDao: NotebookDao? = null,
) {

    private val revisions: NoteRevisionDao? get() = revisionDao ?: runCatching { database.revisionDao() }.getOrNull()
    private val templates: NoteTemplateDao? get() = templateDao ?: runCatching { database.templateDao() }.getOrNull()
    private val notebooksMeta: NotebookDao? get() = notebookDao ?: runCatching { database.notebookDao() }.getOrNull()

    fun observeAll(): Flow<List<NoteWithTags>> = noteDao.observeAll()

    fun observeTags(): Flow<List<TagEntity>> = tagDao.observeAll()

    fun observeNotebooks(): Flow<List<String>> = noteDao.observeNotebooks()

    fun observeNotebookCovers(): Flow<List<NotebookEntity>> =
        notebooksMeta?.observeAll() ?: emptyFlow()

    suspend fun saveNotebookCover(notebook: NotebookEntity) {
        val cleanName = notebook.name.trim().take(40)
        if (cleanName.isEmpty()) return
        notebooksMeta?.upsert(
            notebook.copy(
                name = cleanName,
                coverColor = notebook.coverColor.coerceIn(0, 11),
                spineLabel = notebook.spineLabel.trim().take(24),
            ),
        )
    }

    suspend fun deleteNotebookCover(name: String) {
        notebooksMeta?.deleteByName(name)
    }

    fun observeRevisions(noteId: Long): Flow<List<NoteRevisionEntity>> =
        revisions?.observeForNote(noteId) ?: emptyFlow()

    fun observeTemplates(): Flow<List<NoteTemplateEntity>> =
        templates?.observeAll() ?: emptyFlow()

    suspend fun getNote(noteId: Long): NoteWithTags? = noteDao.getById(noteId)

    suspend fun topNotesForWidget(limit: Int = 5): List<NoteEntity> = noteDao.topNotesForWidget(limit)

    suspend fun latestChecklistForWidget(): NoteEntity? = noteDao.latestChecklistForWidget()

    suspend fun unlockedNotesForPicker(limit: Int = 50): List<NoteEntity> = noteDao.unlockedNotesForPicker(limit)

    suspend fun toggleChecklistItemFromWidget(noteId: Long, itemId: String): NoteEntity? =
        toggleChecklistItem(noteId, itemId)

    suspend fun toggleChecklistItem(noteId: Long, itemId: String): NoteEntity? {
        val row = noteDao.getById(noteId)?.note ?: return null
        if (row.locked) return null
        val items = com.an.notes.core.common.model.AppJson.decodeChecklist(row.checklist)
        val updated = items.map { if (it.id == itemId) it.copy(done = !it.done) else it }
        if (updated == items) return row
        val checklistJson = com.an.notes.core.common.model.AppJson.encodeChecklist(updated)
        val searchKey = SearchKey.forNote(row.title, row.body, false, checklistJson, row.tablesJson, row.notebook)
        val summary = NoteSummaryExtractor.extract(
            title = row.title,
            body = row.body,
            isChecklist = row.isChecklist,
            checklistJson = checklistJson,
            attachmentsJson = row.attachmentsJson,
            tablesJson = row.tablesJson,
            locked = false,
        )
        val now = System.currentTimeMillis()
        noteDao.updateChecklist(
            noteId = noteId,
            checklistJson = checklistJson,
            searchKey = searchKey,
            previewText = summary.previewText,
            checklistDone = summary.checklistDone,
            checklistTotal = summary.checklistTotal,
            wordCount = summary.wordCount,
            now = now,
        )
        return row.copy(
            checklist = checklistJson,
            searchKey = searchKey,
            previewText = summary.previewText,
            checklistDone = summary.checklistDone,
            checklistTotal = summary.checklistTotal,
            wordCount = summary.wordCount,
            updatedAt = now,
        )
    }

    suspend fun quickCreateNote(
        title: String = "",
        body: String = "",
        isChecklist: Boolean = false,
        checklistItems: List<com.an.notes.core.common.model.ChecklistItem> = emptyList(),
        notebook: String = "",
        reminderAt: Long? = null,
        tags: List<String> = emptyList(),
    ): Long {
        val now = System.currentTimeMillis()
        val cleanTitle = Sanitizer.title(title)
        val cleanBody = Sanitizer.body(body)
        val checklistJson = if (isChecklist) {
            com.an.notes.core.common.model.AppJson.encodeChecklist(checklistItems)
        } else {
            NoteEntity.EMPTY_LIST
        }
        val entity = NoteEntity(
            title = cleanTitle,
            body = cleanBody,
            type = if (isChecklist) NoteEntity.TYPE_CHECKLIST else NoteEntity.TYPE_TEXT,
            checklist = checklistJson,
            notebook = notebook.trim().take(40),
            reminderAt = reminderAt,
            createdAt = now,
            updatedAt = now,
        )
        return saveNote(entity, tags)
    }

    suspend fun mergeNotes(
        noteIds: Set<Long>,
        mergedTitle: String,
        untitledLabel: String,
    ): Long? = database.withTransaction {
        if (noteIds.size < 2) return@withTransaction null
        val loaded = noteIds.mapNotNull { id ->
            noteDao.getById(id)?.takeIf { !it.note.locked && !it.note.trashed }
        }.sortedByDescending { it.note.updatedAt }
        if (loaded.size < 2) return@withTransaction null

        val bodyBuilder = StringBuilder()
        val mergedChecklist = ArrayList<com.an.notes.core.common.model.ChecklistItem>()
        val mergedTables = ArrayList<com.an.notes.core.common.model.NoteTable>()
        val mergedAttachments = ArrayList<com.an.notes.core.common.model.NoteAttachment>()
        val mergedTags = LinkedHashSet<String>()
        var sharedNotebook = ""

        loaded.forEachIndexed { index, pair ->
            val n = pair.note
            if (sharedNotebook.isEmpty() && n.notebook.isNotBlank()) sharedNotebook = n.notebook
            pair.tags.forEach { mergedTags.add(it.name) }
            val heading = n.title.trim().ifEmpty { untitledLabel }
            val plain = com.an.notes.core.common.rich.RichDocumentCodec.extractPlainText(n.body).trim()
            if (plain.isNotEmpty() || !n.isChecklist) {
                if (bodyBuilder.isNotEmpty()) bodyBuilder.append("\n\n---\n\n")
                bodyBuilder.append("## ").append(heading)
                if (plain.isNotEmpty()) bodyBuilder.append("\n\n").append(plain)
            }
            if (n.isChecklist) {
                val items = com.an.notes.core.common.model.AppJson.decodeChecklist(n.checklist)
                items.forEachIndexed { itemIdx, item ->
                    mergedChecklist.add(item.copy(id = "m_${index}_${itemIdx}_${item.id}"))
                }
            }
            mergedTables += com.an.notes.core.common.model.AppJson.decodeTables(n.tablesJson)
            mergedAttachments += com.an.notes.core.common.model.AppJson.decodeAttachments(n.attachmentsJson)
        }

        val now = System.currentTimeMillis()
        val hasChecklist = mergedChecklist.isNotEmpty()
        val finalTitle = Sanitizer.title(mergedTitle).ifBlank {
            Sanitizer.title(loaded.first().note.title.ifBlank { untitledLabel })
        }
        val entity = NoteEntity(
            title = finalTitle,
            body = Sanitizer.body(bodyBuilder.toString()),
            type = if (hasChecklist && bodyBuilder.isEmpty()) NoteEntity.TYPE_CHECKLIST else NoteEntity.TYPE_TEXT,
            checklist = if (hasChecklist) {
                com.an.notes.core.common.model.AppJson.encodeChecklist(mergedChecklist)
            } else {
                NoteEntity.EMPTY_LIST
            },
            tablesJson = com.an.notes.core.common.model.AppJson.encodeTables(mergedTables),
            attachmentsJson = com.an.notes.core.common.model.AppJson.encodeAttachments(mergedAttachments),
            notebook = sharedNotebook,
            createdAt = now,
            updatedAt = now,
        )
        saveNote(entity, mergedTags.toList())
    }

    suspend fun trashCount(): Int = noteDao.trashCount()

    suspend fun saveNote(note: NoteEntity, tagNames: List<String>): Long =
        database.withTransaction {
            val cleanTags = Sanitizer.tags(tagNames)
            val attLabels = if (note.locked) {
                emptyList()
            } else {
                com.an.notes.core.common.model.AppJson.decodeAttachments(note.attachmentsJson)
                    .map { it.label }
            }
            val summary = NoteSummaryExtractor.extract(
                title = note.title,
                body = note.body,
                isChecklist = note.isChecklist,
                checklistJson = note.checklist,
                attachmentsJson = note.attachmentsJson,
                tablesJson = note.tablesJson,
                locked = note.locked,
            )
            val stored = note.copy(
                searchKey = SearchKey.forNote(
                    title = note.title,
                    body = note.body,
                    locked = note.locked,
                    checklistJson = note.checklist,
                    tablesJson = note.tablesJson,
                    notebook = note.notebook,
                    attachmentLabels = attLabels,
                    tags = cleanTags,
                ),
                previewText = summary.previewText,
                firstAttachmentPath = summary.firstAttachmentPath,
                attachmentCount = summary.attachmentCount,
                audioCount = summary.audioCount,
                tableCount = summary.tableCount,
                checklistDone = summary.checklistDone,
                checklistTotal = summary.checklistTotal,
                wordCount = summary.wordCount,
            )
            // Lưu bản chụp lịch sử phiên bản tự động nếu ghi chú cũ đã có nội dung khác.
            if (stored.id > 0L && !stored.locked) {
                val previous = noteDao.getById(stored.id)?.note
                if (previous != null && !previous.locked) {
                    val changed = previous.title != stored.title ||
                        previous.body != stored.body ||
                        previous.checklist != stored.checklist ||
                        previous.tablesJson != stored.tablesJson
                    val hasContent = previous.title.isNotBlank() || previous.body.isNotBlank() || previous.checklist != "[]"
                    if (changed && hasContent) {
                        revisions?.let { rDao ->
                            val latest = rDao.latestForNote(stored.id)
                            val elapsed = if (latest == null) Long.MAX_VALUE else System.currentTimeMillis() - latest.createdAt
                            if (latest == null || elapsed >= REVISION_COOLDOWN_MS || latest.body != previous.body) {
                                rDao.insert(
                                    NoteRevisionEntity(
                                        noteId = stored.id,
                                        title = previous.title,
                                        body = previous.body,
                                        checklist = previous.checklist,
                                        tablesJson = previous.tablesJson,
                                        createdAt = System.currentTimeMillis(),
                                    ),
                                )
                                rDao.pruneOld(stored.id, MAX_REVISIONS)
                            }
                        }
                    }
                }
            }

            val id = if (stored.id == 0L) {
                noteDao.insert(stored)
            } else {
                noteDao.update(stored)
                stored.id
            }
            replaceTags(id, cleanTags)
            id
        }

    /** Xoá toàn bộ lịch sử phiên bản plaintext của ghi chú (gọi khi khoá ghi chú để tránh rò rỉ). */
    suspend fun clearRevisionsForNote(noteId: Long) {
        if (noteId <= 0L) return
        revisions?.clearForNote(noteId)
    }

    private suspend fun replaceTags(noteId: Long, tagNames: List<String>) {
        tagDao.clearForNote(noteId)
        for (name in Sanitizer.tags(tagNames)) {
            val tagId = resolveTagId(name)
            if (tagId > 0L) tagDao.link(NoteTagCrossRef(noteId = noteId, tagId = tagId))
        }
        tagDao.deleteOrphans()
    }

    private suspend fun resolveTagId(name: String): Long {
        tagDao.findId(name)?.let { return it }
        val inserted = tagDao.insert(TagEntity(name = name))
        return if (inserted > 0L) inserted else tagDao.findId(name) ?: 0L
    }

    suspend fun moveToTrash(noteId: Long) = noteDao.moveToTrash(noteId, System.currentTimeMillis())

    suspend fun restore(noteId: Long) = noteDao.restoreFromTrash(noteId, System.currentTimeMillis())

    /** Xoá vĩnh viễn ghi chú và trả về danh sách đường dẫn tệp đính kèm cần dọn khỏi ổ đĩa. */
    suspend fun deleteForever(noteId: Long): List<String> = database.withTransaction {
        val paths = noteDao.getById(noteId)?.note?.let { extractAttachmentPaths(it.attachmentsJson) }.orEmpty()
        noteDao.deleteById(noteId)
        tagDao.deleteOrphans()
        paths
    }

    /** Dọn sạch thùng rác và trả về danh sách đường dẫn tệp đính kèm cần dọn khỏi ổ đĩa. */
    suspend fun emptyTrash(): List<String> = database.withTransaction {
        val paths = noteDao.trashedAttachmentsJson().flatMap { extractAttachmentPaths(it) }
        noteDao.deleteAllTrashed()
        tagDao.deleteOrphans()
        paths
    }

    /** Tự động xoá các ghi chú trong thùng rác quá [maxAgeDays] ngày; trả về số ghi chú đã xoá và danh sách file cần dọn. */
    suspend fun purgeExpiredTrash(maxAgeDays: Int): Pair<Int, List<String>> {
        if (maxAgeDays <= 0) return 0 to emptyList()
        val cutoff = System.currentTimeMillis() - maxAgeDays * DAY_MS
        return database.withTransaction {
            val paths = noteDao.expiredTrashedAttachmentsJson(cutoff).flatMap { extractAttachmentPaths(it) }
            val deleted = noteDao.deleteExpiredTrashed(cutoff)
            if (deleted > 0) tagDao.deleteOrphans()
            deleted to paths
        }
    }

    suspend fun allReferencedAttachmentPaths(): Set<String> =
        noteDao.allAttachmentsJson().flatMapTo(HashSet()) { extractAttachmentPaths(it) }

    suspend fun allActiveAndArchivedNotes(): List<NoteEntity> = noteDao.allActiveAndArchived()

    suspend fun insightsAggregate(): NoteInsightsAggregate = noteDao.insightsAggregate()

    suspend fun activeNoteTimestamps(): List<NoteTimestampRow> = noteDao.allActiveTimestamps()

    /**
     * Tìm ID ghi chú bằng FTS4 (O(log N)).
     * Trả về null nếu truy vấn rỗng hoặc chỉ chứa ký tự đặc biệt để caller fallback an toàn.
     */
    suspend fun searchNoteIdsFts(rawQuery: String): Set<Long>? {
        val normalized = SearchKey.normalize(rawQuery)
        if (normalized.isEmpty()) return null
        val tokens = normalized.split(' ')
            .map { tok -> tok.filter { it.isLetterOrDigit() } }
            .filter { it.isNotEmpty() }
            .distinct()
        if (tokens.isEmpty()) return null
        val matchExpr = tokens.joinToString(" ") { "$it*" }
        return runCatching { noteDao.searchFtsIds(matchExpr).toSet() }.getOrNull()
    }

    private fun extractAttachmentPaths(attachmentsJson: String): List<String> {
        if (attachmentsJson.length <= 2) return emptyList()
        return com.an.notes.core.common.model.AppJson.decodeAttachments(attachmentsJson)
            .map { it.path }
            .filter { it.isNotBlank() }
    }

    suspend fun setPinned(noteId: Long, pinned: Boolean) =
        noteDao.setPinned(noteId, pinned, System.currentTimeMillis())

    suspend fun setFavorite(noteId: Long, favorite: Boolean) =
        noteDao.setFavorite(noteId, favorite, System.currentTimeMillis())

    suspend fun setArchived(noteId: Long, archived: Boolean) =
        noteDao.setArchived(noteId, archived, System.currentTimeMillis())

    suspend fun setColor(noteId: Long, color: Int) =
        noteDao.setColor(noteId, color.coerceIn(0, 11), System.currentTimeMillis())

    suspend fun setNotebook(noteId: Long, notebook: String) =
        noteDao.setNotebook(noteId, notebook.trim().take(40), System.currentTimeMillis())

    suspend fun setReminderAt(noteId: Long, reminderAt: Long?) =
        noteDao.setReminderAt(noteId, reminderAt, System.currentTimeMillis())

    suspend fun setReminder(noteId: Long, reminderAt: Long?, repeat: String) =
        noteDao.setReminder(noteId, reminderAt, repeat, System.currentTimeMillis())

    // ---------- Thao tác hàng loạt (Multi-select) ----------

    suspend fun batchSetPinned(ids: Set<Long>, pinned: Boolean) {
        val now = System.currentTimeMillis()
        database.withTransaction { ids.forEach { noteDao.setPinned(it, pinned, now) } }
    }

    suspend fun batchSetColor(ids: Set<Long>, color: Int) {
        val now = System.currentTimeMillis()
        val safeColor = color.coerceIn(0, 11)
        database.withTransaction { ids.forEach { noteDao.setColor(it, safeColor, now) } }
    }

    suspend fun batchSetNotebook(ids: Set<Long>, notebook: String) {
        val now = System.currentTimeMillis()
        val safeName = notebook.trim().take(40)
        database.withTransaction { ids.forEach { noteDao.setNotebook(it, safeName, now) } }
    }

    suspend fun batchSetArchived(ids: Set<Long>, archived: Boolean) {
        val now = System.currentTimeMillis()
        database.withTransaction { ids.forEach { noteDao.setArchived(it, archived, now) } }
    }

    suspend fun batchMoveToTrash(ids: Set<Long>) {
        val now = System.currentTimeMillis()
        database.withTransaction { ids.forEach { noteDao.moveToTrash(it, now) } }
    }

    suspend fun batchRestore(ids: Set<Long>) {
        val now = System.currentTimeMillis()
        database.withTransaction { ids.forEach { noteDao.restoreFromTrash(it, now) } }
    }

    suspend fun batchDeleteForever(ids: Set<Long>): List<String> = database.withTransaction {
        val paths = ArrayList<String>()
        ids.forEach { id ->
            noteDao.getById(id)?.note?.let { paths += extractAttachmentPaths(it.attachmentsJson) }
            noteDao.deleteById(id)
        }
        tagDao.deleteOrphans()
        paths
    }

    // ---------- Mẫu ghi chú (Templates Library) ----------

    suspend fun saveTemplate(template: NoteTemplateEntity): Long =
        templates?.insert(template) ?: 0L

    suspend fun getTemplate(id: Long): NoteTemplateEntity? =
        templates?.getById(id)

    suspend fun deleteTemplate(id: Long) {
        templates?.deleteById(id)
    }

    suspend fun templatesSnapshot(): List<NoteTemplateEntity> =
        templates?.getAll().orEmpty()

    suspend fun notebookCoversSnapshot(): List<NotebookEntity> =
        notebooksMeta?.getAll().orEmpty()

    /** Ghi chú chưa xoá + tên thẻ tương ứng, dùng cho xuất JSON / ZIP. */
    suspend fun exportSnapshot(): List<Pair<NoteEntity, List<String>>> =
        noteDao.snapshotForExport().map { note ->
            note to tagDao.tagsForNote(note.id).map { it.name }
        }

    suspend fun insertImported(note: NoteEntity, tagNames: List<String>): Long = saveNote(note, tagNames)

    private companion object {
        const val MAX_REVISIONS = 15
        const val REVISION_COOLDOWN_MS = 20_000L
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
