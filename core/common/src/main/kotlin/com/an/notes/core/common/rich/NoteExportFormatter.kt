package com.an.notes.core.common.rich

import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.model.NoteTable

/** Xuất ghi chú thành văn bản Markdown hoặc TXT sạch sẽ (100% offline). */
object NoteExportFormatter {

    fun toMarkdown(
        title: String,
        richDoc: RichDocument,
        isChecklist: Boolean,
        checklist: List<ChecklistItem>,
        tables: List<NoteTable>,
    ): String = buildString {
        if (title.isNotBlank()) {
            append("# ").append(title.trim()).append("\n\n")
        }
        if (isChecklist) {
            checklist.forEach { item ->
                val mark = if (item.done) "x" else " "
                append("- [").append(mark).append("] ").append(item.text).append('\n')
            }
        } else if (richDoc.text.isNotEmpty()) {
            val lines = richDoc.text.split("\n")
            var lineOffset = 0
            lines.forEachIndexed { idx, line ->
                val pStyle = richDoc.paragraphStyleAt(idx)
                val prefix = when (pStyle.blockType) {
                    RichBlockType.H1 -> "# "
                    RichBlockType.H2 -> "## "
                    RichBlockType.H3 -> "### "
                    RichBlockType.QUOTE -> "> "
                    RichBlockType.BULLET -> "- "
                    RichBlockType.NUMBERED -> "${RichEditorEngine.numberedIndexAt(richDoc, idx)}. "
                    RichBlockType.CHECK_OFF -> "- [ ] "
                    RichBlockType.CHECK_ON -> "- [x] "
                    RichBlockType.CALLOUT_NOTE -> "> **Note:** "
                    RichBlockType.CALLOUT_TIP -> "> **Tip:** "
                    RichBlockType.CALLOUT_WARN -> "> **Warn:** "
                    RichBlockType.CODE_BLOCK -> "    "
                    RichBlockType.DIVIDER -> "---"
                    RichBlockType.BODY -> ""
                }
                val indent = "  ".repeat(pStyle.indent.coerceIn(0, 4))
                if (pStyle.blockType == RichBlockType.DIVIDER) {
                    append("---")
                } else {
                    val renderedLine = if (pStyle.blockType == RichBlockType.CODE_BLOCK) {
                        line
                    } else {
                        renderInlineMarkdown(line, lineOffset, richDoc.spans)
                    }
                    append(indent).append(prefix).append(renderedLine)
                }
                if (idx < lines.lastIndex) append('\n')
                lineOffset += line.length + 1
            }
            append('\n')
        }
        tables.forEach { table ->
            if (table.rows.isNotEmpty()) {
                append('\n')
                table.rows.forEachIndexed { rIdx, row ->
                    append("| ").append(row.joinToString(" | ")).append(" |\n")
                    if (rIdx == 0 && table.hasHeader) {
                        append("| ").append(row.joinToString(" | ") { "---" }).append(" |\n")
                    }
                }
            }
        }
    }.trimEnd()

    fun toPlainText(
        title: String,
        richDoc: RichDocument,
        isChecklist: Boolean,
        checklist: List<ChecklistItem>,
        tables: List<NoteTable>,
    ): String = buildString {
        if (title.isNotBlank()) {
            append(title.trim()).append("\n\n")
        }
        if (isChecklist) {
            checklist.forEach { item ->
                val mark = if (item.done) "[x]" else "[ ]"
                append(mark).append(' ').append(item.text).append('\n')
            }
        } else if (richDoc.text.isNotEmpty()) {
            append(richDoc.text).append('\n')
        }
        tables.forEach { table ->
            if (table.rows.isNotEmpty()) {
                append('\n')
                table.rows.forEach { row ->
                    append(row.joinToString("\t")).append('\n')
                }
            }
        }
    }.trimEnd()

    /** Renders inline rich spans (bold, italic, strike, code, highlight) inside a single line. */
    private fun renderInlineMarkdown(
        line: String,
        lineOffset: Int,
        spans: List<RichSpanStyle>,
    ): String {
        if (line.isEmpty() || spans.isEmpty()) return line
        val lineEnd = lineOffset + line.length
        val overlapping = spans
            .filter { it.start < lineEnd && it.end > lineOffset }
            .sortedBy { it.start }
        if (overlapping.isEmpty()) return line

        val boundaries = sortedSetOf(0, line.length)
        for (span in overlapping) {
            boundaries.add((span.start - lineOffset).coerceIn(0, line.length))
            boundaries.add((span.end - lineOffset).coerceIn(0, line.length))
        }
        val pts = boundaries.toList()
        return buildString(line.length + overlapping.size * 6) {
            for (i in 0 until pts.size - 1) {
                val segStart = pts[i]
                val segEnd = pts[i + 1]
                if (segEnd <= segStart) continue
                val chunk = line.substring(segStart, segEnd)
                val docStart = lineOffset + segStart
                val docEnd = lineOffset + segEnd
                val active = overlapping.filter { it.start <= docStart && it.end >= docEnd }
                if (active.isEmpty() || chunk.isBlank()) {
                    append(chunk)
                    continue
                }
                val isCode = active.any { it.code }
                val isBold = active.any { it.bold }
                val isItalic = active.any { it.italic }
                val isStrike = active.any { it.strikethrough }
                val isHighlight = active.any { it.highlightColor > 0 }
                val prefix = buildString {
                    if (isHighlight) append("==")
                    if (isStrike) append("~~")
                    if (isBold) append("**")
                    if (isItalic) append("*")
                    if (isCode) append("`")
                }
                val suffix = buildString {
                    if (isCode) append("`")
                    if (isItalic) append("*")
                    if (isBold) append("**")
                    if (isStrike) append("~~")
                    if (isHighlight) append("==")
                }
                append(prefix).append(chunk).append(suffix)
            }
        }
    }
}
