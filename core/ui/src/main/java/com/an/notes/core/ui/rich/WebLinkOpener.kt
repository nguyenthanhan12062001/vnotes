package com.an.notes.core.ui.rich

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import com.an.notes.core.common.rich.WebLinksHelper
import com.an.notes.core.ui.R

/**
 * Mở liên kết web an toàn bằng trình duyệt mặc định của thiết bị.
 * Chỉ chấp nhận `http://` hoặc `https://` sau khi qua [WebLinksHelper.normalizeSafeUrl].
 */
fun openWebLinkSafely(context: Context, rawUrl: String): Boolean {
    val safeUrl = WebLinksHelper.normalizeSafeUrl(rawUrl) ?: return false
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrElse {
        Toast.makeText(context, context.getString(R.string.core_error_no_browser), Toast.LENGTH_SHORT).show()
        false
    }
}

/**
 * [VisualTransformation] nhẹ giữ nguyên chỉ số 1:1 (OffsetMapping.Identity) để
 * tự động tô màu + gạch chân các liên kết web ngay trong các ô nhập văn bản đơn giản (như checklist).
 */
class WebLinkVisualTransformation(
    private val linkColor: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.length < 4) return TransformedText(text, OffsetMapping.Identity)
        val links = WebLinksHelper.findLinks(raw)
        if (links.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        val styled = buildAnnotatedString {
            append(raw)
            for (link in links) {
                addStyle(
                    SpanStyle(
                        color = linkColor,
                        textDecoration = TextDecoration.Underline,
                    ),
                    link.start,
                    link.end,
                )
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}
