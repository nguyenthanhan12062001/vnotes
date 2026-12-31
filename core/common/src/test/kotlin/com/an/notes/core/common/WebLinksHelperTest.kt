package com.an.notes.core.common

import com.an.notes.core.common.rich.WebLinksHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebLinksHelperTest {

    @Test
    fun findLinks_detectsHttpHttpsWwwAndCommonDomains() {
        val text = "Xem https://vnexpress.net/tin-tuc?id=1, hoặc www.google.com và github.com/an/vnotes."
        val links = WebLinksHelper.findLinks(text)
        assertEquals(3, links.size)
        assertEquals("https://vnexpress.net/tin-tuc?id=1", links[0].url)
        assertEquals("https://www.google.com", links[1].url)
        assertEquals("https://github.com/an/vnotes", links[2].url)
    }

    @Test
    fun findLinks_respectsBalancedParenthesesAndStripsOuterPunctuation() {
        val text = "Tham khảo (https://en.wikipedia.org/wiki/Kotlin_(programming_language))."
        val links = WebLinksHelper.findLinks(text)
        assertEquals(1, links.size)
        assertEquals(
            "https://en.wikipedia.org/wiki/Kotlin_(programming_language)",
            links[0].url,
        )
    }

    @Test
    fun findLinks_ignoresEmailsVersionsFilenamesAndAbbreviations() {
        val text = "Liên hệ an@gmail.com, bản v1.2, tệp backup.json tại TP.HCM."
        val links = WebLinksHelper.findLinks(text)
        assertTrue(links.isEmpty())
    }

    @Test
    fun findLinks_ignoresUnsafeSchemes() {
        val text = "javascript:alert(1) file:///etc/passwd intent://scan/#Intent content://media/1"
        val links = WebLinksHelper.findLinks(text)
        assertTrue(links.isEmpty())
        assertNull(WebLinksHelper.normalizeSafeUrl("javascript:alert(1)"))
        assertNull(WebLinksHelper.normalizeSafeUrl("file:///etc/passwd"))
        assertNull(WebLinksHelper.normalizeSafeUrl("intent://scan"))
    }

    @Test
    fun findLinkAt_returnsMatchAtCursorInsideOrOnBoundary() {
        val text = "Mở https://kotlinlang.org ngay"
        val link = WebLinksHelper.findLinkAt(text, 5)
        assertEquals("https://kotlinlang.org", link?.url)
        assertNull(WebLinksHelper.findLinkAt(text, 0))
    }
}
