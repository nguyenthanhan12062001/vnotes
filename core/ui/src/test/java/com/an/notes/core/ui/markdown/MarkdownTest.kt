package com.an.notes.core.ui.markdown

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTest {

    private val codeBg = Color.LightGray

    @Test
    fun headings_applyExpectedScaleAndBold() {
        val h1 = markdownToAnnotatedString("# Title", codeBg)
        assertEquals("Title", h1.text)
        assertTrue(h1.spanStyles.any { it.item.fontSize == 1.45f.em && it.item.fontWeight == FontWeight.Bold })

        val h2 = markdownToAnnotatedString("## Sub", codeBg)
        assertEquals("Sub", h2.text)
        assertTrue(h2.spanStyles.any { it.item.fontSize == 1.25f.em })

        val h3 = markdownToAnnotatedString("### Small", codeBg)
        assertEquals("Small", h3.text)
        assertTrue(h3.spanStyles.any { it.item.fontSize == 1.1f.em })
    }

    @Test
    fun inlineFormatting_rendersBoldItalicStrikeAndCode() {
        val result = markdownToAnnotatedString("**bold** *italic* ~~gone~~ `code`", codeBg)
        assertEquals("bold italic gone code", result.text)
        assertTrue(result.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(result.spanStyles.any { it.item.fontStyle == FontStyle.Italic })
        assertTrue(result.spanStyles.any { it.item.textDecoration == TextDecoration.LineThrough })
        assertTrue(result.spanStyles.any { it.item.fontFamily == FontFamily.Monospace && it.item.background == codeBg })
    }

    @Test
    fun codeBlock_appliesMonospaceAndIgnoresMarkdownInside() {
        val src = "```\n**not bold**\n```"
        val result = markdownToAnnotatedString(src, codeBg)
        assertTrue(result.text.contains("**not bold**"))
        assertTrue(result.spanStyles.any { it.item.fontFamily == FontFamily.Monospace })
        assertFalse(result.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
    }

    @Test
    fun listsCheckboxesQuotesAndDivider_renderExpectedGlyphs() {
        val src = """
            - [x] Done
            - [X] Done2
            - [ ] Todo
            - Bullet
            * Star
            1. First
            > Quote
            ---
        """.trimIndent()
        val result = markdownToAnnotatedString(src, codeBg)
        assertTrue(result.text.contains("☑ Done"))
        assertTrue(result.text.contains("☑ Done2"))
        assertTrue(result.text.contains("☐ Todo"))
        assertTrue(result.text.contains("• Bullet"))
        assertTrue(result.text.contains("• Star"))
        assertTrue(result.text.contains("1. First"))
        assertTrue(result.text.contains("Quote"))
        assertTrue(result.text.contains("────────────"))
    }

    @Test
    fun crlfAndUnclosedMarkers_areHandledSafely() {
        val result = markdownToAnnotatedString("a\r\n*unclosed ~~also `code", codeBg)
        assertEquals("a\n*unclosed ~~also `code", result.text)
    }

    @Test
    fun markdown_neverCreatesClickableOrLinkAnnotations() {
        val result = markdownToAnnotatedString("[click](https://evil.example) https://evil.example", codeBg)
        assertTrue(result.getLinkAnnotations(0, result.length).isEmpty())
        assertTrue(result.getStringAnnotations(0, result.length).isEmpty())
    }
}
