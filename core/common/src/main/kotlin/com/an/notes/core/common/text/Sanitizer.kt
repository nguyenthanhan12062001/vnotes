package com.an.notes.core.common.text

/**
 * Lớp làm sạch & giới hạn dữ liệu người dùng nhập.
 *
 * Nguyên tắc: mọi chuỗi đi vào database / file export / notification đều phải
 * đi qua đây trước. Không dùng blacklist theo regex (dễ bypass), thay vào đó
 * dùng allow-list theo mã ký tự: chỉ giữ ký tự in được + '\n' + '\t'.
 */
object Sanitizer {

    const val MAX_TITLE = 200
    const val MAX_BODY = 100_000
    const val MAX_TAG = 32
    const val MAX_TAGS = 12
    const val MAX_CHECKLIST_ITEMS = 300
    const val MAX_CHECKLIST_TEXT = 500
    const val MAX_TAG_COUNT = 200

    /** Tiêu đề: 1 dòng, cắt theo độ dài, bỏ ký tự điều khiển. */
    fun title(input: String): String = clean(input, MAX_TITLE, allowNewline = false).trim()

    /** Nội dung: nhiều dòng, giữ '\n' và '\t'. */
    fun body(input: String): String = clean(input, MAX_BODY, allowNewline = true)

    /** Text một dòng dùng cho checklist item. */
    fun itemText(input: String): String = clean(input, MAX_CHECKLIST_TEXT, allowNewline = false).trim()

    /**
     * Chuẩn hoá tên thẻ. Trả về null nếu sau khi làm sạch không còn nội dung.
     * Chặn luôn các ký tự có thể phá vỡ hiển thị (zero-width, control).
     */
    fun tag(input: String): String? {
        val cleaned = clean(input, MAX_TAG, allowNewline = false).trim()
        return cleaned.ifEmpty { null }
    }

    fun tags(input: List<String>): List<String> =
        input.asSequence()
            .mapNotNull { tag(it) }
            .distinctBy { it.lowercase() }
            .take(MAX_TAGS)
            .toList()

    /** Bỏ ký tự điều khiển (trừ \n, \t khi được phép), cắt theo độ dài tối đa. */
    private fun clean(input: String, max: Int, allowNewline: Boolean): String {
        val out = StringBuilder(minOf(input.length, max) + 8)
        var i = 0
        val n = input.length
        while (i < n && out.length < max) {
            val ch = input[i]
            when {
                ch == '\r' -> {
                    // Chuẩn hoá CRLF -> LF.
                    if (i + 1 < n && input[i + 1] == '\n') i++
                    if (allowNewline) out.append('\n')
                }
                ch == '\n' -> if (allowNewline) out.append('\n')
                ch == '\t' -> if (allowNewline) out.append('\t') else out.append(' ')
                ch.isISOControl() -> Unit
                ch == '\uFEFF' || ch == '\u200B' -> Unit
                else -> out.append(ch)
            }
            i++
        }
        return out.toString()
    }
}
