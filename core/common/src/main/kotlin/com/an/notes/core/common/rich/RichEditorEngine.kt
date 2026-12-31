package com.an.notes.core.common.rich

import java.util.Locale
import kotlin.math.ceil

/** Kết quả chỉnh sửa văn bản có kèm vùng chọn mới. */
data class RichEditResult(
    val document: RichDocument,
    val selStart: Int,
    val selEnd: Int,
)

/** Thống kê nhanh cho trình soạn thảo kiểu Word. */
data class DocumentStats(
    val words: Int,
    val characters: Int,
    val paragraphs: Int,
    val readingMinutes: Int,
)

/**
 * Engine chỉnh sửa Rich Text thuần Kotlin (giữ đồng bộ chính xác span & định dạng
 * đoạn văn khi gõ, dán, xoá, xuống dòng, tìm & thay thế, đổi hoa/thường, chèn mẫu
 * hoặc áp định dạng kiểu Microsoft Word).
 */
object RichEditorEngine {

    /** Tính toán lại document khi văn bản thay đổi từ `oldDoc.text` sang `newText`. */
    fun applyTextChange(
        oldDoc: RichDocument,
        newText: String,
        newSelStart: Int,
        newSelEnd: Int,
        activeTypingStyle: InlineStyleMask,
    ): RichEditResult {
        val oldText = oldDoc.text
        if (oldText == newText) {
            return RichEditResult(oldDoc, newSelStart, newSelEnd)
        }

        val minLen = minOf(oldText.length, newText.length)
        var prefix = 0
        while (prefix < minLen && oldText[prefix] == newText[prefix]) {
            prefix++
        }
        var suffix = 0
        while (
            suffix < (oldText.length - prefix) &&
            suffix < (newText.length - prefix) &&
            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
        ) {
            suffix++
        }

        val oldEnd = oldText.length - suffix
        val newEnd = newText.length - suffix
        val removed = oldEnd - prefix
        val inserted = newEnd - prefix
        val delta = inserted - removed

        // 1. Dịch chuyển & cắt span cũ theo diff.
        val updatedSpans = ArrayList<RichSpanStyle>(oldDoc.spans.size + 1)
        for (span in oldDoc.spans) {
            when {
                span.end <= prefix -> updatedSpans.add(span)
                span.start >= oldEnd -> updatedSpans.add(span.copy(start = span.start + delta, end = span.end + delta))
                else -> {
                    if (span.start < prefix) {
                        updatedSpans.add(span.copy(end = prefix))
                    }
                    if (span.end > oldEnd) {
                        updatedSpans.add(span.copy(start = newEnd, end = span.end + delta))
                    }
                }
            }
        }

        // Áp activeTypingStyle cho ký tự vừa chèn nếu không phải xuống dòng rỗng.
        if (inserted > 0 && !activeTypingStyle.isDefault) {
            val insertedText = newText.substring(prefix, newEnd)
            if (insertedText != "\n") {
                updatedSpans.add(activeTypingStyle.toSpan(prefix, newEnd))
            }
        }

        // 2. Cập nhật paragraph styles khi thêm/bớt dòng '\n'.
        val oldParagraphs = fullParagraphList(oldDoc)
        val removedNewlines = oldText.substring(prefix, oldEnd).count { it == '\n' }
        val insertedNewlines = newText.substring(prefix, newEnd).count { it == '\n' }
        val editParagraphIdx = oldText.substring(0, prefix).count { it == '\n' }

        var finalText = newText
        var finalSelStart = newSelStart
        var finalSelEnd = newSelEnd
        val updatedParagraphs = ArrayList(oldParagraphs)

        if (removedNewlines > 0 && updatedParagraphs.size > editParagraphIdx + 1) {
            val removeTo = minOf(editParagraphIdx + 1 + removedNewlines, updatedParagraphs.size)
            updatedParagraphs.subList(editParagraphIdx + 1, removeTo).clear()
        }

        if (insertedNewlines > 0) {
            val currentStyle = updatedParagraphs.getOrElse(editParagraphIdx) { RichParagraphStyle() }
            val nextStyle = when {
                currentStyle.blockType.isHeading -> RichParagraphStyle(
                    align = currentStyle.align,
                    lineSpacing = currentStyle.lineSpacing,
                )
                currentStyle.blockType == RichBlockType.CHECK_ON -> RichParagraphStyle(
                    align = currentStyle.align,
                    blockType = RichBlockType.CHECK_OFF,
                    indent = currentStyle.indent,
                    lineSpacing = currentStyle.lineSpacing,
                    shadingColor = currentStyle.shadingColor,
                    leftBorderColor = currentStyle.leftBorderColor,
                )
                currentStyle.blockType == RichBlockType.DIVIDER -> RichParagraphStyle(
                    align = currentStyle.align,
                    lineSpacing = currentStyle.lineSpacing,
                )
                else -> currentStyle
            }

            // Enter trên dòng danh sách / quote rỗng -> thoát khỏi block tự nhiên như Word / Keep.
            val insertedSlice = newText.substring(prefix, newEnd)
            val isSingleEnter = insertedSlice == "\n" && removed == 0
            val lineRange = paragraphCharRange(oldText, editParagraphIdx)
            val isLineEmpty = lineRange.isEmpty()
            if (isSingleEnter && isLineEmpty && (currentStyle.blockType.isList || currentStyle.blockType == RichBlockType.QUOTE || currentStyle.blockType.isCallout)) {
                updatedParagraphs[editParagraphIdx] = RichParagraphStyle(
                    align = currentStyle.align,
                    lineSpacing = currentStyle.lineSpacing,
                )
                finalText = newText.removeRange(prefix, prefix + 1)
                finalSelStart = prefix
                finalSelEnd = prefix
            } else {
                repeat(insertedNewlines) {
                    val insertPos = minOf(editParagraphIdx + 1 + it, updatedParagraphs.size)
                    updatedParagraphs.add(insertPos, nextStyle)
                }
            }
        }

        val normalized = RichDocumentCodec.normalize(
            RichDocument(
                text = finalText,
                spans = resolveOverlaps(updatedSpans),
                paragraphs = updatedParagraphs,
            )
        )
        return RichEditResult(
            document = normalized,
            selStart = finalSelStart.coerceIn(0, normalized.text.length),
            selEnd = finalSelEnd.coerceIn(0, normalized.text.length),
        )
    }

    /** Lấy inline style đang áp tại con trỏ hoặc đầu vùng chọn để tô sáng nút toolbar & Format Painter. */
    fun activeInlineStyle(doc: RichDocument, selStart: Int, selEnd: Int): InlineStyleMask {
        val s = minOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val span = when {
            s < e -> doc.spans.firstOrNull { it.start <= s && it.end >= s + 1 }
            s > 0 -> doc.spans.firstOrNull { it.start < s && it.end >= s }
            else -> null
        } ?: return InlineStyleMask()

        return InlineStyleMask(
            bold = span.bold,
            italic = span.italic,
            underline = span.underline,
            strikethrough = span.strikethrough,
            code = span.code,
            sizeScale = span.sizeScale,
            textColor = span.textColor,
            highlightColor = span.highlightColor,
            script = span.script,
            fontKey = span.fontKey,
            letterSpacing = span.letterSpacing,
        )
    }

    /** Áp biến đổi inline lên vùng chọn [selStart, selEnd). */
    fun updateInline(
        doc: RichDocument,
        selStart: Int,
        selEnd: Int,
        transform: (RichSpanStyle) -> RichSpanStyle,
    ): RichDocument {
        val s = minOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, doc.text.length)
        if (s == e) return doc

        val points = sortedSetOf(s, e)
        for (span in doc.spans) {
            if (span.start in (s + 1) until e) points.add(span.start)
            if (span.end in (s + 1) until e) points.add(span.end)
        }

        val updated = ArrayList<RichSpanStyle>(doc.spans.size + points.size)
        for (span in doc.spans) {
            if (span.end <= s || span.start >= e) {
                updated.add(span)
            } else {
                if (span.start < s) updated.add(span.copy(end = s))
                if (span.end > e) updated.add(span.copy(start = e))
            }
        }

        val sortedPts = points.toList()
        for (i in 0 until sortedPts.lastIndex) {
            val segS = sortedPts[i]
            val segE = sortedPts[i + 1]
            if (segE <= segS) continue
            val existing = doc.spans.firstOrNull { it.start <= segS && it.end >= segE }
                ?: RichSpanStyle(start = segS, end = segE)
            val next = transform(existing.copy(start = segS, end = segE))
            if (!next.isDefault) updated.add(next)
        }

        return RichDocumentCodec.normalize(doc.copy(spans = updated))
    }

    /** Áp đè toàn bộ [mask] lên vùng chọn (dùng cho Format Painter). */
    fun applyInlineMask(
        doc: RichDocument,
        selStart: Int,
        selEnd: Int,
        mask: InlineStyleMask,
    ): RichDocument = updateInline(doc, selStart, selEnd) { span ->
        mask.toSpan(span.start, span.end)
    }

    /** Bật/tắt một thuộc tính boolean inline (đậm, nghiêng, gạch chân, gạch ngang, code). */
    fun toggleInlineFlag(
        doc: RichDocument,
        selStart: Int,
        selEnd: Int,
        getter: (RichSpanStyle) -> Boolean,
        setter: (RichSpanStyle, Boolean) -> RichSpanStyle,
    ): RichDocument {
        val s = minOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, doc.text.length)
        if (s == e) return doc
        val allOn = isFlagActiveAcrossSelection(doc, s, e, getter)
        return updateInline(doc, s, e) { span -> setter(span, !allOn) }
    }

    /** Bật/tắt chỉ số trên / chỉ số dưới trên vùng chọn. */
    fun toggleScript(
        doc: RichDocument,
        selStart: Int,
        selEnd: Int,
        target: RichScript,
    ): RichDocument {
        val s = minOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, doc.text.length)
        if (s == e) return doc
        val allTarget = isFlagActiveAcrossSelection(doc, s, e) { it.script == target }
        val next = if (allTarget) RichScript.NORMAL else target
        return updateInline(doc, s, e) { span -> span.copy(script = next) }
    }

    /** Chuyển đổi chữ hoa/thường kiểu nút Aa của Word; giữ nguyên toàn bộ span và đoạn văn. */
    fun transformCase(
        doc: RichDocument,
        selStart: Int,
        selEnd: Int,
        mode: RichCase,
        locale: Locale = Locale("vi", "VN"),
    ): RichEditResult {
        val s = minOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val (targetStart, targetEnd) = if (s < e) {
            s to e
        } else {
            val (pIdx, _) = selectedParagraphRange(doc.text, s, e)
            val range = paragraphCharRange(doc.text, pIdx)
            range.first to (range.last + 1).coerceAtMost(doc.text.length)
        }
        if (targetEnd <= targetStart) return RichEditResult(doc, selStart, selEnd)

        val slice = doc.text.substring(targetStart, targetEnd)
        val transformed = when (mode) {
            RichCase.UPPER -> slice.uppercase(locale)
            RichCase.LOWER -> slice.lowercase(locale)
            RichCase.TITLE -> toTitleCase(slice, locale)
            RichCase.SENTENCE -> toSentenceCase(slice, locale)
        }
        val newText = doc.text.substring(0, targetStart) + transformed + doc.text.substring(targetEnd)
        if (newText == doc.text) return RichEditResult(doc, targetStart, targetEnd)

        // Khi độ dài thay đổi hiếm hoi với Unicode (ví dụ ß->SS), dịch chuyển span an toàn qua normalize.
        val delta = transformed.length - slice.length
        val updatedSpans = if (delta == 0) {
            doc.spans
        } else {
            doc.spans.map { sp ->
                when {
                    sp.end <= targetStart -> sp
                    sp.start >= targetEnd -> sp.copy(start = sp.start + delta, end = sp.end + delta)
                    else -> sp.copy(
                        end = (sp.end + delta).coerceAtLeast(sp.start),
                    )
                }
            }
        }
        val normalized = RichDocumentCodec.normalize(doc.copy(text = newText, spans = updatedSpans))
        return RichEditResult(
            document = normalized,
            selStart = targetStart.coerceIn(0, normalized.text.length),
            selEnd = (targetStart + transformed.length).coerceIn(0, normalized.text.length),
        )
    }

    private fun toTitleCase(text: String, locale: Locale): String {
        val sb = StringBuilder(text.length)
        var capNext = true
        for (ch in text) {
            if (ch.isLetter()) {
                val part = ch.toString()
                sb.append(if (capNext) part.uppercase(locale) else part.lowercase(locale))
                capNext = false
            } else {
                sb.append(ch)
                capNext = ch.isWhitespace() || ch in "-_/(\"'"
            }
        }
        return sb.toString()
    }

    private fun toSentenceCase(text: String, locale: Locale): String {
        val lower = text.lowercase(locale)
        val sb = StringBuilder(lower.length)
        var capNext = true
        for (ch in lower) {
            if (ch.isLetter() && capNext) {
                sb.append(ch.toString().uppercase(locale))
                capNext = false
            } else {
                sb.append(ch)
                if (ch in ".!?\n") capNext = true
            }
        }
        return sb.toString()
    }

    /** Chèn đoạn văn bản / ký hiệu / ngày giờ / mẫu ngay tại con trỏ và giữ nguyên định dạng xung quanh. */
    fun insertTextAt(
        doc: RichDocument,
        selStart: Int,
        selEnd: Int,
        snippet: String,
        activeTypingStyle: InlineStyleMask = InlineStyleMask(),
    ): RichEditResult {
        if (snippet.isEmpty()) return RichEditResult(doc, selStart, selEnd)
        val s = minOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val newText = doc.text.substring(0, s) + snippet + doc.text.substring(e)
        val cursor = s + snippet.length
        return applyTextChange(
            oldDoc = doc,
            newText = newText,
            newSelStart = cursor,
            newSelEnd = cursor,
            activeTypingStyle = activeTypingStyle,
        )
    }

    /** Tìm tất cả vị trí khớp trong văn bản (dùng cho thanh Tìm & Thay thế). */
    fun findMatches(text: String, query: String, ignoreCase: Boolean = true): List<IntRange> {
        if (query.isEmpty() || text.isEmpty()) return emptyList()
        val matches = ArrayList<IntRange>()
        var from = 0
        while (from <= text.length - query.length) {
            val idx = text.indexOf(query, startIndex = from, ignoreCase = ignoreCase)
            if (idx < 0) break
            matches.add(idx until (idx + query.length))
            from = idx + maxOf(1, query.length)
        }
        return matches
    }

    /** Thay thế một vị trí cụ thể. */
    fun replaceRange(
        doc: RichDocument,
        range: IntRange,
        replacement: String,
    ): RichEditResult {
        val s = range.first.coerceIn(0, doc.text.length)
        val e = (range.last + 1).coerceIn(s, doc.text.length)
        val newText = doc.text.substring(0, s) + replacement + doc.text.substring(e)
        val cursor = s + replacement.length
        return applyTextChange(
            oldDoc = doc,
            newText = newText,
            newSelStart = cursor,
            newSelEnd = cursor,
            activeTypingStyle = InlineStyleMask(),
        )
    }

    /** Thay thế tất cả kết quả khớp; trả về document mới và số lượng đã thay. */
    fun replaceAll(
        doc: RichDocument,
        query: String,
        replacement: String,
        ignoreCase: Boolean = true,
    ): Pair<RichDocument, Int> {
        val matches = findMatches(doc.text, query, ignoreCase)
        if (matches.isEmpty()) return doc to 0
        var current = doc
        // Duyệt từ cuối về đầu để chỉ số đầu không bị xê dịch.
        for (range in matches.asReversed()) {
            current = replaceRange(current, range, replacement).document
        }
        return current to matches.size
    }

    /** Xoá toàn bộ định dạng ký tự (Tx) trên vùng chọn và reset đoạn văn (hoặc toàn bộ nếu không chọn). */
    fun clearFormatting(doc: RichDocument, selStart: Int, selEnd: Int): RichDocument {
        val s = minOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val clearedInline = if (s < e) {
            updateInline(doc, s, e) { RichSpanStyle(it.start, it.end) }
        } else {
            doc
        }
        val (pStart, pEnd) = selectedParagraphRange(clearedInline.text, s, e)
        val paragraphs = fullParagraphList(clearedInline).toMutableList()
        for (i in pStart..pEnd) {
            paragraphs[i] = RichParagraphStyle()
        }
        return RichDocumentCodec.normalize(clearedInline.copy(paragraphs = paragraphs))
    }

    /** Xoá sạch toàn bộ định dạng trong cả ghi chú. */
    fun clearAllFormatting(doc: RichDocument): RichDocument =
        RichDocument(text = doc.text)

    /** Cập nhật định dạng cho tất cả đoạn văn giao với vùng chọn. */
    fun updateParagraphs(
        doc: RichDocument,
        selStart: Int,
        selEnd: Int,
        transform: (RichParagraphStyle) -> RichParagraphStyle,
    ): RichDocument {
        val s = minOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, doc.text.length)
        val (pStart, pEnd) = selectedParagraphRange(doc.text, s, e)
        val paragraphs = fullParagraphList(doc).toMutableList()
        for (i in pStart..pEnd) {
            paragraphs[i] = transform(paragraphs[i])
        }
        return RichDocumentCodec.normalize(doc.copy(paragraphs = paragraphs))
    }

    /** Chuyển đổi loại block (bấm lại cùng loại thì trả về BODY). */
    fun toggleBlockType(
        doc: RichDocument,
        selStart: Int,
        selEnd: Int,
        blockType: RichBlockType,
    ): RichDocument {
        val (pStart, pEnd) = selectedParagraphRange(doc.text, selStart, selEnd)
        val paragraphs = fullParagraphList(doc)
        val allSame = (pStart..pEnd).all { idx ->
            val current = paragraphs[idx].blockType
            if (blockType.isChecklist) current.isChecklist else current == blockType
        }
        return updateParagraphs(doc, selStart, selEnd) { style ->
            style.copy(blockType = if (allSame) RichBlockType.BODY else blockType)
        }
    }

    /** Chèn đường kẻ ngang (divider) tại vị trí con trỏ. */
    fun insertDivider(doc: RichDocument, cursor: Int): RichEditResult {
        val c = cursor.coerceIn(0, doc.text.length)
        val before = doc.text.substring(0, c)
        val after = doc.text.substring(c)
        val prefix = if (before.isEmpty() || before.endsWith("\n")) "" else "\n"
        val insert = "$prefix\n"
        val newText = before + insert + after
        val pIdx = (before + prefix).count { it == '\n' }

        val updated = applyTextChange(
            oldDoc = doc,
            newText = newText,
            newSelStart = (before + insert).length,
            newSelEnd = (before + insert).length,
            activeTypingStyle = InlineStyleMask(),
        )
        val paragraphs = fullParagraphList(updated.document).toMutableList()
        if (pIdx in paragraphs.indices) {
            paragraphs[pIdx] = RichParagraphStyle(blockType = RichBlockType.DIVIDER)
        }
        return updated.copy(
            document = RichDocumentCodec.normalize(updated.document.copy(paragraphs = paragraphs)),
        )
    }

    /** Chuyển trạng thái checkbox của một đoạn văn (dùng trực tiếp trong Preview hoặc Editor). */
    fun toggleCheckboxAtParagraph(doc: RichDocument, paragraphIndex: Int): RichDocument {
        val paragraphs = fullParagraphList(doc).toMutableList()
        if (paragraphIndex !in paragraphs.indices) return doc
        val cur = paragraphs[paragraphIndex]
        paragraphs[paragraphIndex] = when (cur.blockType) {
            RichBlockType.CHECK_OFF -> cur.copy(blockType = RichBlockType.CHECK_ON)
            RichBlockType.CHECK_ON -> cur.copy(blockType = RichBlockType.CHECK_OFF)
            else -> cur
        }
        return RichDocumentCodec.normalize(doc.copy(paragraphs = paragraphs))
    }

    fun selectedParagraphRange(text: String, selStart: Int, selEnd: Int): Pair<Int, Int> {
        val s = minOf(selStart, selEnd).coerceIn(0, text.length)
        val e = maxOf(selStart, selEnd).coerceIn(0, text.length)
        val pStart = text.substring(0, s).count { it == '\n' }
        val probe = if (e > s && text[e - 1] == '\n') e - 1 else e
        val pEnd = text.substring(0, probe).count { it == '\n' }
        return pStart to maxOf(pStart, pEnd)
    }

    fun paragraphCharRange(text: String, paragraphIndex: Int): IntRange {
        if (paragraphIndex == 0) {
            val end = text.indexOf('\n').let { if (it < 0) text.length else it }
            return 0 until end
        }
        var curP = 0
        var start = -1
        for (i in text.indices) {
            if (text[i] == '\n') {
                curP++
                if (curP == paragraphIndex) {
                    start = i + 1
                    break
                }
            }
        }
        if (start < 0 || start > text.length) return text.length until text.length
        val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
        return start until maxOf(start, end)
    }

    /** Trả về chỉ số thứ tự (1..n) cho các đoạn liên tiếp kiểu NUMBERED. */
    fun numberedIndexAt(doc: RichDocument, paragraphIndex: Int): Int {
        var count = 1
        var i = paragraphIndex - 1
        while (i >= 0 && doc.paragraphStyleAt(i).blockType == RichBlockType.NUMBERED) {
            count++
            i--
        }
        return count
    }

    fun computeStats(doc: RichDocument): DocumentStats {
        val text = doc.text
        val words = if (text.isBlank()) {
            0
        } else {
            text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        }
        val minutes = if (words == 0) 0 else maxOf(1, ceil(words / 200.0).toInt())
        return DocumentStats(
            words = words,
            characters = text.length,
            paragraphs = if (text.isEmpty()) 0 else doc.paragraphCount,
            readingMinutes = minutes,
        )
    }

    private fun isFlagActiveAcrossSelection(
        doc: RichDocument,
        start: Int,
        end: Int,
        getter: (RichSpanStyle) -> Boolean,
    ): Boolean {
        var pos = start
        while (pos < end) {
            val cover = doc.spans.firstOrNull { it.start <= pos && it.end > pos }
            if (cover == null || !getter(cover)) return false
            pos = cover.end
        }
        return true
    }

    private fun resolveOverlaps(spans: List<RichSpanStyle>): List<RichSpanStyle> {
        if (spans.size <= 1) return spans
        val points = sortedSetOf<Int>()
        for (s in spans) {
            if (s.end > s.start) {
                points.add(s.start)
                points.add(s.end)
            }
        }
        val pts = points.toList()
        if (pts.size < 2) return spans
        val result = ArrayList<RichSpanStyle>(spans.size)
        for (i in 0 until pts.lastIndex) {
            val segS = pts[i]
            val segE = pts[i + 1]
            val winner = spans.lastOrNull { it.start <= segS && it.end >= segE } ?: continue
            if (!winner.isDefault) {
                result.add(winner.copy(start = segS, end = segE))
            }
        }
        return result
    }

    private fun fullParagraphList(doc: RichDocument): List<RichParagraphStyle> {
        val count = doc.paragraphCount
        return List(count) { idx -> doc.paragraphStyleAt(idx) }
    }
}
