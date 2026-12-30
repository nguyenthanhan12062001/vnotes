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

    @Query("SELECT COUNT(*) FROM notes WHERE trashed = 1")
    suspend fun trashCount(): Int

    @Query(
        "SELECT * FROM notes WHERE trashed = 0 AND archived = 0 " +
            "ORDER BY pinned DESC, updatedAt DESC"
    )
    suspend fun snapshotForExport(): List<NoteEntity>

    /** Dùng để dựng lại searchKey khi migrate schema (xem NotesMigrations). */
    @Query("SELECT id, title, body, locked FROM notes")
    suspend fun rowsForSearchKey(): List<SearchKeyRow>

    @Query("UPDATE notes SET searchKey = :key WHERE id = :noteId")
    suspend fun updateSearchKey(noteId: Long, key: String)
}
