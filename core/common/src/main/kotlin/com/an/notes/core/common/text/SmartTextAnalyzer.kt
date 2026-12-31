package com.an.notes.core.common.text

import com.an.notes.core.common.model.NoteTable
import com.an.notes.core.common.rich.NoteLinkCandidate
import com.an.notes.core.common.rich.RichDocumentCodec
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

data class SuggestedReminder(
    val triggerAtMillis: Long,
    val matchedPhrase: String,
    val hour: Int,
    val minute: Int,
)

sealed interface CursorAutocomplete {
    data class WikiLink(val query: String, val replaceStart: Int, val replaceEnd: Int) : CursorAutocomplete
    data class Tag(val query: String, val replaceStart: Int, val replaceEnd: Int) : CursorAutocomplete
}

data class RelatedNoteMatch(
    val id: Long,
    val title: String,
    val score: Int,
)

data class TableColumnStats(
    val numericCount: Int,
    val sum: Double,
    val average: Double,
)

enum class DiffLineKind { SAME, ADDED, REMOVED }

data class DiffLine(
    val kind: DiffLineKind,
    val text: String,
)

data class SmartSearchFilters(
    val textQuery: String,
    val requireImage: Boolean = false,
    val requireChecklist: Boolean = false,
    val requireAudio: Boolean = false,
    val requireTable: Boolean = false,
    val requireUndone: Boolean = false,
) {
    val hasStructuredFilters: Boolean
        get() = requireImage || requireChecklist || requireAudio || requireTable || requireUndone
}

/**
 * Bộ phân tích ngữ nghĩa & tiện ích thông minh thuần JVM (100% offline).
 * Hỗ trợ:
 * - Bóc tách nhắc hẹn tự nhiên (tiếng Việt & tiếng Anh).
 * - Gợi ý autocomplete `[[` và `#` ngay tại con trỏ.
 * - Gợi ý thẻ, ghi chú liên quan (BM25/TF overlap), đoạn trích khớp tìm kiếm.
 * - Tính tổng/trung bình cột số trong bảng.
 * - So sánh khác biệt từng dòng cho lịch sử phiên bản.
 */
object SmartTextAnalyzer {

    private val EXPLICIT_DATE_TIME_RX = Regex(
        "(?:(\\d{1,2})/(\\d{1,2})(?:/(\\d{2,4}))?)\\s*(?:lúc|at|@)?\\s*(\\d{1,2})(?:[:hH](\\d{2})?)?",
        RegexOption.IGNORE_CASE,
    )
    private val RELATIVE_DAY_TIME_RX = Regex(
        "(hôm nay|hom nay|tối nay|toi nay|chiều nay|chieu nay|sáng mai|sang mai|chiều mai|chieu mai|tối mai|toi mai|ngày mai|ngay mai|mai|today|tonight|tomorrow)" +
            "(?:\\s*(?:lúc|luc|at|vào|vao)?\\s*(\\d{1,2})(?:[:hH](\\d{2})|\\s*(am|pm)|[hH])?)?",
        RegexOption.IGNORE_CASE,
    )
    private val TIME_THEN_DAY_RX = Regex(
        "(\\d{1,2})(?:[:hH](\\d{2})|\\s*(am|pm)|[hH])\\s*(?:ngày\\s*)?(hôm nay|hom nay|ngày mai|ngay mai|mai|today|tomorrow)",
        RegexOption.IGNORE_CASE,
    )

    private val KEYWORD_TAG_CLUSTERS: List<Pair<String, List<String>>> = listOf(
        "công-việc" to listOf("hop", "meeting", "bao cao", "report", "deadline", "du an", "project", "client", "khach hang", "sprint"),
        "tài-chính" to listOf("chi tieu", "ngan sach", "budget", "tien", "hoa don", "thanh toan", "salary", "luong", "450k", "vnd"),
        "học-tập" to listOf("hoc", "study", "bai tap", "on thi", "sach", "course", "kotlin", "compose", "ghi chu bai"),
        "ý-tưởng" to listOf("y tuong", "idea", "brainstorm", "concept", "de xuat"),
        "mua-sắm" to listOf("mua", "di cho", "sieu thi", "shopping", "groceries", "can mua"),
        "sức-khoẻ" to listOf("tap the duc", "gym", "chay bo", "kham benh", "thuoc", "workout", "nuoc"),
    )

    fun extractSuggestedReminder(
        text: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): SuggestedReminder? {
        if (text.isBlank()) return null

        // 1) Ngày/tháng tường minh: dd/MM HH:mm
        EXPLICIT_DATE_TIME_RX.find(text)?.let { m ->
            val day = m.groupValues[1].toIntOrNull() ?: return@let
            val month = m.groupValues[2].toIntOrNull() ?: return@let
            val rawYear = m.groupValues[3].toIntOrNull()
            val hour = m.groupValues[4].toIntOrNull()?.coerceIn(0, 23) ?: 9
            val minute = m.groupValues[5].toIntOrNull()?.coerceIn(0, 59) ?: 0
            if (day in 1..31 && month in 1..12) {
                val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
                val year = when {
                    rawYear == null -> cal.get(Calendar.YEAR)
                    rawYear < 100 -> 2000 + rawYear
                    else -> rawYear
                }
                cal.set(year, month - 1, day, hour, minute, 0)
                cal.set(Calendar.MILLISECOND, 0)
                if (rawYear == null && cal.timeInMillis <= nowMillis) {
                    cal.add(Calendar.YEAR, 1)
                }
                if (cal.timeInMillis > nowMillis) {
                    return SuggestedReminder(cal.timeInMillis, m.value.trim(), hour, minute)
                }
            }
        }

        // 2) "9h mai" / "14:30 tomorrow"
        TIME_THEN_DAY_RX.find(text)?.let { m ->
            val rawHour = m.groupValues[1].toIntOrNull() ?: return@let
            val minute = m.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val amPm = m.groupValues[3].lowercase(Locale.ROOT)
            val dayWord = m.groupValues[4].lowercase(Locale.ROOT)
            val hour = adjustAmPm(rawHour, amPm)
            val dayOffset = if (dayWord.contains("mai") || dayWord.contains("tomorrow")) 1 else 0
            val trigger = computeDayTimeMillis(nowMillis, dayOffset, hour, minute)
            if (trigger > nowMillis) {
                return SuggestedReminder(trigger, m.value.trim(), hour, minute)
            }
        }

        // 3) "mai 9h", "tối nay", "sáng mai 8:30"
        RELATIVE_DAY_TIME_RX.find(text)?.let { m ->
            val dayWord = m.groupValues[1].lowercase(Locale.ROOT)
            val explicitHour = m.groupValues[2].toIntOrNull()
            val explicitMin = m.groupValues[3].toIntOrNull()?.coerceIn(0, 59) ?: 0
            val amPm = m.groupValues[4].lowercase(Locale.ROOT)
            val dayOffset = if (dayWord.contains("mai") || dayWord.contains("tomorrow")) 1 else 0
            val defaultHour = when {
                dayWord.contains("tối") || dayWord.contains("toi") || dayWord.contains("tonight") -> 20
                dayWord.contains("chiều") || dayWord.contains("chieu") -> 14
                else -> 9
            }
            val hour = if (explicitHour != null) adjustAmPm(explicitHour, amPm) else defaultHour
            val trigger = computeDayTimeMillis(nowMillis, dayOffset, hour, explicitMin)
            if (trigger > nowMillis) {
                return SuggestedReminder(trigger, m.value.trim(), hour, explicitMin)
            }
        }

        return null
    }

    private fun adjustAmPm(rawHour: Int, amPm: String): Int = when {
        amPm == "pm" && rawHour in 1..11 -> rawHour + 12
        amPm == "am" && rawHour == 12 -> 0
        else -> rawHour.coerceIn(0, 23)
    }

    private fun computeDayTimeMillis(nowMillis: Long, dayOffset: Int, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /** Nhận diện cụm `[[...` hoặc `#...` ngay trước con trỏ để bật autocomplete tại chỗ. */
    fun detectCursorTrigger(text: String, cursorOffset: Int): CursorAutocomplete? {
        if (text.isEmpty() || cursorOffset <= 0) return null
        val safeCursor = cursorOffset.coerceIn(0, text.length)
        val windowStart = (safeCursor - 48).coerceAtLeast(0)
        val before = text.substring(windowStart, safeCursor)

        val wikiIdx = before.lastIndexOf("[[")
        if (wikiIdx >= 0) {
            val tail = before.substring(wikiIdx + 2)
            if (!tail.contains("]]") && !tail.contains('\n')) {
                return CursorAutocomplete.WikiLink(
                    query = tail,
                    replaceStart = windowStart + wikiIdx,
                    replaceEnd = safeCursor,
                )
            }
        }

        val hashIdx = before.lastIndexOf('#')
        if (hashIdx >= 0) {
            val prevChar = if (hashIdx > 0) before[hashIdx - 1] else if (windowStart == 0) ' ' else text[windowStart + hashIdx - 1]
            val tail = before.substring(hashIdx + 1)
            if ((prevChar.isWhitespace() || (windowStart == 0 && hashIdx == 0)) &&
                !tail.any { it.isWhitespace() } &&
                !tail.startsWith('#')
            ) {
                return CursorAutocomplete.Tag(
                    query = tail,
                    replaceStart = windowStart + hashIdx,
                    replaceEnd = safeCursor,
                )
            }
        }

        return null
    }

    /** Gợi ý tối đa [limit] thẻ phù hợp cho ghi chú từ thẻ sẵn có & bộ từ khoá ngữ nghĩa cục bộ. */
    fun suggestTags(
        title: String,
        bodyPlainText: String,
        existingNoteTags: List<String>,
        allKnownTags: List<String>,
        limit: Int = 4,
    ): List<String> {
        val normContent = SearchKey.normalize("$title $bodyPlainText")
        if (normContent.isBlank()) return emptyList()
        val already = existingNoteTags.map { it.lowercase(Locale.ROOT) }.toSet()
        val out = LinkedHashSet<String>()

        // 1) Khớp thẻ người dùng đã từng tạo nếu tên thẻ xuất hiện trong nội dung.
        for (tag in allKnownTags) {
            if (tag.lowercase(Locale.ROOT) in already) continue
            val normTag = SearchKey.normalize(tag).replace('-', ' ')
            if (normTag.length >= 2 && normContent.contains(normTag)) {
                out.add(tag)
                if (out.size >= limit) return out.toList()
            }
        }

        // 2) Khớp cụm từ khoá thông minh.
        for ((tagName, keywords) in KEYWORD_TAG_CLUSTERS) {
            if (tagName.lowercase(Locale.ROOT) in already) continue
            if (keywords.any { kw -> normContent.contains(kw) }) {
                out.add(tagName)
                if (out.size >= limit) return out.toList()
            }
        }
        return out.toList()
    }

    /** Tìm tối đa [limit] ghi chú liên quan theo mức trùng lặp từ khoá (bỏ qua ghi chú khoá/thùng rác). */
    fun findRelatedNotes(
        currentId: Long,
        currentTitle: String,
        currentPlainBody: String,
        candidates: List<NoteLinkCandidate>,
        limit: Int = 4,
    ): List<RelatedNoteMatch> {
        val sourceTokens = tokenize("$currentTitle $currentPlainBody")
        if (sourceTokens.isEmpty()) return emptyList()

        return candidates.asSequence()
            .filter { it.id != currentId && !it.locked && !it.trashed }
            .mapNotNull { cand ->
                val targetPlain = RichDocumentCodec.extractPlainText(cand.body)
                val targetTokens = tokenize("${cand.title} ${targetPlain.take(1_200)}")
                if (targetTokens.isEmpty()) return@mapNotNull null
                var overlap = 0
                for (t in sourceTokens) {
                    if (t in targetTokens) overlap++
                }
                if (overlap < 2) return@mapNotNull null
                RelatedNoteMatch(
                    id = cand.id,
                    title = cand.title.ifBlank { targetPlain.lineSequence().firstOrNull().orEmpty().take(36) },
                    score = overlap,
                )
            }
            .sortedByDescending { it.score }
            .take(limit)
            .toList()
    }

    private fun tokenize(raw: String): Set<String> =
        SearchKey.normalize(raw)
            .split(' ')
            .filter { it.length >= 3 }
            .toSet()

    /** Trích đoạn câu/dòng chứa từ khoá tìm kiếm (không dấu) để hiển thị ngữ cảnh trên card. */
    fun extractMatchSnippet(plainBody: String, query: String, maxChars: Int = 110): String? {
        val cleanQuery = query.trim()
        if (plainBody.isBlank() || cleanQuery.isBlank()) return null
        val normQuery = SearchKey.normalize(cleanQuery)
        if (normQuery.isEmpty()) return null
        for (line in plainBody.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            if (SearchKey.normalize(trimmed).contains(normQuery)) {
                return if (trimmed.length <= maxChars) trimmed else trimmed.take(maxChars - 1).trimEnd() + "…"
            }
        }
        return null
    }

    /** Phân tách bộ lọc thông minh trong ô tìm kiếm (`has:ảnh`, `has:việc`, `has:âm`, `has:bảng`, `chưa xong`). */
    fun parseSmartSearchQuery(rawQuery: String): SmartSearchFilters {
        if (rawQuery.isBlank()) return SmartSearchFilters(textQuery = "")
        var reqImage = false
        var reqChecklist = false
        var reqAudio = false
        var reqTable = false
        var reqUndone = false
        val remaining = ArrayList<String>()

        val rawTokens = rawQuery.trim().split(Regex("\\s+"))
        var idx = 0
        while (idx < rawTokens.size) {
            val rawToken = rawTokens[idx]
            val norm = SearchKey.normalize(rawToken)
            val nextNorm = if (idx + 1 < rawTokens.size) SearchKey.normalize(rawTokens[idx + 1]) else ""
            if (norm == "chua" && nextNorm == "xong") {
                reqChecklist = true
                reqUndone = true
                idx += 2
                continue
            }
            when (norm) {
                "has:image", "has:img", "has:anh", "has:photo", "has:hinh" -> reqImage = true
                "has:checklist", "has:task", "has:viec", "has:todo" -> reqChecklist = true
                "has:audio", "has:voice", "has:am", "has:ghiam" -> reqAudio = true
                "has:table", "has:bang" -> reqTable = true
                "is:undone", "undone", "chuaxong" -> {
                    reqChecklist = true
                    reqUndone = true
                }
                else -> remaining.add(rawToken)
            }
            idx++
        }
        return SmartSearchFilters(
            textQuery = remaining.joinToString(" "),
            requireImage = reqImage,
            requireChecklist = reqChecklist,
            requireAudio = reqAudio,
            requireTable = reqTable,
            requireUndone = reqUndone,
        )
    }

    /** Tính thống kê số (Sum / Avg / Count) cho từng cột của [table] (hỗ trợ `450k`, `1.5m`, `1,200`). */
    fun summarizeTableColumns(table: NoteTable): List<TableColumnStats> {
        val cols = table.columnCount
        if (cols <= 0) return emptyList()
        val startRow = if (table.hasHeader && table.rows.size > 1) 1 else 0
        return (0 until cols).map { colIdx ->
            var sum = 0.0
            var count = 0
            for (r in startRow until table.rows.size) {
                val cell = table.rows[r].getOrNull(colIdx).orEmpty()
                val parsed = parseNumericCell(cell)
                if (parsed != null) {
                    sum += parsed
                    count++
                }
            }
            TableColumnStats(
                numericCount = count,
                sum = sum,
                average = if (count > 0) sum / count else 0.0,
            )
        }
    }

    fun parseNumericCell(raw: String): Double? {
        var s = raw.trim().lowercase(Locale.ROOT)
        if (s.isEmpty()) return null
        var multiplier = 1.0
        when {
            s.endsWith("k") -> {
                multiplier = 1_000.0
                s = s.dropLast(1).trim()
            }
            s.endsWith("m") -> {
                multiplier = 1_000_000.0
                s = s.dropLast(1).trim()
            }
        }
        s = s.replace("đ", "").replace("vnd", "").replace("$", "").replace(" ", "")
        // Hỗ trợ cả "1,250" và "12.5"
        if (s.count { it == ',' } >= 1 && !s.contains('.')) {
            val parts = s.split(',')
            s = if (parts.size == 2 && parts[1].length <= 2) {
                parts[0] + "." + parts[1]
            } else {
                parts.joinToString("")
            }
        } else {
            s = s.replace(",", "")
        }
        return s.toDoubleOrNull()?.let { it * multiplier }
    }

    fun formatCompactNumber(value: Double): String {
        val rounded = kotlin.math.round(value)
        return if (abs(value - rounded) < 1e-6) {
            String.format(Locale.getDefault(), "%,d", rounded.toLong())
        } else {
            String.format(Locale.getDefault(), "%,.2f", value)
        }
    }

    /** So sánh khác biệt từng dòng (LCS) để tô màu thêm/xoá trong Lịch sử phiên bản. */
    fun computeLineDiff(oldText: String, newText: String): List<DiffLine> {
        val a = oldText.split('\n').take(150)
        val b = newText.split('\n').take(150)
        val n = a.size
        val m = b.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
        val out = ArrayList<DiffLine>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                a[i] == b[j] -> {
                    out.add(DiffLine(DiffLineKind.SAME, a[i]))
                    i++; j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    out.add(DiffLine(DiffLineKind.REMOVED, a[i]))
                    i++
                }
                else -> {
                    out.add(DiffLine(DiffLineKind.ADDED, b[j]))
                    j++
                }
            }
        }
        while (i < n) out.add(DiffLine(DiffLineKind.REMOVED, a[i++]))
        while (j < m) out.add(DiffLine(DiffLineKind.ADDED, b[j++]))
        return out
    }
}
