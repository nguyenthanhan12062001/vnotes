package com.an.notes.core.common

import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.AttachmentType
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.model.NoteAttachment
import com.an.notes.core.common.model.NoteTable
import com.an.notes.core.common.rich.NoteExportFormatter
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.RichParagraphStyle
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.common.settings.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineSuiteTest {

    @Test
    fun attachmentsJson_roundTripsAndCaps() {
        val sample = listOf(
            NoteAttachment("1", AttachmentType.IMAGE, "/tmp/a.jpg", label = "photo", createdAt = 100L),
            NoteAttachment("2", AttachmentType.DRAWING, "/tmp/b.png", createdAt = 200L),
            NoteAttachment("3", AttachmentType.AUDIO, "/tmp/c.m4a", durationMs = 4500L, createdAt = 300L),
        )
        val encoded = AppJson.encodeAttachments(sample)
        val decoded = AppJson.decodeAttachments(encoded)
        assertEquals(sample, decoded)
    }

    @Test
    fun tablesJson_roundTrips() {
        val table = NoteTable(
            id = "t1",
            rows = listOf(
                listOf("Mục", "Số lượng", "Ghi chú"),
                listOf("Sổ tay", "2", "Kẻ ngang"),
            ),
            hasHeader = true,
        )
        val encoded = AppJson.encodeTables(listOf(table))
        val decoded = AppJson.decodeTables(encoded)
        assertEquals(listOf(table), decoded)
        assertEquals(3, decoded.first().columnCount)
    }

    @Test
    fun exportFormatter_rendersMarkdownAndPlainTextWithTables() {
        val doc = RichDocument(
            text = "Mở đầu\nÝ chính",
            paragraphs = listOf(
                RichParagraphStyle(blockType = RichBlockType.H2),
                RichParagraphStyle(blockType = RichBlockType.BULLET),
            ),
        )
        val table = NoteTable(
            id = "t1",
            rows = listOf(listOf("A", "B"), listOf("1", "2")),
            hasHeader = true,
        )
        val md = NoteExportFormatter.toMarkdown("Tiêu đề", doc, false, emptyList(), listOf(table))
        assertTrue(md.contains("# Tiêu đề"))
        assertTrue(md.contains("## Mở đầu"))
        assertTrue(md.contains("- Ý chính"))
        assertTrue(md.contains("| A | B |"))
        assertTrue(md.contains("| --- | --- |"))

        val checklistMd = NoteExportFormatter.toMarkdown(
            "Việc cần làm",
            RichDocument(),
            true,
            listOf(ChecklistItem("1", "Mua giấy", true), ChecklistItem("2", "Viết nhật ký", false)),
            emptyList(),
        )
        assertTrue(checklistMd.contains("- [x] Mua giấy"))
        assertTrue(checklistMd.contains("- [ ] Viết nhật ký"))

        val txt = NoteExportFormatter.toPlainText("Tiêu đề", doc, false, emptyList(), listOf(table))
        assertTrue(txt.contains("Tiêu đề"))
        assertTrue(txt.contains("Mở đầu"))
        assertTrue(txt.contains("1\t2"))
    }

    @Test
    fun settingsEnums_parseSafely() {
        assertEquals(AppStyle.NOTEBOOK, AppStyle.fromName("NOTEBOOK"))
        assertEquals(AppStyle.MODERN, AppStyle.fromName("UNKNOWN"))
        assertEquals(PaperPattern.DOTTED, PaperPattern.fromName("DOTTED"))
        assertEquals(PaperPattern.RULED, PaperPattern.fromName(null))
        assertEquals(RepeatMode.WEEKLY, RepeatMode.fromName("WEEKLY"))
        assertEquals(RepeatMode.NONE, RepeatMode.fromName("INVALID"))
    }
}
