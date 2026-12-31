package com.an.notes.feature.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.text.MarkdownBlock
import com.an.notes.core.common.text.MarkdownDetector
import com.an.notes.core.ui.rich.openWebLinkSafely

/**
 * Bộ hiển thị Markdown (Render) thuần Compose, hoàn toàn offline:
 * - Tiêu đề H1–H6, danh sách bullet & số, checkbox `- [ ]` chạm để đánh dấu trực tiếp vào nguồn `.md`.
 * - Khối code (```) có nhãn ngôn ngữ & nút sao chép nhanh.
 * - Bảng Markdown, trích dẫn `>`, đường kẻ ngang `---`, định dạng nội dòng (**đậm**, *nghiêng*, `code`, ~~gạch~~, `[text](url)`).
 */
@Composable
fun MarkdownPreviewPane(
    markdown: String,
    fontFamily: FontFamily,
    fontScale: Float,
    onToggleTaskLine: (Int) -> Unit,
    onSwitchToSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val blocks = remember(markdown) { MarkdownDetector.parseBlocks(markdown) }
    val primary = MaterialTheme.colorScheme.primary
    val codeBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val copiedToast = stringResource(R.string.editor_md_code_copied)

    if (blocks.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onSwitchToSource)
                .padding(vertical = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.editor_md_source_hint),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = fontFamily,
                    fontSize = (16f * fontScale).sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("markdown_preview_pane"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val scale = when (block.level) {
                        1 -> 1.5f
                        2 -> 1.32f
                        3 -> 1.18f
                        else -> 1.06f
                    }
                    Text(
                        text = buildMarkdownInline(block.text, primary, codeBg) { url ->
                            openWebLinkSafely(context, url)
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = fontFamily,
                            fontSize = (16f * fontScale * scale).sp,
                            lineHeight = (24f * fontScale * scale).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        modifier = Modifier.padding(top = if (block.level <= 2) 6.dp else 2.dp),
                    )
                }

                is MarkdownBlock.FencedCode -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = block.language.ifBlank { "code" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("code", block.code))
                                        Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = stringResource(R.string.editor_md_copy_code),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = (13.5f * fontScale).sp,
                                    lineHeight = (20f * fontScale).sp,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            )
                        }
                    }
                }

                is MarkdownBlock.Quote -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = primary.copy(alpha = 0.06f),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(24.dp)
                                    .align(Alignment.CenterVertically)
                                    .background(primary.copy(alpha = 0.7f)),
                            )
                            Text(
                                text = buildMarkdownInline(block.lines.joinToString("\n"), primary, codeBg) { url ->
                                    openWebLinkSafely(context, url)
                                },
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = fontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = (15.5f * fontScale).sp,
                                    lineHeight = (24f * fontScale).sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                is MarkdownBlock.TaskItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleTaskLine(block.lineIndex) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = block.checked,
                            onCheckedChange = { onToggleTaskLine(block.lineIndex) },
                        )
                        Text(
                            text = buildMarkdownInline(block.text, primary, codeBg) { url ->
                                openWebLinkSafely(context, url)
                            },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = fontFamily,
                                fontSize = (16f * fontScale).sp,
                                textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (block.checked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = primary,
                                fontSize = (16f * fontScale).sp,
                            ),
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        Text(
                            text = buildMarkdownInline(block.text, primary, codeBg) { url ->
                                openWebLinkSafely(context, url)
                            },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = fontFamily,
                                fontSize = (16f * fontScale).sp,
                                lineHeight = (24f * fontScale).sp,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "${block.number}.",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = primary,
                                fontSize = (15.5f * fontScale).sp,
                            ),
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        Text(
                            text = buildMarkdownInline(block.text, primary, codeBg) { url ->
                                openWebLinkSafely(context, url)
                            },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = fontFamily,
                                fontSize = (16f * fontScale).sp,
                                lineHeight = (24f * fontScale).sp,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MarkdownBlock.Table -> {
                    val border = MaterialTheme.colorScheme.outlineVariant
                    val headerBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, border, RoundedCornerShape(10.dp)),
                    ) {
                        Row(modifier = Modifier.background(headerBg)) {
                            block.headers.forEach { cell ->
                                Text(
                                    text = cell,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = fontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    modifier = Modifier
                                        .width(120.dp)
                                        .border(0.5.dp, border)
                                        .padding(horizontal = 8.dp, vertical = 7.dp),
                                )
                            }
                        }
                        block.rows.forEach { row ->
                            Row {
                                val cols = block.headers.size.coerceAtLeast(row.size)
                                for (c in 0 until cols) {
                                    Text(
                                        text = row.getOrNull(c).orEmpty(),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = fontFamily,
                                            fontSize = (13.5f * fontScale).sp,
                                        ),
                                        modifier = Modifier
                                            .width(120.dp)
                                            .border(0.5.dp, border)
                                            .padding(horizontal = 8.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = buildMarkdownInline(block.text, primary, codeBg) { url ->
                            openWebLinkSafely(context, url)
                        },
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = fontFamily,
                            fontSize = (16f * fontScale).sp,
                            lineHeight = (25f * fontScale).sp,
                        ),
                    )
                }
            }
        }
    }
}

private val INLINE_TOKEN_RX = Regex(
    """(\[([^\]\n]+)\]\((https?://[^)\s]+)\)|`([^`\n]+)`|\*\*([^*\n]+)\*\*|~~([^~\n]+)~~|\*([^*\n]+)\*|(https?://\S+))""",
)

private fun buildMarkdownInline(
    raw: String,
    linkColor: Color,
    codeBg: Color,
    onOpenUrl: (String) -> Unit,
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (m in INLINE_TOKEN_RX.findAll(raw)) {
        if (m.range.first > cursor) {
            append(raw.substring(cursor, m.range.first))
        }
        val mdLinkText = m.groups[2]?.value
        val mdLinkUrl = m.groups[3]?.value
        val inlineCode = m.groups[4]?.value
        val boldText = m.groups[5]?.value
        val strikeText = m.groups[6]?.value
        val italicText = m.groups[7]?.value
        val bareUrl = m.groups[8]?.value

        when {
            mdLinkText != null && mdLinkUrl != null -> {
                val start = length
                append(mdLinkText)
                val end = length
                addLink(
                    LinkAnnotation.Clickable(
                        tag = mdLinkUrl,
                        styles = TextLinkStyles(
                            SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                        ),
                        linkInteractionListener = { onOpenUrl(mdLinkUrl) },
                    ),
                    start,
                    end,
                )
            }
            inlineCode != null -> {
                val start = length
                append(inlineCode)
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBg,
                        color = linkColor,
                    ),
                    start,
                    length,
                )
            }
            boldText != null -> {
                val start = length
                append(boldText)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }
            strikeText != null -> {
                val start = length
                append(strikeText)
                addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough), start, length)
            }
            italicText != null -> {
                val start = length
                append(italicText)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
            }
            bareUrl != null -> {
                val start = length
                append(bareUrl)
                addLink(
                    LinkAnnotation.Clickable(
                        tag = bareUrl,
                        styles = TextLinkStyles(
                            SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                        ),
                        linkInteractionListener = { onOpenUrl(bareUrl) },
                    ),
                    start,
                    length,
                )
            }
            else -> append(m.value)
        }
        cursor = m.range.last + 1
    }
    if (cursor < raw.length) {
        append(raw.substring(cursor))
    }
}
