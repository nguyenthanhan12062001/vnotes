package com.an.notes.core.common.text

import com.an.notes.core.common.rich.RichDocumentCodec

/** Khối nội dung Markdown sau khi phân tách để render linh hoạt (giữ nguyên mã nguồn gốc khi cần). */
sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class FencedCode(val language: String, val code: String) : MarkdownBlock
    data class Quote(val lines: List<String>) : MarkdownBlock
    data class TaskItem(val lineIndex: Int, val checked: Boolean, val text: String) : MarkdownBlock
    data class BulletItem(val text: String) : MarkdownBlock
    data class NumberedItem(val number: Int, val text: String) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data object Divider : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
}

/**
 * Nhận diện cú pháp / file Markdown (`.md`) thuần JVM.
 * Không tự ý biến đổi dữ liệu gốc của người dùng nếu họ chọn giữ chế độ Mã nguồn (`.md`),
 * đồng thời hỗ trợ chuyển đổi 2 chiều sang bản hiển thị (Render) và Rich Text.
 */
object MarkdownDetector {

    private val HEADING_RX = Regex("^(#{1,6})\\s+(.+)$")
    private val FENCE_OPEN_RX = Regex("^```([A-Za-z0-9_+#.-]*)\\s*$")
    private val TASK_RX = Regex("^[-*]\\s+\\[([ xX])\\]\\s+(.*)$")
    private val BULLET_RX = Regex("^[-*+]\\s+(.+)$")
    private val NUMBERED_RX = Regex("^(\\d+)\\.\\s+(.+)$")
    private val TABLE_SEP_RX = Regex("^\\s*\\|?(?:\\s*:?-{2,}:?\\s*\\|)+\\s*:?-{2,}:?\\s*\\|?\\s*$")
    private val INLINE_MD_RX = Regex("(\\*\\*[^*\\n]+\\*\\*|~~[^~\\n]+~~|`[^`\\n]+`|\\[[^\\]\\n]+\\]\\([^)\\n]+\\))")

    /** Trả về điểm tin cậy (>= 2 là rất có khả năng là mã Markdown `.md`). */
    fun score(raw: String): Int {
        if (raw.isBlank() || RichDocumentCodec.isEncoded(raw)) return 0
        var points = 0
        var fenceCount = 0
        var tablePipes = 0
        val lines = raw.lineSequence().take(120).toList()
        for (line in lines) {
            val t = line.trimEnd()
            if (FENCE_OPEN_RX.matches(t.trim())) {
                fenceCount++
                continue
            }
            if (HEADING_RX.matches(t)) points += 2
            else if (TASK_RX.matches(t.trimStart())) points += 2
            else if (t.startsWith("> ")) points += 1
            else if (t.trim() == "---" || t.trim() == "***") points += 1
            else if (BULLET_RX.matches(t.trimStart()) || NUMBERED_RX.matches(t.trimStart())) points += 1
            if (t.contains('|') && t.count { it == '|' } >= 2) tablePipes++
            if (TABLE_SEP_RX.matches(t)) points += 3
        }
        if (fenceCount >= 2) points += 4
        if (tablePipes >= 2) points += 1
        if (INLINE_MD_RX.containsMatchIn(raw)) points += 2
        return points
    }

    fun looksLikeMarkdown(raw: String): Boolean = score(raw) >= 2

    /** Rút gọn tên file `.md` (hoặc lấy tiêu đề H1 đầu tiên) để đặt tiêu đề ghi chú khi nhập file. */
    fun suggestTitleFromMarkdown(fileName: String?, content: String): String {
        val fromFile = fileName.orEmpty()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .removeSuffix(".markdown")
            .removeSuffix(".md")
            .trim()
        if (fromFile.isNotEmpty()) return Sanitizer.title(fromFile)
        val firstHeading = content.lineSequence()
            .mapNotNull { HEADING_RX.matchEntire(it.trim())?.groupValues?.getOrNull(2)?.trim() }
            .firstOrNull { it.isNotEmpty() }
        return Sanitizer.title(firstHeading.orEmpty())
    }

    /** Đảo trạng thái checkbox `- [ ]` / `- [x]` ở đúng dòng [lineIndex] trong mã nguồn Markdown. */
    fun toggleTaskAtLine(raw: String, lineIndex: Int): String {
        val lines = raw.split('\n').toMutableList()
        if (lineIndex !in lines.indices) return raw
        val line = lines[lineIndex]
        val m = TASK_RX.matchEntire(line.trimStart()) ?: return raw
        val indent = line.takeWhile { it == ' ' || it == '\t' }
        val nextMark = if (m.groupValues[1].equals("x", ignoreCase = true)) " " else "x"
        lines[lineIndex] = "$indent- [$nextMark] ${m.groupValues[2]}"
        return lines.joinToString("\n")
    }

    /** Phân tách chuỗi Markdown thành danh sách khối để render đẹp mắt trong chế độ Xem/Đọc. */
    fun parseBlocks(raw: String): List<MarkdownBlock> {
        if (raw.isEmpty()) return emptyList()
        val lines = raw.split('\n')
        val out = ArrayList<MarkdownBlock>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            val fence = FENCE_OPEN_RX.matchEntire(trimmed)
            if (fence != null) {
                val lang = fence.groupValues[1]
                val buf = StringBuilder()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    if (buf.isNotEmpty()) buf.append('\n')
                    buf.append(lines[i])
                    i++
                }
                if (i < lines.size) i++
                out.add(MarkdownBlock.FencedCode(lang, buf.toString()))
                continue
            }

            if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
                out.add(MarkdownBlock.Divider)
                i++
                continue
            }

            val heading = HEADING_RX.matchEntire(trimmed)
            if (heading != null) {
                out.add(MarkdownBlock.Heading(heading.groupValues[1].length.coerceIn(1, 6), heading.groupValues[2]))
                i++
                continue
            }

            // Bảng Markdown: header | sep | rows
            if (i + 1 < lines.size && line.contains('|') && TABLE_SEP_RX.matches(lines[i + 1])) {
                val headers = splitTableRow(line)
                i += 2
                val rows = ArrayList<List<String>>()
                while (i < lines.size && lines[i].contains('|') && lines[i].isNotBlank()) {
                    rows.add(splitTableRow(lines[i]))
                    i++
                }
                out.add(MarkdownBlock.Table(headers, rows))
                continue
            }

            if (trimmed.startsWith(">")) {
                val qLines = ArrayList<String>()
                while (i < lines.size && lines[i].trimStart().startsWith(">")) {
                    qLines.add(lines[i].trimStart().removePrefix(">").trimStart())
                    i++
                }
                out.add(MarkdownBlock.Quote(qLines))
                continue
            }

            val task = TASK_RX.matchEntire(line.trimStart())
            if (task != null) {
                out.add(
                    MarkdownBlock.TaskItem(
                        lineIndex = i,
                        checked = task.groupValues[1].equals("x", ignoreCase = true),
                        text = task.groupValues[2],
                    ),
                )
                i++
                continue
            }

            val bullet = BULLET_RX.matchEntire(line.trimStart())
            if (bullet != null) {
                out.add(MarkdownBlock.BulletItem(bullet.groupValues[1]))
                i++
                continue
            }

            val numbered = NUMBERED_RX.matchEntire(line.trimStart())
            if (numbered != null) {
                out.add(MarkdownBlock.NumberedItem(numbered.groupValues[1].toIntOrNull() ?: 1, numbered.groupValues[2]))
                i++
                continue
            }

            if (trimmed.isEmpty()) {
                i++
                continue
            }

            val para = StringBuilder(line)
            i++
            while (i < lines.size) {
                val nxt = lines[i]
                val nxtTrim = nxt.trim()
                if (nxtTrim.isEmpty() ||
                    FENCE_OPEN_RX.matches(nxtTrim) ||
                    HEADING_RX.matches(nxtTrim) ||
                    nxtTrim.startsWith(">") ||
                    TASK_RX.matches(nxt.trimStart()) ||
                    BULLET_RX.matches(nxt.trimStart()) ||
                    NUMBERED_RX.matches(nxt.trimStart()) ||
                    nxtTrim == "---" || nxtTrim == "***"
                ) {
                    break
                }
                para.append('\n').append(nxt)
                i++
            }
            out.add(MarkdownBlock.Paragraph(para.toString()))
        }
        return out
    }

    private fun splitTableRow(line: String): List<String> =
        line.trim()
            .removePrefix("|")
            .removeSuffix("|")
            .split('|')
            .map { it.trim() }
}
