package com.an.notes.core.common.text

/**
 * Các hành động định dạng văn bản Markdown áp lên nội dung ghi chú.
 * Mọi hành động đều là hàm thuần (không phụ thuộc Android) để unit test được.
 */
enum class FormatAction {
    H1, H2, H3,
    BOLD, ITALIC, STRIKE, CODE,
    QUOTE, BULLET, NUMBERED, CHECKBOX, DIVIDER,
}

/** Kết quả một lần định dạng: nội dung mới + vùng chọn mới (đã clamp). */
data class EditResult(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int,
)

/**
 * Chèn/bỏ định dạng Markdown tại vùng chọn.
 *
 * Nguyên tắc an toàn:
 * - Không ném ngoại lệ với bất kỳ input nào: selection luôn được clamp về
 *   [0, text.length] và tự đảo nếu start > end (tránh IndexOutOfBounds khi
 *   người dùng xoá nội dung giữa hai lần render).
 * - Kết quả luôn bị cắt theo [Sanitizer.MAX_BODY] và vùng chọn được clamp lại,
 *   nên không thể dùng toolbar để vượt giới hạn lưu trữ.
 * - Không sinh HTML, không tạo link, không gọi Intent: chỉ biến đổi chuỗi.
 */
object MarkdownEditing {

    private val HEADING_PREFIX = Regex("^#{1,6}\\s+")
    private val NUMBERED_PREFIX = Regex("^\\d+\\.\\s+")
    private val LIST_MARKER = Regex("^(?:[-*]\\s+(?:\\[[ xX]\\]\\s+)?|\\d+\\.\\s+)")

    fun apply(text: String, selStart: Int, selEnd: Int, action: FormatAction): EditResult {
        val n = text.length
        val a = selStart.coerceIn(0, n)
        val b = selEnd.coerceIn(0, n)
        val start = minOf(a, b)
        val end = maxOf(a, b)

        val result = when (action) {
            FormatAction.BOLD -> inline(text, start, end, "**")
            FormatAction.ITALIC -> inline(text, start, end, "*")
            FormatAction.STRIKE -> inline(text, start, end, "~~")
            FormatAction.CODE -> inline(text, start, end, "`")
            FormatAction.H1 -> block(text, start, end, "# ")
            FormatAction.H2 -> block(text, start, end, "## ")
            FormatAction.H3 -> block(text, start, end, "### ")
            FormatAction.QUOTE -> block(text, start, end, "> ")
            FormatAction.BULLET -> block(text, start, end, "- ")
            FormatAction.CHECKBOX -> block(text, start, end, "- [ ] ")
            FormatAction.NUMBERED -> numbered(text, start, end)
            FormatAction.DIVIDER -> divider(text, start)
        }
        return clamp(result)
    }

    /** Bọc/bỏ bọc vùng chọn bằng marker inline. */
    private fun inline(text: String, start: Int, end: Int, marker: String): EditResult {
        val m = marker.length

        // Đã được bọc sẵn -> bỏ marker. Chỉ xét khi có vùng chọn thật để
        // tránh xoá nhầm ký tự của người dùng ở con trỏ rỗng.
        val alreadyWrapped = start != end &&
            start >= m && end + m <= text.length &&
            text.regionMatches(start - m, marker, 0, m) &&
            text.regionMatches(end, marker, 0, m)

        if (alreadyWrapped) {
            val newText = text.removeRange(end, end + m).removeRange(start - m, start)
            return EditResult(newText, start - m, end - m)
        }

        val selected = text.substring(start, end)
        val newText = text.substring(0, start) + marker + selected + marker + text.substring(end)
        val caret = start + m
        return EditResult(newText, caret, caret + selected.length)
    }

    /** Biên của các dòng giao với vùng chọn. */
    private fun lineBounds(text: String, start: Int, end: Int): Pair<Int, Int> {
        val lineStart = if (start <= 0) {
            0
        } else {
            val nl = text.lastIndexOf('\n', start - 1)
            if (nl < 0) 0 else nl + 1
        }
        val probe = if (end > start && text[end - 1] == '\n') end - 1 else end
        val nl = if (probe >= text.length) -1 else text.indexOf('\n', probe)
        val lineEnd = if (nl < 0) text.length else nl
        return lineStart to maxOf(lineStart, lineEnd)
    }

    /** Thêm/bỏ tiền tố theo dòng (tiêu đề, trích dẫn, gạch đầu dòng, checkbox). */
    private fun block(text: String, start: Int, end: Int, prefix: String): EditResult {
        val (lineStart, lineEnd) = lineBounds(text, start, end)
        val lines = text.substring(lineStart, lineEnd).split("\n")
        val isHeading = prefix.startsWith("#")

        val allHave = lines.isNotEmpty() && lines.all { line ->
            line.trim().isEmpty() || line.startsWith(prefix)
        }

        val updated = lines.map { line ->
            when {
                line.trim().isEmpty() -> line
                allHave -> line.removePrefix(prefix)
                isHeading -> prefix + line.replace(HEADING_PREFIX, "")
                prefix == "- [ ] " -> prefix + line.replace(LIST_MARKER, "")
                line.startsWith(prefix) -> line
                else -> prefix + line
            }
        }

        val segment = updated.joinToString("\n")
        val newText = text.substring(0, lineStart) + segment + text.substring(lineEnd)
        return EditResult(newText, lineStart, lineStart + segment.length)
    }

    /** Danh sách số: đánh số lại 1..n, bấm lần nữa thì bỏ số. */
    private fun numbered(text: String, start: Int, end: Int): EditResult {
        val (lineStart, lineEnd) = lineBounds(text, start, end)
        val lines = text.substring(lineStart, lineEnd).split("\n")
        val contentLines = lines.filter { it.trim().isNotEmpty() }
        val allNumbered = contentLines.isNotEmpty() &&
            contentLines.all { NUMBERED_PREFIX.containsMatchIn(it) }

        var counter = 1
        val updated = lines.map { line ->
            when {
                line.trim().isEmpty() -> line
                allNumbered -> line.replace(NUMBERED_PREFIX, "")
                else -> "${counter++}. " + line.replace(NUMBERED_PREFIX, "")
            }
        }

        val segment = updated.joinToString("\n")
        val newText = text.substring(0, lineStart) + segment + text.substring(lineEnd)
        return EditResult(newText, lineStart, lineStart + segment.length)
    }

    private fun divider(text: String, start: Int): EditResult {
        val insert = if (start == 0 || text[start - 1] == '\n') "---\n" else "\n---\n"
        val newText = text.substring(0, start) + insert + text.substring(start)
        val caret = start + insert.length
        return EditResult(newText, caret, caret)
    }

    private fun clamp(result: EditResult): EditResult {
        val text = if (result.text.length > Sanitizer.MAX_BODY) {
            result.text.substring(0, Sanitizer.MAX_BODY)
        } else {
            result.text
        }
        val s = result.selectionStart.coerceIn(0, text.length)
        val e = result.selectionEnd.coerceIn(s, text.length)
        return EditResult(text, s, e)
    }
}
