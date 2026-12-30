package com.an.notes.core.ui.markdown

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em

/**
 * Renderer Markdown "an toàn": chỉ tạo SpanStyle trên AnnotatedString,
 * KHÔNG dùng WebView / HTML / link tự động. Vì vậy không có bề mặt XSS,
 * không có intent injection từ link do người dùng nhập.
 *
 * Hỗ trợ: # ## ###, **bold**, *italic*, ~~gạch~~, `code`, khối code ```...```,
 * danh sách "- " / "* ", danh sách số "1. ", checkbox "- [ ]" / "- [x]",
 * trích dẫn "> ", đường kẻ "---".
 *
 * Cố ý KHÔNG hỗ trợ link: không có auto-link, không có clickable span, nên
 * không thể bị lợi dụng để mở Intent/URL ngoài ý muốn (intent injection).
 */
fun markdownToAnnotatedString(source: String, codeBackground: Color): AnnotatedString =
    buildAnnotatedString {
        val lines = source.replace("\r\n", "\n").split("\n")
        var inCodeBlock = false

        lines.forEachIndexed { index, raw ->
            if (index > 0) append("\n")
            val line = raw.trimEnd()

            if (line.trim().startsWith("```")) {
                inCodeBlock = !inCodeBlock
                return@forEachIndexed
            }

            if (inCodeBlock) {
                pushStyle(
                    SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)
                )
                append(line)
                pop()
                return@forEachIndexed
            }

            when {
                line.startsWith("### ") -> heading(line.removePrefix("### "), 1.1f, codeBackground)
                line.startsWith("## ") -> heading(line.removePrefix("## "), 1.25f, codeBackground)
                line.startsWith("# ") -> heading(line.removePrefix("# "), 1.45f, codeBackground)

                line.startsWith("- [x] ") || line.startsWith("- [X] ") -> {
                    appendStyled("☑ ", SpanStyle(fontWeight = FontWeight.Bold))
                    inline(line.substring(6), codeBackground)
                }

                line.startsWith("- [ ] ") -> {
                    appendStyled("☐ ", SpanStyle(fontWeight = FontWeight.Bold))
                    inline(line.substring(6), codeBackground)
                }

                line.startsWith("- ") || line.startsWith("* ") -> {
                    appendStyled("• ", SpanStyle(fontWeight = FontWeight.Bold))
                    inline(line.substring(2), codeBackground)
                }

                NUMBERED_LINE.containsMatchIn(line) -> {
                    val marker = NUMBERED_LINE.find(line)?.value ?: ""
                    appendStyled(marker, SpanStyle(fontWeight = FontWeight.Bold))
                    inline(line.removePrefix(marker), codeBackground)
                }

                line.startsWith("> ") -> appendStyled(
                    line.removePrefix("> "),
                    SpanStyle(fontStyle = FontStyle.Italic),
                    inlineFallback = codeBackground,
                )

                line.trim() == "---" -> appendStyled(
                    "────────────",
                    SpanStyle(color = Color.Gray),
                )

                else -> inline(line, codeBackground)
            }
        }
    }

private val NUMBERED_LINE = Regex("^\\d+\\.\\s+")

private fun AnnotatedString.Builder.appendStyled(
    text: String,
    style: SpanStyle,
    inlineFallback: Color? = null,
) {
    pushStyle(style)
    if (inlineFallback != null) inline(text, inlineFallback) else append(text)
    pop()
}

private fun AnnotatedString.Builder.heading(text: String, scale: Float, codeBackground: Color) {
    pushStyle(SpanStyle(fontSize = scale.em, fontWeight = FontWeight.Bold))
    inline(text, codeBackground)
    pop()
}

/** Quét inline: `code`, **bold**, ~~strike~~, *italic*. Không đệ quy -> O(n). */
private fun AnnotatedString.Builder.inline(text: String, codeBackground: Color) {
    val n = text.length
    val buffer = StringBuilder()
    var i = 0

    fun flush() {
        if (buffer.isNotEmpty()) {
            append(buffer.toString())
            buffer.setLength(0)
        }
    }

    while (i < n) {
        val c = text[i]

        if (c == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i) {
                flush()
                pushStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground))
                append(text.substring(i + 1, end))
                pop()
                i = end + 1
                continue
            }
        }

        if (c == '*' && i + 1 < n && text[i + 1] == '*') {
            val end = text.indexOf("**", i + 2)
            if (end > i) {
                flush()
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                append(text.substring(i + 2, end))
                pop()
                i = end + 2
                continue
            }
        }

        if (c == '~' && i + 1 < n && text[i + 1] == '~') {
            val end = text.indexOf("~~", i + 2)
            if (end > i) {
                flush()
                pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                append(text.substring(i + 2, end))
                pop()
                i = end + 2
                continue
            }
        }

        if (c == '*') {
            val end = text.indexOf('*', i + 1)
            if (end > i + 1) {
                flush()
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                append(text.substring(i + 1, end))
                pop()
                i = end + 1
                continue
            }
        }

        buffer.append(c)
        i++
    }
    flush()
}
