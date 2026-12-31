package com.an.notes.core.common.rich

import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.text.Sanitizer
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs

/** Căn lề đoạn văn kiểu Word. */
@Serializable
enum class RichAlign {
    LEFT, CENTER, RIGHT, JUSTIFY
}

/** Vị trí đường cơ sở ký tự (Chỉ số trên x² / Chỉ số dưới H₂O). */
@Serializable
enum class RichScript {
    NORMAL, SUPERSCRIPT, SUBSCRIPT
}

/** Chuyển đổi hoa/thường kiểu nút Aa của Microsoft Word. */
enum class RichCase {
    UPPER, LOWER, TITLE, SENTENCE
}

/** Loại khối đoạn văn (heading, list, checklist, quote, callout, code block, divider). */
@Serializable
enum class RichBlockType {
    BODY,
    H1,
    H2,
    H3,
    QUOTE,
    BULLET,
    NUMBERED,
    CHECK_OFF,
    CHECK_ON,
    CALLOUT_NOTE,
    CALLOUT_TIP,
    CALLOUT_WARN,
    CODE_BLOCK,
    DIVIDER;

    val isHeading: Boolean get() = this == H1 || this == H2 || this == H3
    val isChecklist: Boolean get() = this == CHECK_OFF || this == CHECK_ON
    val isList: Boolean get() = this == BULLET || this == NUMBERED || isChecklist
    val isCallout: Boolean
        get() = this == CALLOUT_NOTE || this == CALLOUT_TIP || this == CALLOUT_WARN
}

/**
 * Định dạng ký tự trên một khoảng [start, end) trong [RichDocument.text].
 *
 * Dùng index màu (0 = mặc định) thay vì hex tự do để tương thích cả Light/Dark mode
 * và đảm bảo an toàn dữ liệu khi import/export.
 */
@Serializable
data class RichSpanStyle(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val code: Boolean = false,
    val sizeScale: Float = 1f,
    val textColor: Int = 0,
    val highlightColor: Int = 0,
    val script: RichScript = RichScript.NORMAL,
    val fontKey: String = "",
    val letterSpacing: Float = 0f,
) {
    val isDefault: Boolean
        get() = !bold && !italic && !underline && !strikethrough && !code &&
            abs(sizeScale - 1f) < 0.01f &&
            textColor == 0 && highlightColor == 0 &&
            script == RichScript.NORMAL &&
            fontKey.isEmpty() &&
            abs(letterSpacing) < 0.005f
}

/** Định dạng cấp đoạn văn (khớp theo chỉ số dòng ngăn cách bởi '\n'). */
@Serializable
data class RichParagraphStyle(
    val align: RichAlign = RichAlign.LEFT,
    val blockType: RichBlockType = RichBlockType.BODY,
    val indent: Int = 0,
    val lineSpacing: Float = 1.0f,
    val shadingColor: Int = 0,
    val leftBorderColor: Int = 0,
) {
    val isDefault: Boolean
        get() = align == RichAlign.LEFT &&
            blockType == RichBlockType.BODY &&
            indent == 0 &&
            abs(lineSpacing - 1.0f) < 0.02f &&
            shadingColor == 0 &&
            leftBorderColor == 0
}

/** Trạng thái style đang bật tại con trỏ (dùng cho nút toolbar sáng, Format Painter & gõ chữ). */
data class InlineStyleMask(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val code: Boolean = false,
    val sizeScale: Float = 1f,
    val textColor: Int = 0,
    val highlightColor: Int = 0,
    val script: RichScript = RichScript.NORMAL,
    val fontKey: String = "",
    val letterSpacing: Float = 0f,
) {
    val isDefault: Boolean
        get() = !bold && !italic && !underline && !strikethrough && !code &&
            abs(sizeScale - 1f) < 0.01f &&
            textColor == 0 && highlightColor == 0 &&
            script == RichScript.NORMAL &&
            fontKey.isEmpty() &&
            abs(letterSpacing) < 0.005f

    fun toSpan(start: Int, end: Int): RichSpanStyle = RichSpanStyle(
        start = start,
        end = end,
        bold = bold,
        italic = italic,
        underline = underline,
        strikethrough = strikethrough,
        code = code,
        sizeScale = sizeScale,
        textColor = textColor,
        highlightColor = highlightColor,
        script = script,
        fontKey = fontKey,
        letterSpacing = letterSpacing,
    )
}

/**
 * Mô hình tài liệu Rich Text thuần Kotlin (không HTML/WebView, an toàn XSS tuyệt đối).
 */
@Serializable
data class RichDocument(
    val text: String = "",
    val spans: List<RichSpanStyle> = emptyList(),
    val paragraphs: List<RichParagraphStyle> = emptyList(),
) {
    val paragraphCount: Int
        get() = text.count { it == '\n' } + 1

    fun paragraphStyleAt(paragraphIndex: Int): RichParagraphStyle =
        paragraphs.getOrNull(paragraphIndex) ?: RichParagraphStyle()

    fun isPlain(): Boolean =
        spans.isEmpty() && paragraphs.all { it.isDefault }

    companion object {
        const val TEXT_COLOR_COUNT = 12
        const val HIGHLIGHT_COLOR_COUNT = 9
        const val SHADING_COLOR_COUNT = 9
        const val BORDER_COLOR_COUNT = 12
        const val MAX_INDENT = 4
        const val BASE_FONT_SP = 16f

        val SIZE_PRESETS = listOf(0.75f, 0.875f, 1f, 1.125f, 1.375f, 1.625f, 1.875f, 2.125f)
        val LINE_SPACING_PRESETS = listOf(1.0f, 1.15f, 1.5f, 2.0f)
        val LETTER_SPACING_PRESETS = listOf(-0.02f, 0f, 0.05f, 0.1f)
    }
}

/**
 * Chuyển đổi an toàn giữa [RichDocument] và chuỗi lưu trong cột `body` của Room/JSON.
 *
 * - Tài liệu có định dạng: tiền tố `vnotes-rich:1:` + JSON gọn.
 * - Tài liệu thuần: lưu text trực tiếp (tối ưu dung lượng, tương thích ngược).
 * - Ghi chú cũ dùng Markdown (`#`, `**`, `*`, `~~`, `- [ ]`, `> `): tự động chuyển
 *   sang [RichDocument] khi đọc mà không làm mất dữ liệu.
 */
object RichDocumentCodec {

    const val PREFIX = "vnotes-rich:1:"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    fun isEncoded(raw: String): Boolean = raw.startsWith(PREFIX)

    fun encode(document: RichDocument): String {
        val normalized = normalize(document)
        if (normalized.isPlain()) return normalized.text
        val encoded = PREFIX + json.encodeToString(normalized)
        return if (encoded.length <= Sanitizer.MAX_BODY) {
            encoded
        } else {
            normalized.text.take(Sanitizer.MAX_BODY)
        }
    }

    fun decode(raw: String): RichDocument {
        if (raw.isEmpty()) return RichDocument()
        if (raw.startsWith(PREFIX)) {
            val payload = raw.removePrefix(PREFIX)
            val parsed = runCatching { json.decodeFromString<RichDocument>(payload) }.getOrNull()
            if (parsed != null) return normalize(parsed)
            return RichDocument(text = "")
        }
        return parseLegacyMarkdown(raw)
    }

    /** Trích xuất văn bản thuần sạch dùng cho tìm kiếm & xem trước thẻ ghi chú. */
    fun extractPlainText(raw: String): String {
        if (raw.isEmpty()) return ""
        if (raw.startsWith(PREFIX)) {
            val payload = raw.removePrefix(PREFIX)
            val parsed = runCatching { json.decodeFromString<RichDocument>(payload) }.getOrNull()
            return parsed?.text ?: ""
        }
        return parseLegacyMarkdown(raw).text
    }

    /** Làm sạch, clamp bounds, gộp các span liền kề trùng style và bỏ đoạn mặc định ở cuối. */
    fun normalize(doc: RichDocument): RichDocument {
        val safeText = Sanitizer.body(doc.text)
        val len = safeText.length
        val cleanSpans = doc.spans
            .asSequence()
            .mapNotNull { span ->
                val s = span.start.coerceIn(0, len)
                val e = span.end.coerceIn(0, len)
                if (e <= s) return@mapNotNull null
                val validFont = if (span.fontKey.isEmpty()) "" else NoteFont.fromName(span.fontKey)?.name ?: ""
                val clamped = span.copy(
                    start = s,
                    end = e,
                    sizeScale = span.sizeScale.coerceIn(0.68f, 2.4f),
                    textColor = span.textColor.coerceIn(0, RichDocument.TEXT_COLOR_COUNT - 1),
                    highlightColor = span.highlightColor.coerceIn(0, RichDocument.HIGHLIGHT_COLOR_COUNT - 1),
                    fontKey = validFont,
                    letterSpacing = span.letterSpacing.coerceIn(-0.05f, 0.25f),
                )
                if (clamped.isDefault) null else clamped
            }
            .take(MAX_SPANS)
            .toList()

        val mergedSpans = mergeAdjacentSpans(cleanSpans)
        val pCount = safeText.count { it == '\n' } + 1
        val paddedParagraphs = MutableList(pCount) { idx ->
            val src = doc.paragraphs.getOrNull(idx) ?: RichParagraphStyle()
            src.copy(
                indent = src.indent.coerceIn(0, RichDocument.MAX_INDENT),
                lineSpacing = src.lineSpacing.coerceIn(0.85f, 2.5f),
                shadingColor = src.shadingColor.coerceIn(0, RichDocument.SHADING_COLOR_COUNT - 1),
                leftBorderColor = src.leftBorderColor.coerceIn(0, RichDocument.BORDER_COLOR_COUNT - 1),
            )
        }
        val trimmedParagraphs = if (paddedParagraphs.all { it.isDefault }) {
            emptyList()
        } else {
            val lastNonDefault = paddedParagraphs.indexOfLast { !it.isDefault }
            if (lastNonDefault < 0) emptyList() else paddedParagraphs.subList(0, lastNonDefault + 1)
        }

        return RichDocument(
            text = safeText,
            spans = mergedSpans,
            paragraphs = trimmedParagraphs,
        )
    }

    private fun mergeAdjacentSpans(spans: List<RichSpanStyle>): List<RichSpanStyle> {
        if (spans.size <= 1) return spans
        val sorted = spans.sortedWith(compareBy({ it.start }, { it.end }))
        val out = ArrayList<RichSpanStyle>(sorted.size)
        for (span in sorted) {
            val prev = out.lastOrNull()
            if (prev != null && prev.end == span.start && sameVisualStyle(prev, span)) {
                out[out.lastIndex] = prev.copy(end = span.end)
            } else {
                out.add(span)
            }
        }
        return out
    }

    internal fun sameVisualStyle(a: RichSpanStyle, b: RichSpanStyle): Boolean =
        a.bold == b.bold &&
            a.italic == b.italic &&
            a.underline == b.underline &&
            a.strikethrough == b.strikethrough &&
            a.code == b.code &&
            abs(a.sizeScale - b.sizeScale) < 0.01f &&
            a.textColor == b.textColor &&
            a.highlightColor == b.highlightColor &&
            a.script == b.script &&
            a.fontKey == b.fontKey &&
            abs(a.letterSpacing - b.letterSpacing) < 0.005f

    /** Chuyển đổi ghi chú Markdown cũ sang RichDocument không mất định dạng. */
    private fun parseLegacyMarkdown(source: String): RichDocument {
        val lines = source.replace("\r\n", "\n").split("\n")
        val textBuilder = StringBuilder()
        val spans = ArrayList<RichSpanStyle>()
        val paragraphs = ArrayList<RichParagraphStyle>()
        var inCodeBlock = false

        for (rawLine in lines) {
            val line = rawLine.trimEnd()
            if (line.trim().startsWith("```")) {
                inCodeBlock = !inCodeBlock
                continue
            }
            if (textBuilder.isNotEmpty() || paragraphs.isNotEmpty()) {
                textBuilder.append('\n')
            }
            val lineStart = textBuilder.length

            if (inCodeBlock) {
                textBuilder.append(line)
                if (line.isNotEmpty()) {
                    spans.add(RichSpanStyle(lineStart, lineStart + line.length, code = true))
                }
                paragraphs.add(RichParagraphStyle(blockType = RichBlockType.CODE_BLOCK))
                continue
            }

            var blockType = RichBlockType.BODY
            val content = when {
                line.startsWith("### ") -> {
                    blockType = RichBlockType.H3
                    line.removePrefix("### ")
                }
                line.startsWith("## ") -> {
                    blockType = RichBlockType.H2
                    line.removePrefix("## ")
                }
                line.startsWith("# ") -> {
                    blockType = RichBlockType.H1
                    line.removePrefix("# ")
                }
                line.startsWith("- [x] ") || line.startsWith("- [X] ") -> {
                    blockType = RichBlockType.CHECK_ON
                    line.substring(6)
                }
                line.startsWith("- [ ] ") -> {
                    blockType = RichBlockType.CHECK_OFF
                    line.substring(6)
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    blockType = RichBlockType.BULLET
                    line.substring(2)
                }
                NUMBERED_PREFIX.containsMatchIn(line) -> {
                    blockType = RichBlockType.NUMBERED
                    line.replaceFirst(NUMBERED_PREFIX, "")
                }
                line.startsWith("> ") -> {
                    blockType = RichBlockType.QUOTE
                    line.removePrefix("> ")
                }
                line.trim() == "---" -> {
                    blockType = RichBlockType.DIVIDER
                    ""
                }
                else -> line
            }

            parseInlineMarkdown(content, textBuilder, spans)
            paragraphs.add(RichParagraphStyle(blockType = blockType))
        }

        if (spans.isEmpty() && paragraphs.all { it.isDefault }) {
            return RichDocument(text = Sanitizer.body(source.replace("\r\n", "\n")))
        }
        return normalize(RichDocument(text = textBuilder.toString(), spans = spans, paragraphs = paragraphs))
    }

    private fun parseInlineMarkdown(
        content: String,
        out: StringBuilder,
        spans: MutableList<RichSpanStyle>,
    ) {
        val n = content.length
        var i = 0
        while (i < n) {
            val c = content[i]
            when {
                c == '`' -> {
                    val end = content.indexOf('`', i + 1)
                    if (end > i + 1) {
                        val s = out.length
                        out.append(content, i + 1, end)
                        spans.add(RichSpanStyle(s, out.length, code = true))
                        i = end + 1
                        continue
                    }
                }
                c == '*' && i + 1 < n && content[i + 1] == '*' -> {
                    val end = content.indexOf("**", i + 2)
                    if (end > i + 2) {
                        val s = out.length
                        out.append(content, i + 2, end)
                        spans.add(RichSpanStyle(s, out.length, bold = true))
                        i = end + 2
                        continue
                    }
                }
                c == '~' && i + 1 < n && content[i + 1] == '~' -> {
                    val end = content.indexOf("~~", i + 2)
                    if (end > i + 2) {
                        val s = out.length
                        out.append(content, i + 2, end)
                        spans.add(RichSpanStyle(s, out.length, strikethrough = true))
                        i = end + 2
                        continue
                    }
                }
                c == '=' && i + 1 < n && content[i + 1] == '=' -> {
                    val end = content.indexOf("==", i + 2)
                    if (end > i + 2) {
                        val s = out.length
                        out.append(content, i + 2, end)
                        spans.add(RichSpanStyle(s, out.length, highlightColor = 1))
                        i = end + 2
                        continue
                    }
                }
                c == '*' -> {
                    val end = content.indexOf('*', i + 1)
                    if (end > i + 1) {
                        val s = out.length
                        out.append(content, i + 1, end)
                        spans.add(RichSpanStyle(s, out.length, italic = true))
                        i = end + 1
                        continue
                    }
                }
            }
            out.append(c)
            i++
        }
    }

    private val NUMBERED_PREFIX = Regex("^\\d+\\.\\s+")
    private const val MAX_SPANS = 2_000
}
