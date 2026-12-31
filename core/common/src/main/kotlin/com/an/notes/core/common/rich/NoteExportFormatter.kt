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
                    append(indent).append(prefix).append(line)
                }
                if (idx < lines.lastIndex) append('\n')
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
}
