package com.an.notes.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.text.FormatAction
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.theme.noteContainerColor

/** Hàng chọn màu nền cho ghi chú. */
@Composable
fun ColorRow(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val selectedLabel = stringResource(CoreR.string.note_color_selected)
        repeat(EditorViewModel.COLOR_COUNT) { index ->
            val isSelected = index == selected
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(noteContainerColor(index))
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape,
                    )
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = selectedLabel,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

/** Thanh công cụ định dạng: mỗi nút chèn/bỏ marker Markdown tại vị trí con trỏ. */
@Composable
fun FormatToolbar(onAction: (FormatAction) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormatTextButton("H1", stringResource(R.string.editor_format_h1)) {
                onAction(FormatAction.H1)
            }
            FormatTextButton("H2", stringResource(R.string.editor_format_h2)) {
                onAction(FormatAction.H2)
            }
            FormatTextButton("H3", stringResource(R.string.editor_format_h3)) {
                onAction(FormatAction.H3)
            }
            FormatIconButton(
                Icons.Default.FormatBold,
                stringResource(R.string.editor_format_bold),
            ) { onAction(FormatAction.BOLD) }
            FormatIconButton(
                Icons.Default.FormatItalic,
                stringResource(R.string.editor_format_italic),
            ) { onAction(FormatAction.ITALIC) }
            FormatIconButton(
                Icons.Default.FormatStrikethrough,
                stringResource(R.string.editor_format_strike),
            ) { onAction(FormatAction.STRIKE) }
            FormatIconButton(
                Icons.Default.Code,
                stringResource(R.string.editor_format_code),
            ) { onAction(FormatAction.CODE) }
            FormatIconButton(
                Icons.Default.FormatQuote,
                stringResource(R.string.editor_format_quote),
            ) { onAction(FormatAction.QUOTE) }
            FormatIconButton(
                Icons.Default.FormatListBulleted,
                stringResource(R.string.editor_format_bullet),
            ) { onAction(FormatAction.BULLET) }
            FormatIconButton(
                Icons.Default.FormatListNumbered,
                stringResource(R.string.editor_format_numbered),
            ) { onAction(FormatAction.NUMBERED) }
            FormatIconButton(
                Icons.Default.CheckBox,
                stringResource(R.string.editor_format_checkbox),
            ) { onAction(FormatAction.CHECKBOX) }
            FormatIconButton(
                Icons.Default.HorizontalRule,
                stringResource(R.string.editor_format_divider),
            ) { onAction(FormatAction.DIVIDER) }
        }
    }
}

@Composable
private fun FormatTextButton(label: String, description: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

@Composable
private fun FormatIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
    }
}

/** Hàng thẻ của ghi chú: bấm vào thẻ để bỏ, bấm "Thêm thẻ" để mở hộp thoại. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagRow(tags: List<String>, onRemove: (String) -> Unit, onAdd: () -> Unit) {
    val removeLabel = stringResource(R.string.editor_tag_remove)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            AssistChip(
                onClick = { onRemove(tag) },
                label = { Text("#$tag") },
                trailingIcon = {
                    Icon(Icons.Default.Close, contentDescription = removeLabel, modifier = Modifier.size(16.dp))
                },
            )
        }
        AssistChip(
            onClick = onAdd,
            label = { Text(stringResource(R.string.editor_tag_add)) },
            leadingIcon = {
                Icon(Icons.Default.Label, contentDescription = null, modifier = Modifier.size(18.dp))
            },
        )
    }
}

/** Chỗ thay thế nội dung khi ghi chú đang khoá và chưa xác thực. */
@Composable
fun LockedPlaceholder(error: String?, onUnlock: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.editor_locked_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.editor_locked_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.height(18.dp))
        OutlinedButton(onClick = onUnlock) {
            Icon(Icons.Default.LockOpen, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.editor_unlock))
        }
    }
}
