package com.an.notes.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Thanh chuyển đổi linh hoạt cho nội dung Markdown (`.md`):
 * - Khi đang bật chế độ Markdown: chọn giữa `Mã nguồn (.md)` và `Hiển thị` (Render), hoặc chuyển sang Rich Text.
 * - Khi đang ở văn bản thuần nhưng phát hiện cú pháp `.md`: gợi ý bật chế độ Markdown.
 */
@Composable
fun MarkdownModeBanner(
    mode: MarkdownViewMode,
    detected: Boolean,
    onSelectMode: (MarkdownViewMode) -> Unit,
    onConvertToRichText: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (mode == MarkdownViewMode.OFF && !detected) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("markdown_mode_banner"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        if (mode == MarkdownViewMode.OFF) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.editor_md_detected_banner),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { onSelectMode(MarkdownViewMode.RENDERED) },
                    modifier = Modifier.testTag("markdown_enable_render_button"),
                ) {
                    Text(stringResource(R.string.editor_md_switch_on))
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = mode == MarkdownViewMode.RENDERED,
                    onClick = { onSelectMode(MarkdownViewMode.RENDERED) },
                    label = { Text(stringResource(R.string.editor_md_mode_rendered)) },
                    leadingIcon = { Icon(Icons.Default.Visibility, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("markdown_mode_rendered_chip"),
                )
                FilterChip(
                    selected = mode == MarkdownViewMode.SOURCE,
                    onClick = { onSelectMode(MarkdownViewMode.SOURCE) },
                    label = { Text(stringResource(R.string.editor_md_mode_source)) },
                    leadingIcon = { Icon(Icons.Default.Code, null, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("markdown_mode_source_chip"),
                )
                Spacer(Modifier.width(4.dp))
                TextButton(
                    onClick = onConvertToRichText,
                    modifier = Modifier.testTag("markdown_convert_rich_button"),
                ) {
                    Icon(Icons.Default.TextFormat, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.editor_md_to_rich))
                }
            }
        }
    }
}
