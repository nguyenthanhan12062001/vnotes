package com.an.notes.core.common.rich

/** Một mục tiêu đề (H1–H3) dùng cho mục lục tự động. */
data class HeadingEntry(
    val paragraphIndex: Int,
    val level: Int,
    val text: String,
    val charOffset: Int,
)

/** Một tham chiếu ngược (backlink) từ ghi chú khác trỏ tới ghi chú hiện tại. */
data class NoteLinkCandidate(
    val id: Long,
    val title: String,
    val body: String,
    val locked: Boolean,
    val trashed: Boolean = false,
)

/** Tiện ích thuần Kotlin cho liên kết `[[Ghi chú]]`, backlink và mục lục tự động H1–H3. */
object NoteLinksHelper {

    private val WIKI_LINK_REGEX = Regex("\\[\\[([^\\[\\]\\n]{1,100})\\]\\]")

    /** Trích xuất danh sách tiêu đề liên kết `[[...]]` duy nhất (giữ thứ tự xuất hiện). */
    fun extractWikiLinks(text: String): List<String> {
        if (!text.contains("[[")) return emptyList()
        val seen = LinkedHashSet<String>()
        WIKI_LINK_REGEX.findAll(text).forEach { match ->
            val target = match.groupValues[1].trim()
            if (target.isNotEmpty()) seen.add(target)
        }
        return seen.toList()
    }

    /** Dựng mục lục tự động từ các đoạn H1, H2, H3 trong [doc]. */
    fun extractHeadings(doc: RichDocument): List<HeadingEntry> {
        if (doc.text.isEmpty() || doc.paragraphs.isEmpty()) return emptyList()
        val out = ArrayList<HeadingEntry>()
        var pIdx = 0
        var offset = 0
        while (offset <= doc.text.length) {
            val nl = doc.text.indexOf('\n', offset)
            val end = if (nl < 0) doc.text.length else nl
            val pStyle = doc.paragraphStyleAt(pIdx)
            val level = when (pStyle.blockType) {
                RichBlockType.H1 -> 1
                RichBlockType.H2 -> 2
                RichBlockType.H3 -> 3
                else -> 0
            }
            if (level > 0) {
                val headingText = doc.text.substring(offset, end).trim()
                if (headingText.isNotEmpty()) {
                    out.add(HeadingEntry(pIdx, level, headingText, offset))
                }
            }
            if (nl < 0) break
            offset = nl + 1
            pIdx++
        }
        return out
    }

    /**
     * Tìm các ghi chú khác (không khoá, không ở thùng rác) có chứa `[[currentTitle]]`
     * (so khớp không phân biệt hoa thường).
     */
    fun findBacklinks(
        currentId: Long,
        currentTitle: String,
        candidates: List<NoteLinkCandidate>,
    ): List<NoteLinkCandidate> {
        val needle = currentTitle.trim()
        if (needle.isEmpty()) return emptyList()
        return candidates.filter { cand ->
            cand.id != currentId &&
                !cand.locked &&
                !cand.trashed &&
                extractWikiLinks(RichDocumentCodec.extractPlainText(cand.body))
                    .any { it.equals(needle, ignoreCase = true) }
        }
    }

    /** Tìm khoảng vị trí khớp của từ khóa tìm kiếm (bỏ qua dấu tiếng Việt) để highlight. */
    fun findAccentInsensitiveRanges(text: String, query: String): List<IntRange> {
        val cleanQuery = query.trim()
        if (text.isEmpty() || cleanQuery.isEmpty()) return emptyList()
        val normQuery = com.an.notes.core.common.text.SearchKey.normalize(cleanQuery)
        if (normQuery.isEmpty()) return emptyList()
        // Xây bản đồ ánh xạ vị trí ký tự chuẩn hoá về chỉ số chuỗi gốc.
        val normChars = StringBuilder(text.length)
        val mapToOrig = ArrayList<Int>(text.length)
        for (i in text.indices) {
            val ch = text[i]
            val n = com.an.notes.core.common.text.SearchKey.normalize(ch.toString())
            if (n.isNotEmpty()) {
                for (nc in n) {
                    normChars.append(nc)
                    mapToOrig.add(i)
                }
            } else if (ch.isWhitespace()) {
                if (normChars.isNotEmpty() && normChars.last() != ' ') {
                    normChars.append(' ')
                    mapToOrig.add(i)
                }
            }
        }
        val haystack = normChars.toString()
        val ranges = ArrayList<IntRange>()
        var idx = 0
        while (idx <= haystack.length - normQuery.length) {
            val found = haystack.indexOf(normQuery, idx)
            if (found < 0) break
            val origStart = mapToOrig[found]
            val origEnd = mapToOrig[(found + normQuery.length - 1).coerceAtMost(mapToOrig.lastIndex)]
            ranges.add(origStart..origEnd)
            idx = found + normQuery.length
        }
        return ranges
    }
}
