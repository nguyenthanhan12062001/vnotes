package com.an.notes.core.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notes",
    indices = [
        Index("updatedAt"),
        Index("trashed"),
        Index("archived"),
        Index("pinned"),
    ],
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String = "",
    /** Văn bản thuần, hoặc ciphertext (dạng `v1:iv:ct`) khi [locked] = true. */
    val body: String = "",
    val type: String = TYPE_TEXT,
    /** JSON của List<ChecklistItem>; luôn là "[]" khi [locked] = true. */
    val checklist: String = "[]",
    /**
     * Khoá tìm kiếm đã chuẩn hoá (chữ thường, không dấu) của tiêu đề + nội dung.
     *
     * Với ghi chú đang khoá, khoá này chỉ chứa tiêu đề vì `body` là ciphertext.
     * Xem [com.an.notes.core.common.text.SearchKey].
     */
    val searchKey: String = "",
    val color: Int = 0,
    val pinned: Boolean = false,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val trashed: Boolean = false,
    val trashedAt: Long? = null,
    val locked: Boolean = false,
    val reminderAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isChecklist: Boolean get() = type == TYPE_CHECKLIST

    companion object {
        const val TYPE_TEXT = "text"
        const val TYPE_CHECKLIST = "checklist"
        const val EMPTY_LIST = "[]"
    }
}

/** Hàng tối giản dùng để dựng lại `searchKey` (ví dụ trong migration). */
data class SearchKeyRow(
    val id: Long,
    val title: String,
    val body: String,
    val locked: Boolean,
)
