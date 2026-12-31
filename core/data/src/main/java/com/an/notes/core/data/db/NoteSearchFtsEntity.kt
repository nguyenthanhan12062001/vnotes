package com.an.notes.core.data.db

import androidx.room.Entity
import androidx.room.Fts4

/**
 * Bảng ảo FTS4 đồng bộ tự động với bảng `notes` để tăng tốc tìm kiếm toàn văn
 * tiếng Việt không dấu từ O(N) xuống O(log N) trong SQLite (< 1 ms).
 */
@Entity(tableName = "notes_fts")
@Fts4(contentEntity = NoteEntity::class)
data class NoteSearchFtsEntity(
    val title: String,
    val searchKey: String,
    val notebook: String,
)
