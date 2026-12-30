package com.an.notes.core.common.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchKeyTest {

    @Test
    fun normalize_removesVietnameseDiacritics() {
        assertEquals("ghi chu tieng viet", SearchKey.normalize("Ghi chú tiếng Việt"))
    }

    @Test
    fun normalize_maps_d_with_stroke() {
        assertEquals("di hoc", SearchKey.normalize("Đi học"))
        assertEquals("dang", SearchKey.normalize("đang"))
    }

    @Test
    fun normalize_isCaseInsensitive() {
        assertEquals(SearchKey.normalize("ABC"), SearchKey.normalize("abc"))
    }

    @Test
    fun normalize_handlesDecomposedInput() {
        // "ệ" dạng tổ hợp (e + dấu nặng + dấu mũ) phải cho cùng kết quả với dạng dựng sẵn.
        val composed = "Việt"
        val decomposed = java.text.Normalizer.normalize(composed, java.text.Normalizer.Form.NFD)
        assertEquals(SearchKey.normalize(composed), SearchKey.normalize(decomposed))
        assertEquals("viet", SearchKey.normalize(decomposed))
    }

    @Test
    fun normalize_collapsesWhitespaceAndTrims() {
        assertEquals("a b c", SearchKey.normalize("  a \n\t b   c  "))
    }

    @Test
    fun normalize_emptyStaysEmpty() {
        assertEquals("", SearchKey.normalize(""))
        assertEquals("", SearchKey.normalize("   "))
    }

    @Test
    fun normalize_truncatesToMaxLength() {
        val long = "a".repeat(SearchKey.MAX_LENGTH + 500)
        assertEquals(SearchKey.MAX_LENGTH, SearchKey.normalize(long).length)
    }

    @Test
    fun forNote_includesBodyWhenUnlocked() {
        val key = SearchKey.forNote("Tiêu đề", "Nội dung", locked = false)
        assertEquals("tieu de noi dung", key)
    }

    @Test
    fun forNote_ignoresBodyWhenLocked() {
        val key = SearchKey.forNote("Tiêu đề", "v1:iv:ciphertext", locked = true)
        assertEquals("tieu de", key)
        assertFalse(key.contains("ciphertext"))
    }

    @Test
    fun matches_findsUndiacriticizedQuery() {
        val key = SearchKey.forNote("Ghi chú họp", "Nội dung cuộc họp", locked = false)
        assertTrue(SearchKey.matches(key, SearchKey.normalize("ghi chu hop")))
        assertTrue(SearchKey.matches(key, SearchKey.normalize("cuoc hop")))
        assertFalse(SearchKey.matches(key, SearchKey.normalize("khong co")))
    }

    @Test
    fun matches_emptyNeedleMatchesEverything() {
        assertTrue(SearchKey.matches("bat ky", ""))
    }
}
