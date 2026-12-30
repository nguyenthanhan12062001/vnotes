package com.an.notes.core.common.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownEditingTest {

    // ---------- Inline ----------

    @Test
    fun bold_wraps_selection_and_keeps_word_selected() {
        val r = MarkdownEditing.apply("hello world", 0, 5, FormatAction.BOLD)
        assertEquals("**hello** world", r.text)
        assertEquals(2, r.selectionStart)
        assertEquals(7, r.selectionEnd)
    }

    @Test
    fun bold_twice_removes_markers() {
        val first = MarkdownEditing.apply("hello world", 0, 5, FormatAction.BOLD)
        val second = MarkdownEditing.apply(first.text, first.selectionStart, first.selectionEnd, FormatAction.BOLD)
        assertEquals("hello world", second.text)
        assertEquals(0, second.selectionStart)
        assertEquals(5, second.selectionEnd)
    }

    @Test
    fun bold_with_collapsed_cursor_puts_caret_between_markers() {
        val r = MarkdownEditing.apply("abc", 1, 1, FormatAction.BOLD)
        assertEquals("a****bc", r.text)
        assertEquals(3, r.selectionStart)
        assertEquals(3, r.selectionEnd)
    }

    @Test
    fun italic_strike_code_wrap() {
        assertEquals("*x*", MarkdownEditing.apply("x", 0, 1, FormatAction.ITALIC).text)
        assertEquals("~~x~~", MarkdownEditing.apply("x", 0, 1, FormatAction.STRIKE).text)
        assertEquals("`x`", MarkdownEditing.apply("x", 0, 1, FormatAction.CODE).text)
    }

    // ---------- Tiêu đề / block ----------

    @Test
    fun heading_adds_and_toggles_off() {
        val on = MarkdownEditing.apply("hello", 0, 5, FormatAction.H1)
        assertEquals("# hello", on.text)

        val off = MarkdownEditing.apply(on.text, on.selectionStart, on.selectionEnd, FormatAction.H1)
        assertEquals("hello", off.text)
    }

    @Test
    fun heading_replaces_existing_level_instead_of_stacking() {
        val h1 = MarkdownEditing.apply("hello", 0, 5, FormatAction.H1)
        val h2 = MarkdownEditing.apply(h1.text, 0, h1.text.length, FormatAction.H2)
        assertEquals("## hello", h2.text)
        val h3 = MarkdownEditing.apply(h2.text, 0, h2.text.length, FormatAction.H3)
        assertEquals("### hello", h3.text)
    }

    @Test
    fun heading_applies_to_every_selected_line() {
        val r = MarkdownEditing.apply("a\nb", 0, 3, FormatAction.H2)
        assertEquals("## a\n## b", r.text)
    }

    @Test
    fun bullet_prefixes_non_empty_lines_only() {
        val r = MarkdownEditing.apply("a\n\nb", 0, 4, FormatAction.BULLET)
        assertEquals("- a\n\n- b", r.text)
    }

    @Test
    fun bullet_does_not_double_prefix() {
        val r = MarkdownEditing.apply("- a\n- b", 0, 7, FormatAction.BULLET)
        assertEquals("a\nb", r.text)
    }

    @Test
    fun quote_prefixes_and_toggles() {
        val on = MarkdownEditing.apply("quote", 0, 5, FormatAction.QUOTE)
        assertEquals("> quote", on.text)
        val off = MarkdownEditing.apply(on.text, 0, on.text.length, FormatAction.QUOTE)
        assertEquals("quote", off.text)
    }

    @Test
    fun checkbox_replaces_existing_bullet_marker() {
        val r = MarkdownEditing.apply("- item", 0, 6, FormatAction.CHECKBOX)
        assertEquals("- [ ] item", r.text)
    }

    @Test
    fun numbered_renumbers_and_toggles_off() {
        val on = MarkdownEditing.apply("a\nb\nc", 0, 5, FormatAction.NUMBERED)
        assertEquals("1. a\n2. b\n3. c", on.text)

        val off = MarkdownEditing.apply(on.text, 0, on.text.length, FormatAction.NUMBERED)
        assertEquals("a\nb\nc", off.text)
    }

    @Test
    fun divider_inserts_on_its_own_line() {
        val r = MarkdownEditing.apply("abc", 1, 1, FormatAction.DIVIDER)
        assertEquals("a\n---\nbc", r.text)
        assertEquals(6, r.selectionStart)
    }

    // ---------- Biên / an toàn ----------

    @Test
    fun selection_out_of_range_does_not_throw() {
        val r = MarkdownEditing.apply("abc", 99, 120, FormatAction.BOLD)
        assertTrue(r.selectionStart <= r.text.length)
        assertTrue(r.selectionEnd <= r.text.length)
    }

    @Test
    fun reversed_selection_is_normalised() {
        val r = MarkdownEditing.apply("hello", 5, 0, FormatAction.BOLD)
        assertEquals("**hello**", r.text)
    }

    @Test
    fun empty_text_never_throws() {
        FormatAction.entries.forEach { action ->
            val r = MarkdownEditing.apply("", 0, 0, action)
            assertTrue(r.selectionStart >= 0)
            assertTrue(r.selectionEnd >= r.selectionStart)
        }
    }

    @Test
    fun negative_selection_is_clamped() {
        val r = MarkdownEditing.apply("abc", -5, -1, FormatAction.ITALIC)
        assertEquals("**abc", r.text)
    }

    @Test
    fun result_never_exceeds_max_body_length() {
        val body = "x".repeat(Sanitizer.MAX_BODY)
        val r = MarkdownEditing.apply(body, 0, body.length, FormatAction.BOLD)
        assertEquals(Sanitizer.MAX_BODY, r.text.length)
        assertTrue(r.selectionStart in 0..r.text.length)
        assertTrue(r.selectionEnd in r.selectionStart..r.text.length)
    }
}
