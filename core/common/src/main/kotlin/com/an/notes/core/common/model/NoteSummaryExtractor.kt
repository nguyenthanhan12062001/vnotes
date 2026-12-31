package com.an.notes.core.common.model

import com.an.notes.core.common.rich.RichDocumentCodec

/**
 * Tóm tắt nhẹ được tính toán 1 lần duy nhất khi lưu ghi chú vào Room DB (schema v6).
 *
 * Giúp cuộn lưới/danh sách, Kanban, Timeline, Bento Dashboard và thống kê Settings
 * không phải parse lại JSON (`body`, `checklist`, `attachmentsJson`, `tablesJson`).
 */
data class NoteSummary(
    val previewText: String = "",
    val firstAttachmentPath: String = "",
    val attachmentCount: Int = 0,
    val audioCount: Int = 0,
    val tableCount: Int = 0,
    val checklistDone: Int = 0,
    val checklistTotal: Int = 0,
    val wordCount: Int = 0,
)

object NoteSummaryExtractor {

    const val MAX_PREVIEW_CHARS = 240
    private val WHITESPACE = Regex("\\s+")

    fun extract(
        title: String,
        body: String,
        isChecklist: Boolean,
        checklistJson: String,
        attachmentsJson: String,
        tablesJson: String,
        locked: Boolean,
    ): NoteSummary {
        val titleWords = countWords(title)
        if (locked) {
            // Tuyệt đối không giải mã/đưa ciphertext của ghi chú khoá vào các cột tóm tắt.
            return NoteSummary(wordCount = titleWords)
        }

        val attachments = if (attachmentsJson.length > 2) {
            AppJson.decodeAttachments(attachmentsJson)
        } else {
            emptyList()
        }
        var firstVisualPath = ""
        var nonAudioCount = 0
        var audioCount = 0
        for (att in attachments) {
            if (att.type == AttachmentType.AUDIO) {
                audioCount++
            } else {
                nonAudioCount++
                if (firstVisualPath.isEmpty() &&
                    (att.type == AttachmentType.IMAGE || att.type == AttachmentType.DRAWING) &&
                    att.path.isNotBlank()
                ) {
                    firstVisualPath = att.path
                }
            }
        }

        val tableCount = if (tablesJson.length > 2) {
            AppJson.decodeTables(tablesJson).size
        } else {
            0
        }

        var done = 0
        var total = 0
        var contentWords = 0
        val preview: String

        if (isChecklist) {
            val items = if (checklistJson.length > 2) AppJson.decodeChecklist(checklistJson) else emptyList()
            total = items.size
            val previewBuilder = StringBuilder()
            for (item in items) {
                if (item.done) done++
                contentWords += countWords(item.text)
                if (previewBuilder.length < MAX_PREVIEW_CHARS && item.text.isNotBlank()) {
                    if (previewBuilder.isNotEmpty()) previewBuilder.append(" • ")
                    previewBuilder.append(item.text.trim())
                }
            }
            preview = previewBuilder.toString().take(MAX_PREVIEW_CHARS)
        } else {
            val plain = if (body.isNotEmpty()) RichDocumentCodec.extractPlainText(body) else ""
            contentWords = countWords(plain)
            preview = buildPreview(plain)
            if (checklistJson.length > 2) {
                val items = AppJson.decodeChecklist(checklistJson)
                total = items.size
                done = items.count { it.done }
            }
        }

        return NoteSummary(
            previewText = preview,
            firstAttachmentPath = firstVisualPath,
            attachmentCount = nonAudioCount,
            audioCount = audioCount,
            tableCount = tableCount,
            checklistDone = done,
            checklistTotal = total,
            wordCount = titleWords + contentWords,
        )
    }

    fun countWords(text: String): Int {
        val len = text.length
        if (len == 0) return 0
        var count = 0
        var inWord = false
        for (i in 0 until len) {
            val ws = text[i].isWhitespace()
            if (!ws && !inWord) {
                count++
                inWord = true
            } else if (ws) {
                inWord = false
            }
        }
        return count
    }

    fun buildPreview(plainText: String): String {
        if (plainText.isBlank()) return ""
        val sample = if (plainText.length > MAX_PREVIEW_CHARS * 2) {
            plainText.substring(0, MAX_PREVIEW_CHARS * 2)
        } else {
            plainText
        }
        return WHITESPACE.replace(sample.trim(), " ").take(MAX_PREVIEW_CHARS)
    }
}
