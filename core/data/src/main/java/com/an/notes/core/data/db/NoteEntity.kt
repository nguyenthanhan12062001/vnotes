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
