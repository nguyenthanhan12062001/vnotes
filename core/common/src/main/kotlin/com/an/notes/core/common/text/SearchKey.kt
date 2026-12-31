package com.an.notes.core.common.text

import java.text.Normalizer
import java.util.Locale

/**
 * Chuẩn hoá văn bản thành "khoá tìm kiếm" không dấu.
 *
 * Mục đích: người dùng gõ "ghi chu" phải tìm ra "Ghi chú", và "Ghi chú" phải tìm
 * ra "ghi chu". Cách làm là chuẩn hoá cả khoá của ghi chú (lưu trong cột
 * `searchKey`) và chuỗi truy vấn về cùng một dạng.
 *
 * Thuần JVM (không dùng API Android) nên test chạy bằng JUnit thường.
 */
object SearchKey {

    /** Giới hạn độ dài khoá để một ghi chú không thể tạo chuỗi tìm kiếm khổng lồ. */
    const val MAX_LENGTH = 8_192

    /** Dấu tổ hợp (combining marks) sinh ra sau khi phân rã NFD. */
    private val COMBINING_MARKS = Regex("\\p{Mn}+")

    private val WHITESPACE = Regex("\\s+")

    /**
     * Trả về dạng chuẩn: chữ thường, không dấu, gộp khoảng trắng, cắt độ dài.
     *
     * `đ`/`Đ` không bị phân rã bởi NFD nên phải thay thủ công.
     */
    fun normalize(text: String): String {
        if (text.isEmpty()) return ""
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val withoutMarks = COMBINING_MARKS.replace(decomposed, "")
        val lowered = withoutMarks.lowercase(Locale.ROOT)
        val replaced = lowered.replace('đ', 'd')
        return WHITESPACE.replace(replaced, " ").trim().take(MAX_LENGTH)
    }

    /**
     * Khoá tìm kiếm của một ghi chú.
     *
     * Với ghi chú đang khoá, `body` là ciphertext nên chỉ dùng tiêu đề — không
     * bao giờ đưa ciphertext vào chỉ mục tìm kiếm.
     */
    fun forNote(title: String, body: String, locked: Boolean): String =
        forNote(title, body, locked, checklistJson = "[]", tablesJson = "[]", notebook = "")

    fun forNote(
        title: String,
        body: String,
        locked: Boolean,
        checklistJson: String = "[]",
        tablesJson: String = "[]",
        notebook: String = "",
        attachmentLabels: List<String> = emptyList(),
        tags: List<String> = emptyList(),
    ): String {
        val tagPart = tags.joinToString(" ")
        if (locked) {
            return normalize("$title $notebook $tagPart")
        }
        val plain = com.an.notes.core.common.rich.RichDocumentCodec.extractPlainText(body)
        val checklistText = if (checklistJson.length > 2) {
            com.an.notes.core.common.model.AppJson.decodeChecklist(checklistJson)
                .joinToString(" ") { it.text }
        } else {
            ""
        }
        val tablesText = if (tablesJson.length > 2) {
            com.an.notes.core.common.model.AppJson.decodeTables(tablesJson)
                .flatMap { it.rows }
                .flatten()
                .filter { it.isNotBlank() }
                .joinToString(" ")
        } else {
            ""
        }
        val labelPart = attachmentLabels.filter { it.isNotBlank() }.joinToString(" ")
        return normalize("$title $notebook $tagPart $plain $checklistText $tablesText $labelPart")
    }

    fun matches(noteKey: String, normalizedNeedle: String): Boolean =
        normalizedNeedle.isEmpty() || noteKey.contains(normalizedNeedle)
}
