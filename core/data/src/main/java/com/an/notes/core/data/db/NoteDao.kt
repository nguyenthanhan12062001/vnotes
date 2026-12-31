package com.an.notes.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Mọi truy vấn đều dùng câu lệnh tĩnh + tham số bind (không nối chuỗi SQL)
 * => loại bỏ hoàn toàn nguy cơ SQL injection.
 */
@Dao
interface NoteDao {

    @Transaction
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getById(noteId: Long): NoteWithTags?

    @Query("SELECT DISTINCT notebook FROM notes WHERE notebook != '' AND trashed = 0 ORDER BY notebook COLLATE NOCASE ASC")
    fun observeNotebooks(): Flow<List<String>>

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteById(noteId: Long)

    @Query("DELETE FROM notes WHERE trashed = 1")
    suspend fun deleteAllTrashed()

    @Query(
        "UPDATE notes SET trashed = 1, trashedAt = :now, pinned = false, " +
            "reminderAt = NULL, updatedAt = :now WHERE id = :noteId"
    )
    suspend fun moveToTrash(noteId: Long, now: Long)

    @Query("UPDATE notes SET trashed = 0, trashedAt = NULL, updatedAt = :now WHERE id = :noteId")
    suspend fun restoreFromTrash(noteId: Long, now: Long)

    @Query("UPDATE notes SET pinned = :pinned, updatedAt = :now WHERE id = :noteId")
    suspend fun setPinned(noteId: Long, pinned: Boolean, now: Long)

    @Query("UPDATE notes SET favorite = :favorite, updatedAt = :now WHERE id = :noteId")
    suspend fun setFavorite(noteId: Long, favorite: Boolean, now: Long)

    @Query("UPDATE notes SET archived = :archived, updatedAt = :now WHERE id = :noteId")
    suspend fun setArchived(noteId: Long, archived: Boolean, now: Long)

    @Query("UPDATE notes SET color = :color, updatedAt = :now WHERE id = :noteId")
    suspend fun setColor(noteId: Long, color: Int, now: Long)

    @Query("UPDATE notes SET notebook = :notebook, updatedAt = :now WHERE id = :noteId")
    suspend fun setNotebook(noteId: Long, notebook: String, now: Long)

    @Query("UPDATE notes SET reminderAt = :reminderAt, updatedAt = :now WHERE id = :noteId")
    suspend fun setReminderAt(noteId: Long, reminderAt: Long?, now: Long)

    @Query("UPDATE notes SET reminderAt = :reminderAt, reminderRepeat = :repeat, updatedAt = :now WHERE id = :noteId")
    suspend fun setReminder(noteId: Long, reminderAt: Long?, repeat: String, now: Long)

    @Query("SELECT COUNT(*) FROM notes WHERE trashed = 1")
    suspend fun trashCount(): Int

    @Query(
        "SELECT * FROM notes WHERE trashed = 0 AND archived = 0 " +
            "ORDER BY pinned DESC, updatedAt DESC"
    )
    suspend fun snapshotForExport(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 0 ORDER BY pinned DESC, updatedAt DESC LIMIT :limit")
    suspend fun topNotesForWidget(limit: Int): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 0 AND locked = 0 AND type = 'checklist' ORDER BY pinned DESC, updatedAt DESC LIMIT 1")
    suspend fun latestChecklistForWidget(): NoteEntity?

    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 0 AND locked = 0 ORDER BY pinned DESC, updatedAt DESC LIMIT :limit")
    suspend fun unlockedNotesForPicker(limit: Int = 50): List<NoteEntity>

    @Query(
        "UPDATE notes SET checklist = :checklistJson, searchKey = :searchKey, " +
            "previewText = :previewText, checklistDone = :checklistDone, checklistTotal = :checklistTotal, " +
            "wordCount = :wordCount, updatedAt = :now WHERE id = :noteId AND locked = 0",
    )
    suspend fun updateChecklist(
        noteId: Long,
        checklistJson: String,
        searchKey: String,
        previewText: String,
        checklistDone: Int,
        checklistTotal: Int,
        wordCount: Int,
        now: Long,
    )

    @Query("SELECT id, title, body, locked FROM notes")
    suspend fun rowsForSearchKey(): List<SearchKeyRow>

    @Query("UPDATE notes SET searchKey = :key WHERE id = :noteId")
    suspend fun updateSearchKey(noteId: Long, key: String)

    @Query("SELECT attachmentsJson FROM notes")
    suspend fun allAttachmentsJson(): List<String>

    @Query("SELECT attachmentsJson FROM notes WHERE trashed = 1")
    suspend fun trashedAttachmentsJson(): List<String>

    @Query("SELECT attachmentsJson FROM notes WHERE trashed = 1 AND trashedAt IS NOT NULL AND trashedAt < :cutoffMillis")
    suspend fun expiredTrashedAttachmentsJson(cutoffMillis: Long): List<String>

    @Query("DELETE FROM notes WHERE trashed = 1 AND trashedAt IS NOT NULL AND trashedAt < :cutoffMillis")
    suspend fun deleteExpiredTrashed(cutoffMillis: Long): Int

    @Query("SELECT * FROM notes WHERE trashed = 0")
    suspend fun allActiveAndArchived(): List<NoteEntity>

    /** Truy vấn chỉ mục toàn văn FTS4 O(log N) trả về danh sách id ghi chú khớp từ khoá. */
    @Query("SELECT docid FROM notes_fts WHERE notes_fts MATCH :matchQuery")
    suspend fun searchFtsIds(matchQuery: String): List<Long>

    /** Tổng hợp thống kê trực tiếp bằng SQL (0 lần đọc body / parse JSON). */
    @Query(
        "SELECT COUNT(*) AS totalNotes, " +
            "COALESCE(SUM(wordCount), 0) AS totalWords, " +
            "COALESCE(SUM(checklistDone), 0) AS checklistDone, " +
            "COALESCE(SUM(checklistTotal), 0) AS checklistTotal " +
            "FROM notes WHERE trashed = 0",
    )
    suspend fun insightsAggregate(): NoteInsightsAggregate

    /** Chỉ lấy dấu thời gian tạo/sửa để tính chuỗi ngày viết mà không tải nội dung nặng. */
    @Query("SELECT createdAt, updatedAt FROM notes WHERE trashed = 0")
    suspend fun allActiveTimestamps(): List<NoteTimestampRow>
}
