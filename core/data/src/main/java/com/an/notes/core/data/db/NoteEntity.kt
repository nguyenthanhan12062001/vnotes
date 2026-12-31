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
    /** Văn bản thuần, RichDocument (`vnotes-rich:1:...`), hoặc ciphertext khi [locked] = true. */
    val body: String = "",
    val type: String = TYPE_TEXT,
    /** JSON của List<ChecklistItem>; luôn là "[]" khi [locked] = true. */
    val checklist: String = "[]",
    /** Khoá tìm kiếm đã chuẩn hoá (chữ thường, không dấu) của tiêu đề + nội dung. */
    val searchKey: String = "",
    val color: Int = 0,
    /** Tên enum NoteFont (rỗng = dùng phông mặc định của app). */
    val fontKey: String = "",
    /** Tên sổ tay / thư mục (rỗng = chưa xếp vào sổ tay). */
    val notebook: String = "",
    /** JSON của List<NoteAttachment> (ảnh, bản vẽ tay, ghi âm .m4a). */
    val attachmentsJson: String = EMPTY_LIST,
    /** JSON của List<NoteTable> (bảng kẻ ô tương tác thật). */
    val tablesJson: String = EMPTY_LIST,
    /** Chu kỳ lặp nhắc hẹn (NONE / DAILY / WEEKLY / MONTHLY). */
    val reminderRepeat: String = "NONE",
    /** Màu dải bookmark (0 = mặc định, 1..6 = màu ruy băng). */
    val bookmarkColor: Int = 0,
    /** Kiểu băng dính washi tape trang trí (0 = không có, 1..6). */
    val washiTape: Int = 0,
    /** Nhãn dán trang trí nhỏ (emoji/ký hiệu ngắn, rỗng = không có). */
    val sticker: String = "",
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
