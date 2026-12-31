package com.an.notes.core.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Bản chụp lịch sử phiên bản cục bộ của một ghi chú (tối đa 15 bản gần nhất / ghi chú). */
@Entity(
    tableName = "note_revisions",
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["noteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("noteId"), Index("createdAt")],
)
data class NoteRevisionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val noteId: Long,
    val title: String = "",
    val body: String = "",
    val checklist: String = "[]",
    val tablesJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
)

/** Mẫu ghi chú do người dùng tự lưu để tái sử dụng nhanh (100% offline). */
@Entity(
    tableName = "note_templates",
    indices = [Index("createdAt")],
)
data class NoteTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val title: String = "",
    val body: String = "",
    val type: String = NoteEntity.TYPE_TEXT,
    val checklist: String = "[]",
    val tablesJson: String = "[]",
    val color: Int = 0,
    val fontKey: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface NoteRevisionDao {

    @Query("SELECT * FROM note_revisions WHERE noteId = :noteId ORDER BY createdAt DESC LIMIT 20")
    fun observeForNote(noteId: Long): Flow<List<NoteRevisionEntity>>

    @Query("SELECT * FROM note_revisions WHERE noteId = :noteId ORDER BY createdAt DESC LIMIT 1")
    suspend fun latestForNote(noteId: Long): NoteRevisionEntity?

    @Insert
    suspend fun insert(revision: NoteRevisionEntity): Long

    @Query(
        "DELETE FROM note_revisions WHERE noteId = :noteId AND id NOT IN " +
            "(SELECT id FROM note_revisions WHERE noteId = :noteId ORDER BY createdAt DESC LIMIT :keep)"
    )
    suspend fun pruneOld(noteId: Long, keep: Int = 15)

    @Query("DELETE FROM note_revisions WHERE noteId = :noteId")
    suspend fun clearForNote(noteId: Long)
}

@Dao
interface NoteTemplateDao {

    @Query("SELECT * FROM note_templates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<NoteTemplateEntity>>

    @Query("SELECT * FROM note_templates ORDER BY createdAt DESC")
    suspend fun getAll(): List<NoteTemplateEntity>

    @Query("SELECT * FROM note_templates WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): NoteTemplateEntity?

    @Insert
    suspend fun insert(template: NoteTemplateEntity): Long

    @Query("DELETE FROM note_templates WHERE id = :id")
    suspend fun deleteById(id: Long)
}

/** Thông tin bìa tùy chỉnh cho từng sổ tay (màu bìa, chất liệu, nhãn gáy sách). */
@Entity(tableName = "notebooks")
data class NotebookEntity(
    @PrimaryKey
    val name: String,
    val coverColor: Int = 0,
    val coverStyle: String = "LEATHER",
    val spineLabel: String = "",
)

@Dao
interface NotebookDao {

    @Query("SELECT * FROM notebooks ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<NotebookEntity>

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun upsert(notebook: NotebookEntity)

    @Query("DELETE FROM notebooks WHERE name = :name")
    suspend fun deleteByName(name: String)
}
