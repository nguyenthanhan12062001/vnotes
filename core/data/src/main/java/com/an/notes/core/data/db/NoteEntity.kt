package com.an.notes.core.data.db

import androidx.room.ColumnInfo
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
    /** Bản xem trước văn bản thuần (tối đa 240 ký tự) tính sẵn khi lưu — rỗng khi [locked] = true. */
    @ColumnInfo(defaultValue = "") val previewText: String = "",
    /** Đường dẫn ảnh/bản vẽ đầu tiên để render NoteCard ngay không cần parse attachmentsJson. */
    @ColumnInfo(defaultValue = "") val firstAttachmentPath: String = "",
    /** Số lượng tệp đính kèm không phải âm thanh. */
    @ColumnInfo(defaultValue = "0") val attachmentCount: Int = 0,
    /** Số lượng bản ghi âm. */
    @ColumnInfo(defaultValue = "0") val audioCount: Int = 0,
    /** Số lượng bảng kẻ ô. */
    @ColumnInfo(defaultValue = "0") val tableCount: Int = 0,
    /** Số mục checklist đã hoàn thành. */
    @ColumnInfo(defaultValue = "0") val checklistDone: Int = 0,
    /** Tổng số mục checklist. */
    @ColumnInfo(defaultValue = "0") val checklistTotal: Int = 0,
    /** Tổng số từ (chỉ đếm tiêu đề khi [locked] = true). */
    @ColumnInfo(defaultValue = "0") val wordCount: Int = 0,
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

/** Kết quả tổng hợp SQL trực tiếp cho Settings Insights (0 lần parse JSON). */
data class NoteInsightsAggregate(
    val totalNotes: Int = 0,
    val totalWords: Int = 0,
    val checklistDone: Int = 0,
    val checklistTotal: Int = 0,
)

/** Dấu thời gian gọn nhẹ để tính chuỗi ngày viết (streak) không đọc cột body/JSON. */
data class NoteTimestampRow(
    val createdAt: Long,
    val updatedAt: Long,
)
