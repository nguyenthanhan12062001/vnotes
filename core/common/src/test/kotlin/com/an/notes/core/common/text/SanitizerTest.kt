package com.an.notes.core.common.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kiểm thử biên bảo mật của lớp làm sạch dữ liệu.
 * Mọi input từ người dùng hoặc từ file import đều phải đi qua Sanitizer.
 */
class SanitizerTest {

    @Test
    fun title_removesControlCharacters() {
        val raw = "Hello\u0000\u0007\u001B[31mWorld"
        assertEquals("Hello[31mWorld", Sanitizer.title(raw))
    }

    @Test
    fun title_collapsesNewlinesAndTrims() {
        assertEquals("dong 1 dong 2", Sanitizer.title("  dong 1\r\ndong 2  "))
    }

    @Test
    fun title_truncatesToMaxLength() {
        val raw = "a".repeat(Sanitizer.MAX_TITLE + 50)
        assertEquals(Sanitizer.MAX_TITLE, Sanitizer.title(raw).length)
    }

    @Test
    fun body_keepsNewlinesAndTabs() {
        val raw = "line1\r\nline2\tindent"
        assertEquals("line1\nline2\tindent", Sanitizer.body(raw))
    }

    @Test
    fun body_isBounded() {
        val raw = "x".repeat(Sanitizer.MAX_BODY * 2)
        assertEquals(Sanitizer.MAX_BODY, Sanitizer.body(raw).length)
    }

    @Test
    fun body_stripsZeroWidthAndBom() {
        val raw = "\uFEFFabc\u200Bdef"
        assertEquals("abcdef", Sanitizer.body(raw))
    }

    @Test
    fun tag_returnsNullForBlankOrInvisibleInput() {
        assertNull(Sanitizer.tag(""))
        assertNull(Sanitizer.tag("   "))
        assertNull(Sanitizer.tag("\u200B\uFEFF"))
        assertNull(Sanitizer.tag("\u0000\u0001"))
    }

    @Test
    fun tag_isTrimmedAndBounded() {
        val long = "t".repeat(Sanitizer.MAX_TAG + 20)
        val tag = Sanitizer.tag("  $long  ")
        assertEquals(Sanitizer.MAX_TAG, tag!!.length)
    }

    @Test
    fun tags_deduplicatesCaseInsensitivelyAndLimits() {
        val raw = listOf("Work", "work", " WORK ", "", "\u200B", "a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k")
        val result = Sanitizer.tags(raw)
        assertEquals(1, result.count { it.equals("work", ignoreCase = true) })
        assertTrue(result.size <= Sanitizer.MAX_TAGS)
        assertFalse(result.any { it.isBlank() })
    }

    @Test
    fun itemText_isSingleLine() {
        assertEquals("mua sua", Sanitizer.itemText("mua\nsua"))
    }

    @Test
    fun sqlInjectionPayload_isStoredAsPlainTextNotExecuted() {
        // Không có SQL động trong app (Room dùng bind param), nhưng dữ liệu vẫn
        // phải được lưu nguyên văn để không làm mất nội dung người dùng.
        val payload = "'; DROP TABLE notes; --"
        assertEquals(payload, Sanitizer.title(payload))
    }
}
