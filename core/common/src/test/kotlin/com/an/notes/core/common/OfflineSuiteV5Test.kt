package com.an.notes.core.common

import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.model.DrawingPoint
import com.an.notes.core.common.model.DrawingStrokeData
import com.an.notes.core.common.model.DrawingTool
import com.an.notes.core.common.model.ExportBackupNote
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.common.model.NoteTable
import com.an.notes.core.common.model.SavedDrawingData
import com.an.notes.core.common.rich.NoteLinkCandidate
import com.an.notes.core.common.rich.NoteLinksHelper
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.common.rich.RichParagraphStyle
import com.an.notes.core.common.settings.NotebookCoverStyle
import com.an.notes.core.common.text.SearchKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineSuiteV5Test {

    @Test
    fun noteLinksHelper_extractsWikiLinksAndHeadings() {
        val links = NoteLinksHelper.extractWikiLinks(
            "Xem [[Kế hoạch]] rồi đối chiếu [[Dự án]] và [[Kế hoạch]] sau.",
        )
        assertEquals(listOf("Kế hoạch", "Dự án"), links)

        val doc = RichDocument(
            text = "Chương 1\nNội dung thường\nMục 1.1\nChi tiết 1.1.1",
            paragraphs = listOf(
                RichParagraphStyle(blockType = RichBlockType.H1),
                RichParagraphStyle(blockType = RichBlockType.BODY),
                RichParagraphStyle(blockType = RichBlockType.H2),
                RichParagraphStyle(blockType = RichBlockType.H3),
            ),
        )
        val headings = NoteLinksHelper.extractHeadings(doc)
        assertEquals(3, headings.size)
        assertEquals(1, headings[0].level)
        assertEquals("Chương 1", headings[0].text)
        assertEquals(0, headings[0].charOffset)
        assertEquals(2, headings[1].level)
        assertEquals("Mục 1.1", headings[1].text)
        assertEquals(25, headings[1].charOffset)
        assertEquals(3, headings[2].level)
    }

    @Test
    fun noteLinksHelper_findBacklinksExcludesLockedTrashedAndSelf() {
        val docA = RichDocumentCodec.encode(RichDocument(text = "Tham chiếu [[Sổ học tập]] tại đây"))
        val docLocked = RichDocumentCodec.encode(RichDocument(text = "Bí mật [[Sổ học tập]]"))
        val docTrashed = RichDocumentCodec.encode(RichDocument(text = "Cũ [[Sổ học tập]]"))
        val candidates = listOf(
            NoteLinkCandidate(id = 1L, title = "Sổ học tập", body = docA, locked = false, trashed = false),
            NoteLinkCandidate(id = 2L, title = "Ghi chú A", body = docA, locked = false, trashed = false),
            NoteLinkCandidate(id = 3L, title = "Bị khoá", body = docLocked, locked = true, trashed = false),
            NoteLinkCandidate(id = 4L, title = "Trong thùng rác", body = docTrashed, locked = false, trashed = true),
        )

        val backlinks = NoteLinksHelper.findBacklinks(1L, "sổ học tập", candidates)
        assertEquals(listOf(2L), backlinks.map { it.id })
    }

    @Test
    fun noteLinksHelper_accentInsensitiveRangesMatchVietnamese() {
        val text = "Danh sách Ghi chú Tiếng Việt hôm nay"
        val ranges = NoteLinksHelper.findAccentInsensitiveRanges(text, "ghi chu")
        assertEquals(1, ranges.size)
        assertEquals("Ghi chú", text.substring(ranges[0].first, ranges[0].last + 1))
    }

    @Test
    fun searchKey_includesChecklistTablesAndNotebookWhenUnlockedOnly() {
        val checklist = AppJson.encodeChecklist(listOf(ChecklistItem("1", "Mua bút mực", false)))
        val tables = AppJson.encodeTables(listOf(NoteTable("t1", listOf(listOf("Ngân sách", "500k")))))
        val key = SearchKey.forNote(
            title = "Ghi chú tuần",
            body = "Nội dung",
            locked = false,
            checklistJson = checklist,
            tablesJson = tables,
            notebook = "Công việc",
        )
        assertTrue(SearchKey.matches(key, SearchKey.normalize("bút mực")))
        assertTrue(SearchKey.matches(key, SearchKey.normalize("ngan sach")))
        assertTrue(SearchKey.matches(key, SearchKey.normalize("cong viec")))

        val lockedKey = SearchKey.forNote(
            title = "Ghi chú kín",
            body = "ciphertext",
            locked = true,
            checklistJson = checklist,
            tablesJson = tables,
            notebook = "Riêng tư",
        )
        assertTrue(SearchKey.matches(lockedKey, SearchKey.normalize("rieng tu")))
        assertFalse(SearchKey.matches(lockedKey, SearchKey.normalize("bút mực")))
        assertFalse(SearchKey.matches(lockedKey, SearchKey.normalize("ngan sach")))
    }

    @Test
    fun drawingDataAndBackupV5Fields_roundTripCleanly() {
        val drawing = SavedDrawingData(
            canvasWidth = 1080,
            canvasHeight = 1280,
            strokes = listOf(
                DrawingStrokeData(
                    points = listOf(DrawingPoint(10f, 20f), DrawingPoint(120f, 240f)),
                    colorArgb = 0xFF1E88E5.toInt(),
                    widthPx = 12f,
                    tool = DrawingTool.HIGHLIGHTER,
                ),
                DrawingStrokeData(
                    points = listOf(DrawingPoint(50f, 50f), DrawingPoint(200f, 200f)),
                    colorArgb = 0xFF8C3B2B.toInt(),
                    widthPx = 8f,
                    tool = DrawingTool.ARROW,
                ),
            ),
        )
        val encoded = AppJson.encodeDrawing(drawing)
        val decoded = AppJson.decodeDrawing(encoded)
        assertEquals(drawing, decoded)

        assertEquals(NotebookCoverStyle.MARBLE, NotebookCoverStyle.fromName("MARBLE"))
        assertEquals(NotebookCoverStyle.LEATHER, NotebookCoverStyle.fromName("UNKNOWN"))

        val payload = ExportPayload(
            notes = listOf(
                ExportBackupNote(
                    title = "Trang trí",
                    bookmarkColor = 3,
                    washiTape = 2,
                    sticker = "📌",
                ),
            ),
        )
        val json = AppJson.json.encodeToString(ExportPayload.serializer(), payload)
        val back = AppJson.json.decodeFromString(ExportPayload.serializer(), json)
        assertEquals(3, back.notes.first().bookmarkColor)
        assertEquals(2, back.notes.first().washiTape)
        assertEquals("📌", back.notes.first().sticker)
    }
}
