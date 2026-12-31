package com.an.notes.core.common.rich

import com.an.notes.core.common.text.SearchKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RichDocumentTest {

    @Test
    fun plainText_isStoredDirectlyWithoutJsonPrefix() {
        val doc = RichDocument(text = "Ghi chú tiếng Việt đơn giản")
        val encoded = RichDocumentCodec.encode(doc)
        assertEquals("Ghi chú tiếng Việt đơn giản", encoded)
        assertFalse(RichDocumentCodec.isEncoded(encoded))
    }

    @Test
    fun richDocument_roundTripsAllWordStylesAndParagraphs() {
        val doc = RichDocument(
            text = "Tiêu đề\nĐoạn văn đậm màu tô sáng\nMục cần làm",
            spans = listOf(
                RichSpanStyle(
                    start = 8,
                    end = 16,
                    bold = true,
                    italic = true,
                    underline = true,
                    strikethrough = true,
                    textColor = 6,
                    highlightColor = 1,
                    sizeScale = 1.18f,
                ),
            ),
            paragraphs = listOf(
                RichParagraphStyle(align = RichAlign.CENTER, blockType = RichBlockType.H1),
                RichParagraphStyle(align = RichAlign.JUSTIFY, blockType = RichBlockType.CALLOUT_TIP, indent = 2),
                RichParagraphStyle(blockType = RichBlockType.CHECK_ON),
            ),
        )
        val encoded = RichDocumentCodec.encode(doc)
        assertTrue(RichDocumentCodec.isEncoded(encoded))
        val decoded = RichDocumentCodec.decode(encoded)
        assertEquals(doc.text, decoded.text)
        assertEquals(1, decoded.spans.size)
        assertEquals(6, decoded.spans.first().textColor)
        assertEquals(1, decoded.spans.first().highlightColor)
        assertTrue(decoded.spans.first().underline)
        assertEquals(RichAlign.CENTER, decoded.paragraphStyleAt(0).align)
        assertEquals(RichBlockType.H1, decoded.paragraphStyleAt(0).blockType)
        assertEquals(RichBlockType.CALLOUT_TIP, decoded.paragraphStyleAt(1).blockType)
        assertEquals(2, decoded.paragraphStyleAt(1).indent)
        assertEquals(RichBlockType.CHECK_ON, decoded.paragraphStyleAt(2).blockType)
    }

    @Test
    fun searchKey_ignoresRichJsonMetadataKeys() {
        val doc = RichDocument(
            text = "Họp dự án thứ hai",
            spans = listOf(RichSpanStyle(0, 3, bold = true, highlightColor = 2)),
            paragraphs = listOf(RichParagraphStyle(blockType = RichBlockType.CALLOUT_WARN)),
        )
        val encoded = RichDocumentCodec.encode(doc)
        val key = SearchKey.forNote("Lịch", encoded, locked = false)
        assertTrue(key.contains("hop du an thu hai"))
        assertFalse(key.contains("highlightcolor"))
        assertFalse(key.contains("callout_warn"))
    }

    @Test
    fun legacyMarkdown_upgradesCleanlyToRichDocument() {
        val md = "# Tiêu đề\n**Đậm** và *nghiêng* cùng ~~gạch~~ và ==nổi bật==\n- [x] Xong"
        val doc = RichDocumentCodec.decode(md)
        assertEquals("Tiêu đề\nĐậm và nghiêng cùng gạch và nổi bật\nXong", doc.text)
        assertEquals(RichBlockType.H1, doc.paragraphStyleAt(0).blockType)
        assertEquals(RichBlockType.CHECK_ON, doc.paragraphStyleAt(2).blockType)
        assertTrue(doc.spans.any { it.bold })
        assertTrue(doc.spans.any { it.italic })
        assertTrue(doc.spans.any { it.strikethrough })
        assertTrue(doc.spans.any { it.highlightColor == 1 })
    }

    @Test
    fun applyTextChange_shiftsSpansAndExitsEmptyListOnEnter() {
        val start = RichDocument(
            text = "Xin chào bạn",
            spans = listOf(RichSpanStyle(4, 8, bold = true)),
        )
        val shifted = RichEditorEngine.applyTextChange(
            oldDoc = start,
            newText = "Ồ! Xin chào bạn",
            newSelStart = 3,
            newSelEnd = 3,
            activeTypingStyle = InlineStyleMask(),
        ).document
        assertEquals(7, shifted.spans.first().start)
        assertEquals(11, shifted.spans.first().end)
        assertTrue(shifted.spans.first().bold)

        val listDoc = RichDocument(
            text = "Mục 1\n",
            paragraphs = listOf(
                RichParagraphStyle(blockType = RichBlockType.BULLET),
                RichParagraphStyle(blockType = RichBlockType.BULLET),
            ),
        )
        val exited = RichEditorEngine.applyTextChange(
            oldDoc = listDoc,
            newText = "Mục 1\n\n",
            newSelStart = 7,
            newSelEnd = 7,
            activeTypingStyle = InlineStyleMask(),
        )
        assertEquals("Mục 1\n", exited.document.text)
        assertEquals(RichBlockType.BODY, exited.document.paragraphStyleAt(1).blockType)
    }

    @Test
    fun toggleAndClearFormatting_workAsExpected() {
        val doc = RichDocument(text = "Xin chào Việt Nam")
        val bolded = RichEditorEngine.toggleInlineFlag(
            doc, 4, 8, { it.bold }, { s, v -> s.copy(bold = v) },
        )
        assertTrue(bolded.spans.single().bold)
        val unbolded = RichEditorEngine.toggleInlineFlag(
            bolded, 4, 8, { it.bold }, { s, v -> s.copy(bold = v) },
        )
        assertTrue(unbolded.spans.isEmpty())

        val cleared = RichEditorEngine.clearFormatting(bolded, 0, bolded.text.length)
        assertTrue(cleared.isPlain())
    }

    @Test
    fun advancedWordStyles_roundTripCleanly() {
        val doc = RichDocument(
            text = "H2O và x2\nĐoạn có nền và viền",
            spans = listOf(
                RichSpanStyle(
                    start = 1,
                    end = 2,
                    script = RichScript.SUBSCRIPT,
                    fontKey = "PATRICK_HAND",
                    letterSpacing = 0.05f,
                    textColor = 10,
                    highlightColor = 7,
                ),
                RichSpanStyle(
                    start = 8,
                    end = 9,
                    script = RichScript.SUPERSCRIPT,
                ),
            ),
            paragraphs = listOf(
                RichParagraphStyle(lineSpacing = 1.5f),
                RichParagraphStyle(shadingColor = 3, leftBorderColor = 8, lineSpacing = 2.0f),
            ),
        )
        val encoded = RichDocumentCodec.encode(doc)
        val decoded = RichDocumentCodec.decode(encoded)
        assertEquals(RichScript.SUBSCRIPT, decoded.spans[0].script)
        assertEquals("PATRICK_HAND", decoded.spans[0].fontKey)
        assertEquals(0.05f, decoded.spans[0].letterSpacing, 0.001f)
        assertEquals(10, decoded.spans[0].textColor)
        assertEquals(7, decoded.spans[0].highlightColor)
        assertEquals(RichScript.SUPERSCRIPT, decoded.spans[1].script)
        assertEquals(1.5f, decoded.paragraphStyleAt(0).lineSpacing, 0.01f)
        assertEquals(3, decoded.paragraphStyleAt(1).shadingColor)
        assertEquals(8, decoded.paragraphStyleAt(1).leftBorderColor)
        assertEquals(2.0f, decoded.paragraphStyleAt(1).lineSpacing, 0.01f)
    }

    @Test
    fun caseTransform_insert_painter_and_findReplace_work() {
        val doc = RichDocument(
            text = "xin chào việt nam. chào bạn!",
            spans = listOf(RichSpanStyle(0, 8, bold = true, textColor = 6)),
        )
        val titled = RichEditorEngine.transformCase(doc, 0, 17, RichCase.TITLE)
        assertTrue(titled.document.text.startsWith("Xin Chào Việt Nam"))
        assertTrue(titled.document.spans.first().bold)

        val upper = RichEditorEngine.transformCase(doc, 0, 3, RichCase.UPPER)
        assertTrue(upper.document.text.startsWith("XIN"))

        val inserted = RichEditorEngine.insertTextAt(doc, 8, 8, " ★")
        assertEquals("xin chào ★ việt nam. chào bạn!", inserted.document.text)

        val mask = RichEditorEngine.activeInlineStyle(doc, 0, 3)
        val painted = RichEditorEngine.applyInlineMask(doc, 19, 23, mask)
        assertTrue(painted.spans.any { it.start == 19 && it.end == 23 && it.bold && it.textColor == 6 })

        val matches = RichEditorEngine.findMatches(doc.text, "chào")
        assertEquals(2, matches.size)
        val (replaced, count) = RichEditorEngine.replaceAll(doc, "chào", "tạm biệt")
        assertEquals(2, count)
        assertFalse(replaced.text.contains("chào"))
        assertTrue(replaced.text.contains("tạm biệt"))
    }
}
