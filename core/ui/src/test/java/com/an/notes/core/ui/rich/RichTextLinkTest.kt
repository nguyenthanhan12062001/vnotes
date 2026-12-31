package com.an.notes.core.ui.rich

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.style.TextDecoration
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.RichParagraphStyle
import com.an.notes.core.common.rich.RichSpanStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RichTextLinkTest {

    private val palette = RichStylePalette(
        textColors = List(RichDocument.TEXT_COLOR_COUNT) { Color.Unspecified },
        highlightColors = List(RichDocument.HIGHLIGHT_COLOR_COUNT) { Color.Unspecified },
        shadingColors = List(RichDocument.SHADING_COLOR_COUNT) { Color.Transparent },
        codeBackground = Color.LightGray,
        codeTextColor = Color.DarkGray,
        quoteColor = Color.Gray,
        dividerColor = Color.Gray,
        linkColor = Color.Blue,
    )

    @Test
    fun visualTransformation_highlightsLinksAndKeepsIdentityMapping() {
        val text = "Xem https://vnexpress.net nhé"
        val doc = RichDocument(text = text)
        val vt = RichTextVisualTransformation(
            document = doc,
            palette = palette,
            defaultFontFamily = FontFamily.Default,
        )
        val transformed = vt.filter(AnnotatedString(text))
        assertEquals(OffsetMapping.Identity, transformed.offsetMapping)
        assertEquals(text, transformed.text.text)
        assertTrue(
            transformed.text.spanStyles.any {
                it.item.color == Color.Blue && it.item.textDecoration == TextDecoration.Underline
            },
        )
    }

    @Test
    fun visualTransformation_skipsCodeBlocks() {
        val text = "https://example.com"
        val doc = RichDocument(
            text = text,
            paragraphs = listOf(RichParagraphStyle(blockType = RichBlockType.CODE_BLOCK)),
        )
        val vt = RichTextVisualTransformation(
            document = doc,
            palette = palette,
            defaultFontFamily = FontFamily.Default,
        )
        val transformed = vt.filter(AnnotatedString(text))
        assertTrue(transformed.text.spanStyles.none { it.item.color == Color.Blue })
    }

    @Test
    fun sliceAnnotated_attachesClickableLinkAnnotationOutsideInlineCode() {
        val line = "Đọc www.kotlinlang.org hoặc `https://code.local`"
        val codeStart = line.indexOf("https://code.local")
        val codeEnd = codeStart + "https://code.local".length
        val result = sliceAnnotated(
            line = line,
            lineStart = 0,
            lineEnd = line.length,
            spans = listOf(RichSpanStyle(start = codeStart, end = codeEnd, code = true)),
            palette = palette,
            defaultFontFamily = FontFamily.Default,
            checked = false,
            quoteColor = Color.Gray,
            enableLinks = true,
            onOpenUrl = {},
        )
        val links = result.getLinkAnnotations(0, result.length)
        assertEquals(1, links.size)
        val urlAnnotation = links.single().item as LinkAnnotation.Url
        assertEquals("https://www.kotlinlang.org", urlAnnotation.url)
    }
}
