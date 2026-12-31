package com.an.notes.core.ui.rich

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.rich.RichAlign
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.RichEditorEngine
import com.an.notes.core.common.rich.RichScript
import com.an.notes.core.common.rich.RichSpanStyle
import com.an.notes.core.common.rich.WebLinksHelper
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.ui.theme.AppFonts
import com.an.notes.core.ui.theme.calloutAccentColor
import kotlin.math.abs

/** Bảng màu đã resolve để dùng bên trong VisualTransformation (không gọi @Composable). */
data class RichStylePalette(
    val textColors: List<Color>,
    val highlightColors: List<Color>,
    val shadingColors: List<Color>,
    val codeBackground: Color,
    val codeTextColor: Color,
    val quoteColor: Color,
    val dividerColor: Color,
    val linkColor: Color = codeTextColor,
    val searchMatchColor: Color = Color(0x66FBBF24),
    val searchActiveColor: Color = Color(0xCCF59E0B),
)

/**
 * [VisualTransformation] giữ độ dài chuỗi 1:1 (OffsetMapping.Identity) để
 * bộ gõ tiếng Việt (Telex/VNI), con trỏ, copy/paste và chọn văn bản hoạt động
 * mượt mà tuyệt đối trong khi hiển thị:
 * - Căn lề **riêng từng đoạn** (Trái / Giữa / Phải / Đều)
 * - Thụt lề **riêng từng đoạn** + chừa lề cho bullet/số/checkbox
 * - Giãn dòng **riêng từng đoạn** (1.0x / 1.15x / 1.5x / 2.0x)
 * - Đậm, Nghiêng, Gạch chân, Gạch ngang, Code, Chỉ số trên/dưới, Phông chữ riêng theo vùng chọn,
 *   Giãn ký tự, Cỡ chữ, Màu chữ, Bút tô sáng và tô sáng kết quả Tìm kiếm **trực tiếp ngay khi gõ**.
 */
class RichTextVisualTransformation(
    private val document: RichDocument,
    private val palette: RichStylePalette,
    private val defaultFontFamily: FontFamily,
    private val baseLineHeightSp: Float = 26f,
    private val findMatches: List<IntRange> = emptyList(),
    private val activeMatchIndex: Int = -1,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) return TransformedText(text, OffsetMapping.Identity)

        val annotated = buildAnnotatedString {
            append(raw)

            // 1. Style cấp đoạn văn: Căn lề, Thụt lề, Giãn dòng, Heading/Quote/Code/Checklist.
            var lineStart = 0
            var pIdx = 0
            while (lineStart <= raw.length) {
                val nl = raw.indexOf('\n', lineStart)
                val lineEnd = if (nl < 0) raw.length else nl
                val pStyle = document.paragraphStyleAt(pIdx)

                val listGutterSp = when {
                    pStyle.blockType == RichBlockType.NUMBERED -> 26f
                    pStyle.blockType == RichBlockType.BULLET -> 18f
                    pStyle.blockType.isChecklist -> 26f
                    pStyle.blockType == RichBlockType.QUOTE -> 12f
                    pStyle.blockType.isCallout -> 10f
                    pStyle.leftBorderColor > 0 -> 10f
                    else -> 0f
                }
                val indentSp = pStyle.indent * 20f + listGutterSp
                val needsParagraphStyle = pStyle.align != RichAlign.LEFT ||
                    indentSp > 0f ||
                    abs(pStyle.lineSpacing - 1.0f) > 0.02f

                // Áp ParagraphStyle bao gồm cả '\n' nếu còn (không bao giờ thay đổi số ký tự).
                val pRangeEnd = if (nl >= 0) nl + 1 else raw.length
                if (needsParagraphStyle && pRangeEnd > lineStart) {
                    val computedLineHeight = if (abs(pStyle.lineSpacing - 1.0f) > 0.02f) {
                        (baseLineHeightSp * pStyle.lineSpacing).sp
                    } else {
                        TextUnit.Unspecified
                    }
                    addStyle(
                        ParagraphStyle(
                            textAlign = pStyle.align.toTextAlign(),
                            textIndent = if (indentSp > 0f) {
                                TextIndent(firstLine = indentSp.sp, restLine = indentSp.sp)
                            } else {
                                null
                            },
                            lineHeight = computedLineHeight,
                        ),
                        lineStart,
                        pRangeEnd,
                    )
                }

                if (lineEnd > lineStart) {
                    when (pStyle.blockType) {
                        RichBlockType.H1 -> addStyle(
                            SpanStyle(fontSize = 1.55.em, fontWeight = FontWeight.Bold),
                            lineStart,
                            lineEnd,
                        )
                        RichBlockType.H2 -> addStyle(
                            SpanStyle(fontSize = 1.32.em, fontWeight = FontWeight.Bold),
                            lineStart,
                            lineEnd,
                        )
                        RichBlockType.H3 -> addStyle(
                            SpanStyle(fontSize = 1.15.em, fontWeight = FontWeight.SemiBold),
                            lineStart,
                            lineEnd,
                        )
                        RichBlockType.QUOTE -> addStyle(
                            SpanStyle(fontStyle = FontStyle.Italic, color = palette.quoteColor),
                            lineStart,
                            lineEnd,
                        )
                        RichBlockType.CODE_BLOCK -> addStyle(
                            SpanStyle(
                                fontFamily = AppFonts.JetBrainsMono,
                                color = palette.codeTextColor,
                                fontSize = 0.92.em,
                            ),
                            lineStart,
                            lineEnd,
                        )
                        RichBlockType.CHECK_ON -> addStyle(
                            SpanStyle(
                                textDecoration = TextDecoration.LineThrough,
                                color = palette.quoteColor,
                            ),
                            lineStart,
                            lineEnd,
                        )
                        else -> Unit
                    }
                }
                if (nl < 0) break
                lineStart = nl + 1
                pIdx++
            }

            // 2. Style inline (SpanStyle 1:1).
            for (span in document.spans) {
                val s = span.start.coerceIn(0, raw.length)
                val e = span.end.coerceIn(0, raw.length)
                if (e <= s) continue
                addStyle(toComposeSpanStyle(span, palette, defaultFontFamily), s, e)
            }

            // 2b. Tự động nhận diện & tô màu + gạch chân liên kết web (bỏ qua khối code).
            var linkLineStart = 0
            var linkPIdx = 0
            while (linkLineStart <= raw.length) {
                val nl = raw.indexOf('\n', linkLineStart)
                val linkLineEnd = if (nl < 0) raw.length else nl
                val pStyle = document.paragraphStyleAt(linkPIdx)
                if (pStyle.blockType != RichBlockType.CODE_BLOCK && linkLineEnd > linkLineStart) {
                    val lineText = raw.substring(linkLineStart, linkLineEnd)
                    for (link in WebLinksHelper.findLinks(lineText)) {
                        val absStart = linkLineStart + link.start
                        val absEnd = linkLineStart + link.end
                        val overlapsCode = document.spans.any {
                            it.code && it.start < absEnd && it.end > absStart
                        }
                        if (!overlapsCode) {
                            addStyle(
                                SpanStyle(
                                    color = palette.linkColor,
                                    textDecoration = TextDecoration.Underline,
                                ),
                                absStart,
                                absEnd,
                            )
                        }
                    }
                }
                if (nl < 0) break
                linkLineStart = nl + 1
                linkPIdx++
            }

            // 3. Tô sáng kết quả Tìm & Thay thế (chỉ hiển thị tạm, không lưu vào document).
            findMatches.forEachIndexed { idx, range ->
                val s = range.first.coerceIn(0, raw.length)
                val e = (range.last + 1).coerceIn(s, raw.length)
                if (e > s) {
                    val isCurrent = idx == activeMatchIndex
                    addStyle(
                        SpanStyle(
                            background = if (isCurrent) palette.searchActiveColor else palette.searchMatchColor,
                        ),
                        s,
                        e,
                    )
                }
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}

private fun toComposeSpanStyle(
    span: RichSpanStyle,
    palette: RichStylePalette,
    defaultFontFamily: FontFamily,
): SpanStyle {
    val decorations = ArrayList<TextDecoration>(2)
    if (span.underline) decorations.add(TextDecoration.Underline)
    if (span.strikethrough) decorations.add(TextDecoration.LineThrough)
    val decoration = when (decorations.size) {
        0 -> null
        1 -> decorations[0]
        else -> TextDecoration.combine(decorations)
    }
    val fg = palette.textColors.getOrNull(span.textColor)?.takeIf { it != Color.Unspecified }
        ?: if (span.code) palette.codeTextColor else Color.Unspecified
    val bg = when {
        span.highlightColor > 0 -> palette.highlightColors.getOrNull(span.highlightColor) ?: Color.Unspecified
        span.code -> palette.codeBackground
        else -> Color.Unspecified
    }
    val resolvedFont = when {
        span.fontKey.isNotEmpty() -> NoteFont.fromName(span.fontKey)?.let { AppFonts.fontFamily(it) } ?: defaultFontFamily
        span.code -> AppFonts.JetBrainsMono
        else -> defaultFontFamily
    }
    val baselineShift = when (span.script) {
        RichScript.SUPERSCRIPT -> BaselineShift.Superscript
        RichScript.SUBSCRIPT -> BaselineShift.Subscript
        RichScript.NORMAL -> null
    }
    val effectiveSize = when {
        span.script != RichScript.NORMAL -> (span.sizeScale * 0.72f).coerceIn(0.6f, 1.8f).em
        abs(span.sizeScale - 1f) > 0.01f -> span.sizeScale.em
        else -> TextUnit.Unspecified
    }
    return SpanStyle(
        fontWeight = if (span.bold) FontWeight.Bold else null,
        fontStyle = if (span.italic) FontStyle.Italic else null,
        textDecoration = decoration,
        fontFamily = resolvedFont,
        fontSize = effectiveSize,
        color = fg,
        background = bg,
        baselineShift = baselineShift,
        letterSpacing = if (abs(span.letterSpacing) >= 0.005f) span.letterSpacing.em else TextUnit.Unspecified,
    )
}

fun RichAlign.toTextAlign(): TextAlign = when (this) {
    RichAlign.LEFT -> TextAlign.Start
    RichAlign.CENTER -> TextAlign.Center
    RichAlign.RIGHT -> TextAlign.End
    RichAlign.JUSTIFY -> TextAlign.Justify
}

/**
 * Bản xem trước kiểu Word/Notion đầy đủ:
 * - Căn lề, thụt lề, giãn dòng, tô nền đoạn, viền trái đoạn
 * - Chỉ số trên/dưới, phông chữ theo từng đoạn chữ, giãn ký tự
 * - Trích dẫn vạch màu, hộp Callout có icon, khối Code bo tròn, Divider sắc nét
 * - Checkbox có thể bấm tick trực tiếp
 */
@Composable
fun RichDocumentPreview(
    document: RichDocument,
    fontFamily: FontFamily,
    sizeMultiplier: Float,
    palette: RichStylePalette,
    onToggleCheckbox: ((Int) -> Unit)? = null,
    onOpenUrl: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val effectiveOpenUrl: (String) -> Unit = onOpenUrl ?: { url -> openWebLinkSafely(context, url) }
    val lines = document.text.split("\n")
    val baseSize = (16f * sizeMultiplier).sp
    val baseLineHeightSp = 25f * sizeMultiplier

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        var offset = 0
        lines.forEachIndexed { pIdx, line ->
            val lineStart = offset
            val lineEnd = lineStart + line.length
            offset = lineEnd + 1

            val pStyle = document.paragraphStyleAt(pIdx)
            val indentDp = (pStyle.indent * 20).dp
            val lineHeight = (baseLineHeightSp * pStyle.lineSpacing).sp
            val lineAnnotated = sliceAnnotated(
                line = line,
                lineStart = lineStart,
                lineEnd = lineEnd,
                spans = document.spans,
                palette = palette,
                defaultFontFamily = fontFamily,
                checked = pStyle.blockType == RichBlockType.CHECK_ON,
                quoteColor = palette.quoteColor,
                enableLinks = pStyle.blockType != RichBlockType.CODE_BLOCK,
                onOpenUrl = effectiveOpenUrl,
            )
            val align = pStyle.align.toTextAlign()
            val shadingBg = palette.shadingColors.getOrNull(pStyle.shadingColor) ?: Color.Transparent
            val borderColor = if (pStyle.leftBorderColor > 0) {
                palette.textColors.getOrNull(pStyle.leftBorderColor)?.takeIf { it != Color.Unspecified }
                    ?: MaterialTheme.colorScheme.primary
            } else {
                Color.Transparent
            }

            val wrapModifier = Modifier
                .fillMaxWidth()
                .padding(start = indentDp)
                .then(
                    if (shadingBg != Color.Transparent || borderColor != Color.Transparent) {
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(shadingBg)
                            .then(
                                if (borderColor != Color.Transparent) {
                                    Modifier.drawBehind {
                                        drawLine(
                                            color = borderColor,
                                            start = Offset(0f, 0f),
                                            end = Offset(0f, size.height),
                                            strokeWidth = 3.5.dp.toPx(),
                                        )
                                    }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(
                                start = if (borderColor != Color.Transparent) 12.dp else 8.dp,
                                end = 8.dp,
                                top = 4.dp,
                                bottom = 4.dp,
                            )
                    } else {
                        Modifier
                    },
                )

            Box(modifier = wrapModifier) {
                when (pStyle.blockType) {
                    RichBlockType.DIVIDER -> {
                        HorizontalDivider(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            thickness = 1.5.dp,
                            color = palette.dividerColor,
                        )
                    }
                    RichBlockType.H1 -> Text(
                        text = lineAnnotated,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = fontFamily,
                            fontSize = (26f * sizeMultiplier).sp,
                            lineHeight = (34f * sizeMultiplier * pStyle.lineSpacing).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        textAlign = align,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp),
                    )
                    RichBlockType.H2 -> Text(
                        text = lineAnnotated,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = fontFamily,
                            fontSize = (22f * sizeMultiplier).sp,
                            lineHeight = (30f * sizeMultiplier * pStyle.lineSpacing).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        textAlign = align,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp),
                    )
                    RichBlockType.H3 -> Text(
                        text = lineAnnotated,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = fontFamily,
                            fontSize = (18.5f * sizeMultiplier).sp,
                            lineHeight = (26f * sizeMultiplier * pStyle.lineSpacing).sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        textAlign = align,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                    RichBlockType.QUOTE -> {
                        val accent = if (borderColor != Color.Transparent) borderColor else MaterialTheme.colorScheme.primary
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 2.dp)
                                .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f))
                                .drawBehind {
                                    drawLine(
                                        color = accent,
                                        start = Offset(0f, 0f),
                                        end = Offset(0f, size.height),
                                        strokeWidth = 4.dp.toPx(),
                                    )
                                }
                                .padding(start = 14.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        ) {
                            Text(
                                text = lineAnnotated,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = fontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = baseSize,
                                    lineHeight = lineHeight,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                textAlign = align,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    RichBlockType.CALLOUT_NOTE,
                    RichBlockType.CALLOUT_TIP,
                    RichBlockType.CALLOUT_WARN -> {
                        val accent = calloutAccentColor(pStyle.blockType)
                        val icon = when (pStyle.blockType) {
                            RichBlockType.CALLOUT_TIP -> Icons.Default.Lightbulb
                            RichBlockType.CALLOUT_WARN -> Icons.Default.WarningAmber
                            else -> Icons.Default.Info
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp, bottom = 2.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.13f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = lineAnnotated,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = fontFamily,
                                        fontSize = baseSize,
                                        lineHeight = lineHeight,
                                    ),
                                    textAlign = align,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    RichBlockType.CODE_BLOCK -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = palette.codeBackground,
                        ) {
                            Text(
                                text = line.ifEmpty { " " },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = AppFonts.JetBrainsMono,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    color = palette.codeTextColor,
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                    RichBlockType.BULLET -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = if (pStyle.indent % 2 == 1) "◦" else "•",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = baseSize,
                                lineHeight = lineHeight,
                            ),
                            modifier = Modifier.width(20.dp),
                        )
                        Text(
                            text = lineAnnotated,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = fontFamily,
                                fontSize = baseSize,
                                lineHeight = lineHeight,
                            ),
                            textAlign = align,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    RichBlockType.NUMBERED -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        val number = RichEditorEngine.numberedIndexAt(document, pIdx)
                        Text(
                            text = "$number.",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = baseSize,
                                lineHeight = lineHeight,
                            ),
                            modifier = Modifier.width(28.dp),
                        )
                        Text(
                            text = lineAnnotated,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = fontFamily,
                                fontSize = baseSize,
                                lineHeight = lineHeight,
                            ),
                            textAlign = align,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    RichBlockType.CHECK_OFF,
                    RichBlockType.CHECK_ON -> {
                        val checked = pStyle.blockType == RichBlockType.CHECK_ON
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (onToggleCheckbox != null) {
                                        Modifier.clickable { onToggleCheckbox(pIdx) }
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = lineAnnotated,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = fontFamily,
                                    fontSize = baseSize,
                                    lineHeight = lineHeight,
                                ),
                                textAlign = align,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    RichBlockType.BODY -> {
                        if (line.isEmpty()) {
                            Spacer(Modifier.height(6.dp))
                        } else {
                            Text(
                                text = lineAnnotated,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = fontFamily,
                                    fontSize = baseSize,
                                    lineHeight = lineHeight,
                                ),
                                textAlign = align,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun sliceAnnotated(
    line: String,
    lineStart: Int,
    lineEnd: Int,
    spans: List<RichSpanStyle>,
    palette: RichStylePalette,
    defaultFontFamily: FontFamily,
    checked: Boolean,
    quoteColor: Color,
    enableLinks: Boolean = true,
    onOpenUrl: ((String) -> Unit)? = null,
): AnnotatedString = buildAnnotatedString {
    append(line)
    if (checked && line.isNotEmpty()) {
        addStyle(
            SpanStyle(textDecoration = TextDecoration.LineThrough, color = quoteColor),
            0,
            line.length,
        )
    }
    for (span in spans) {
        if (span.end <= lineStart || span.start >= lineEnd) continue
        val s = (span.start - lineStart).coerceIn(0, line.length)
        val e = (span.end - lineStart).coerceIn(0, line.length)
        if (e > s) {
            addStyle(toComposeSpanStyle(span, palette, defaultFontFamily), s, e)
        }
    }
    if (enableLinks && line.length >= 4) {
        for (link in WebLinksHelper.findLinks(line)) {
            val absStart = lineStart + link.start
            val absEnd = lineStart + link.end
            val overlapsCode = spans.any { it.code && it.start < absEnd && it.end > absStart }
            if (overlapsCode) continue
            addLink(
                LinkAnnotation.Url(
                    url = link.url,
                    styles = TextLinkStyles(
                        style = SpanStyle(
                            color = palette.linkColor,
                            textDecoration = TextDecoration.Underline,
                        ),
                    ),
                    linkInteractionListener = {
                        onOpenUrl?.invoke(link.url)
                    },
                ),
                start = link.start,
                end = link.end,
            )
        }
    }
}
