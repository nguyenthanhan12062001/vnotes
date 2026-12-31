package com.an.notes.core.common.text

import com.an.notes.core.common.model.NoteTable
import com.an.notes.core.common.rich.NoteLinkCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class SmartEnginesTest {

    @Test
    fun markdownDetector_detectsMarkdownAndTogglesTasksWithoutAlteringSource() {
        val sample = """
            # Architecture Plan
            
            - [ ] Build parser
            - [x] Verify tests
            
            ```kotlin
            val x = 1
            ```
        """.trimIndent()

        assertTrue(MarkdownDetector.looksLikeMarkdown(sample))
        val blocks = MarkdownDetector.parseBlocks(sample)
        assertTrue(blocks.any { it is MarkdownBlock.Heading && it.level == 1 })
        assertTrue(blocks.any { it is MarkdownBlock.FencedCode && it.language == "kotlin" })
        assertTrue(blocks.any { it is MarkdownBlock.TaskItem && !it.checked })

        val toggled = MarkdownDetector.toggleTaskAtLine(sample, 2)
        assertTrue(toggled.contains("- [x] Build parser"))
        assertFalse(MarkdownDetector.looksLikeMarkdown("Chỉ là một đoạn văn bản thường không có cú pháp."))
    }

    @Test
    fun smartTextAnalyzer_extractsNaturalReminderAndCursorTriggers() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val rem = SmartTextAnalyzer.extractSuggestedReminder("Ngày mai 9:30 họp với team", cal.timeInMillis)
        assertNotNull(rem)
        assertEquals(9, rem!!.hour)
        assertEquals(30, rem.minute)

        val wiki = SmartTextAnalyzer.detectCursorTrigger("Xem lại [[Kế ho", 15)
        assertTrue(wiki is CursorAutocomplete.WikiLink && wiki.query == "Kế ho")

        val tag = SmartTextAnalyzer.detectCursorTrigger("Ghi chú #công", 13)
        assertTrue(tag is CursorAutocomplete.Tag && tag.query == "công")
    }

    @Test
    fun smartTextAnalyzer_computesTableStatsDiffAndSmartSearch() {
        val table = NoteTable(
            id = "t1",
            rows = listOf(
                listOf("Mục", "Số tiền"),
                listOf("Điện", "450k"),
                listOf("Nước", "150k"),
            ),
            hasHeader = true,
        )
        val stats = SmartTextAnalyzer.summarizeTableColumns(table)
        assertEquals(0, stats[0].numericCount)
        assertEquals(2, stats[1].numericCount)
        assertEquals(600_000.0, stats[1].sum, 0.01)

        val parsed = SmartTextAnalyzer.parseSmartSearchQuery("has:ảnh chưa xong kotlin")
        assertTrue(parsed.requireImage)
        assertTrue(parsed.requireChecklist)
        assertTrue(parsed.requireUndone)
        assertEquals("kotlin", parsed.textQuery)

        val diff = SmartTextAnalyzer.computeLineDiff("a\nb", "a\nc")
        assertTrue(diff.any { it.kind == DiffLineKind.REMOVED && it.text == "b" })
        assertTrue(diff.any { it.kind == DiffLineKind.ADDED && it.text == "c" })

        val related = SmartTextAnalyzer.findRelatedNotes(
            currentId = 1L,
            currentTitle = "Kotlin Coroutines",
            currentPlainBody = "Flow state management in Android",
            candidates = listOf(
                NoteLinkCandidate(2L, "Android Flow Notes", "Kotlin state flow guide", locked = false),
                NoteLinkCandidate(3L, "Secret", "Kotlin flow", locked = true),
            ),
        )
        assertEquals(listOf(2L), related.map { it.id })
    }
}
