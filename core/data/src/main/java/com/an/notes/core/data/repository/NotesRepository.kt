package com.an.notes.core.data.repository

import androidx.room.withTransaction
import com.an.notes.core.common.text.Sanitizer
import com.an.notes.core.common.text.SearchKey
import com.an.notes.core.data.db.NoteDao
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.db.NoteTagCrossRef
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.data.db.NotesDatabase
import com.an.notes.core.data.db.TagDao
import com.an.notes.core.data.db.TagEntity
import kotlinx.coroutines.flow.Flow

class NotesRepository(
    private val database: NotesDatabase,
    private val noteDao: NoteDao,
    private val tagDao: TagDao,
) {

    fun observeAll(): Flow<List<NoteWithTags>> = noteDao.observeAll()

    fun observeTags(): Flow<List<TagEntity>> = tagDao.observeAll()

    suspend fun getNote(noteId: Long): NoteWithTags? = noteDao.getById(noteId)

    suspend fun trashCount(): Int = noteDao.trashCount()

    /**
     * Lưu ghi chú (insert hoặc update) kèm danh sách thẻ, trong 1 transaction
     * để không bao giờ tồn tại trạng thái "ghi chú đã lưu nhưng thẻ thì chưa".
     */
    suspend fun saveNote(note: NoteEntity, tagNames: List<String>): Long =
        database.withTransaction {
            // Khoá tìm kiếm luôn được tính lại từ nội dung thật, không tin giá trị
            // do tầng UI truyền xuống.
            val stored = note.copy(
                searchKey = SearchKey.forNote(note.title, note.body, note.locked),
            )
            val id = if (stored.id == 0L) {
                noteDao.insert(stored)
            } else {
                noteDao.update(stored)
                stored.id
            }
            replaceTags(id, tagNames)
            id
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

    suspend fun deleteForever(noteId: Long) {
        database.withTransaction {
            noteDao.deleteById(noteId)
            tagDao.deleteOrphans()
        }
    }

    suspend fun emptyTrash() {
        database.withTransaction {
            noteDao.deleteAllTrashed()
            tagDao.deleteOrphans()
        }
    }

    suspend fun setPinned(noteId: Long, pinned: Boolean) =
        noteDao.setPinned(noteId, pinned, System.currentTimeMillis())

    suspend fun setFavorite(noteId: Long, favorite: Boolean) =
        noteDao.setFavorite(noteId, favorite, System.currentTimeMillis())

    suspend fun setArchived(noteId: Long, archived: Boolean) =
        noteDao.setArchived(noteId, archived, System.currentTimeMillis())

    /** Ghi chú chưa xoá + tên thẻ tương ứng, dùng cho xuất JSON. */
    suspend fun exportSnapshot(): List<Pair<NoteEntity, List<String>>> =
        noteDao.snapshotForExport().map { note ->
            note to tagDao.tagsForNote(note.id).map { it.name }
        }

    suspend fun insertImported(note: NoteEntity, tagNames: List<String>): Long = saveNote(note, tagNames)
}
