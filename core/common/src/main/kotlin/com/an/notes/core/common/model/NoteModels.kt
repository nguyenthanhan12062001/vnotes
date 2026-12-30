package com.an.notes.core.common.model

import kotlinx.serialization.Serializable

@Serializable
data class ChecklistItem(
    val id: String,
    val text: String,
    val done: Boolean = false,
)

/** Nội dung được mã hoá của một ghi chú bị khoá. */
@Serializable
data class SecretContent(
    val body: String = "",
    val checklist: List<ChecklistItem> = emptyList(),
)

/**
 * Một ghi chú trong file backup.
 *
 * Lưu ý: đây là DTO của định dạng trao đổi dữ liệu, tách khỏi entity Room để
 * thay đổi schema database không phá vỡ file backup của người dùng.
 */
@Serializable
data class ExportBackupNote(
    val title: String = "",
    val body: String = "",
    val type: String = "text",
    val checklist: List<ChecklistItem> = emptyList(),
    val color: Int = 0,
    val pinned: Boolean = false,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val tags: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

@Serializable
data class ExportPayload(
    val version: Int = PAYLOAD_VERSION,
    val exportedAt: Long = 0L,
    val app: String = APP_ID,
    val notes: List<ExportBackupNote> = emptyList(),
) {
    companion object {
        const val PAYLOAD_VERSION = 1

        /** Định danh app ghi vào file; đổi tên app thì phải chấp nhận cả giá trị cũ. */
        const val APP_ID = "com.an.notes"

        /** Giới hạn cứng cho file import để chống payload khổng lồ (DoS). */
        const val MAX_IMPORT_BYTES = 5 * 1024 * 1024
        const val MAX_IMPORT_NOTES = 5_000
    }
}
