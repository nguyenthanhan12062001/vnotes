package com.an.notes.core.common.rich

/** Một liên kết web được nhận diện tự động trong văn bản ghi chú. */
data class WebLinkMatch(
    val start: Int,
    val end: Int,
    val displayText: String,
    val url: String,
)

/**
 * Tiện ích thuần Kotlin nhận diện liên kết web (`http://`, `https://`, `www.`, tên miền phổ biến)
 * và chuẩn hoá URL an toàn để mở bằng trình duyệt. Chỉ chấp nhận `http`/`https`, từ chối mọi
 * scheme rủi ro như `javascript:`, `file:`, `content:`, `intent:`.
 */
object WebLinksHelper {

    private val LINK_REGEX = Regex(
        pattern = "(?:https?://[^\\s<>\"'\\u0000-\\u001F]+|www\\.[a-zA-Z0-9-]+(?:\\.[a-zA-Z0-9-]+)+(?:[:/?#][^\\s<>\"'\\u0000-\\u001F]*)?|(?:[a-zA-Z0-9-]+\\.)+(?:com|net|org|vn|edu|gov|io|dev|app|ai|me|co|info|tv|ly|gg|to|uk|us|jp|kr|de|fr|ca|au)(?:\\.[a-zA-Z]{2,})?(?![a-zA-Z0-9-])(?:[:/?#][^\\s<>\"'\\u0000-\\u001F]*)?)",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private val SAFE_HTTP_REGEX = Regex(
        pattern = "^https?://[a-zA-Z0-9.-]+(?:\\:\\d{1,5})?(?:[/?#].*)?$",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private val TRAILING_PUNCTUATION = setOf('.', ',', ';', ':', '!', '?', '\'', '"', '…', '»', '›')

    /** Tìm toàn bộ liên kết web hợp lệ trong [text] theo thứ tự xuất hiện. */
    fun findLinks(text: String): List<WebLinkMatch> {
        if (text.length < 4) return emptyList()
        val out = ArrayList<WebLinkMatch>()
        for (match in LINK_REGEX.findAll(text)) {
            val rawStart = match.range.first
            if (!hasValidBoundaryBefore(text, rawStart)) continue

            val trimmed = trimTrailingPunctuation(match.value)
            if (trimmed.isEmpty()) continue

            val url = normalizeSafeUrl(trimmed) ?: continue
            val end = rawStart + trimmed.length
            out.add(
                WebLinkMatch(
                    start = rawStart,
                    end = end,
                    displayText = trimmed,
                    url = url,
                ),
            )
        }
        return out
    }

    /** Tìm liên kết chứa vị trí con trỏ [offset] (tính cả đầu và cuối liên kết). */
    fun findLinkAt(text: String, offset: Int): WebLinkMatch? {
        if (offset < 0 || offset > text.length) return null
        return findLinks(text).firstOrNull { offset in it.start..it.end }
    }

    /** Chuẩn hoá thành URL `http://` hoặc `https://` hợp lệ, trả `null` nếu scheme không an toàn. */
    fun normalizeSafeUrl(raw: String): String? {
        val candidate = raw.trim()
        if (candidate.isEmpty() || candidate.any { it.isWhitespace() || it.code < 0x20 }) return null

        val lower = candidate.lowercase()
        val normalized = when {
            lower.startsWith("https://") -> "https://" + candidate.substring(8)
            lower.startsWith("http://") -> "http://" + candidate.substring(7)
            lower.contains("://") -> return null
            lower.startsWith("javascript:") ||
                lower.startsWith("file:") ||
                lower.startsWith("content:") ||
                lower.startsWith("intent:") ||
                lower.startsWith("data:") ||
                lower.startsWith("mailto:") ||
                lower.startsWith("tel:") -> return null
            else -> "https://$candidate"
        }

        if (!SAFE_HTTP_REGEX.matches(normalized)) return null
        val hostPart = normalized.substringAfter("://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
        if (hostPart.isEmpty() || !hostPart.contains('.') || hostPart.startsWith('.') || hostPart.endsWith('.')) {
            return null
        }
        return normalized
    }

    private fun hasValidBoundaryBefore(text: String, start: Int): Boolean {
        if (start <= 0) return true
        val prev = text[start - 1]
        return !prev.isLetterOrDigit() && prev != '_' && prev != '.' && prev != '/' && prev != ':' && prev != '@'
    }

    private fun trimTrailingPunctuation(raw: String): String {
        var end = raw.length
        while (end > 0) {
            val ch = raw[end - 1]
            if (ch in TRAILING_PUNCTUATION) {
                end--
                continue
            }
            if (ch == ')' || ch == ']' || ch == '}') {
                val open = when (ch) {
                    ')' -> '('
                    ']' -> '['
                    else -> '{'
                }
                val sub = raw.substring(0, end)
                val openCount = sub.count { it == open }
                val closeCount = sub.count { it == ch }
                if (closeCount > openCount) {
                    end--
                    continue
                }
            }
            break
        }
        return raw.substring(0, end)
    }
}
