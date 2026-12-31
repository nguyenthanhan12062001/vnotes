package com.an.notes.feature.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatClear
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.rich.InlineStyleMask
import com.an.notes.core.common.rich.RichAlign
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.RichParagraphStyle
import com.an.notes.core.common.rich.RichScript
import com.an.notes.core.ui.theme.richHighlightColor
import com.an.notes.core.ui.theme.richTextColor
import kotlin.math.abs

private enum class ToolbarPanel {
    NONE, TEXT_STYLE, TEXT_COLOR, HIGHLIGHT, PARAGRAPH
}

/**
 * Thanh công cụ định dạng kiểu **Microsoft Word** gắn ngay trên bàn phím:
 * - Nút **`Aa`** mở Ribbon đầy đủ 4 thẻ (Kiểu chữ / Đoạn văn / Chèn / Công cụ).
 * - Hoàn tác/Làm lại ngay trong tầm tay.
 * - Tự sáng trạng thái cho B / I / U / S / Code / x² / x₂ / Màu chữ / Highlight / Format Painter / Block.
 * - Ngăn phụ mở nhanh cho Heading & cỡ chữ, 12 màu chữ, 9 highlight, Căn lề & Callout.
 */
@Composable
fun WordFormatToolbar(
    typingStyle: InlineStyleMask,
    currentParagraph: RichParagraphStyle,
    canUndo: Boolean,
    canRedo: Boolean,
    hasCopiedFormat: Boolean,
    findBarVisible: Boolean,
    onOpenRibbon: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onUnderline: () -> Unit,
    onStrike: () -> Unit,
    onCode: () -> Unit,
    onSuperscript: () -> Unit,
    onSubscript: () -> Unit,
    onTextColor: (Int) -> Unit,
    onHighlightColor: (Int) -> Unit,
    onSizeScale: (Float) -> Unit,
    onBlockType: (RichBlockType) -> Unit,
    onAlign: (RichAlign) -> Unit,
    onIndent: (Int) -> Unit,
    onDivider: () -> Unit,
    onCopyFormat: () -> Unit,
    onApplyCopiedFormat: () -> Unit,
    onCancelCopiedFormat: () -> Unit,
    onToggleFind: () -> Unit,
    onClearFormat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var openPanel by remember { mutableStateOf(ToolbarPanel.NONE) }

    fun togglePanel(panel: ToolbarPanel) {
        openPanel = if (openPanel == panel) ToolbarPanel.NONE else panel
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        tonalElevation = 3.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Dải nhắc Format Painter khi người dùng đã sao chép định dạng
            AnimatedVisibility(
                visible = hasCopiedFormat,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Default.FormatPaint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.editor_painter_active_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onApplyCopiedFormat) {
                            Text(stringResource(R.string.editor_painter_apply))
                        }
                        TextButton(onClick = onCancelCopiedFormat) {
                            Text(stringResource(R.string.editor_painter_cancel))
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = openPanel != ToolbarPanel.NONE,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    when (openPanel) {
                        ToolbarPanel.TEXT_STYLE -> HeadingAndSizePanel(
                            currentBlock = currentParagraph.blockType,
                            currentScale = typingStyle.sizeScale,
                            onBlockType = onBlockType,
                            onSizeScale = onSizeScale,
                        )
                        ToolbarPanel.TEXT_COLOR -> TextColorPanel(
                            selected = typingStyle.textColor,
                            onSelect = onTextColor,
                        )
                        ToolbarPanel.HIGHLIGHT -> HighlightColorPanel(
                            selected = typingStyle.highlightColor,
                            onSelect = onHighlightColor,
                        )
                        ToolbarPanel.PARAGRAPH -> ParagraphPanel(
                            current = currentParagraph,
                            onAlign = onAlign,
                            onIndent = onIndent,
                            onBlockType = onBlockType,
                            onDivider = onDivider,
                        )
                        ToolbarPanel.NONE -> Unit
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Nút Aa nổi bật: mở Ribbon 4 thẻ kiểu Microsoft Word Mobile
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenRibbon)
                        .testTag("open_format_ribbon_button"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Aa",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                ToolbarDivider()

                // Hoàn tác / Làm lại ngay trên thanh công cụ cho thao tác ngón cái
                DockIconButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = stringResource(R.string.editor_cd_undo),
                    active = false,
                    enabled = canUndo,
                    onClick = onUndo,
                )
                DockIconButton(
                    icon = Icons.AutoMirrored.Filled.Redo,
                    contentDescription = stringResource(R.string.editor_cd_redo),
                    active = false,
                    enabled = canRedo,
                    onClick = onRedo,
                )
                ToolbarDivider()

                // Nhóm Heading / Cỡ chữ nhanh
                DockIconButton(
                    icon = Icons.Default.FormatSize,
                    contentDescription = stringResource(R.string.editor_format_size_panel),
                    active = openPanel == ToolbarPanel.TEXT_STYLE || currentParagraph.blockType.isHeading,
                    onClick = { togglePanel(ToolbarPanel.TEXT_STYLE) },
                )

                // Nhóm kiểu chữ Word: B / I / U / S / Code / x² / x₂
                DockIconButton(
                    icon = Icons.Default.FormatBold,
                    contentDescription = stringResource(R.string.editor_format_bold),
                    active = typingStyle.bold,
                    onClick = onBold,
                )
                DockIconButton(
                    icon = Icons.Default.FormatItalic,
                    contentDescription = stringResource(R.string.editor_format_italic),
                    active = typingStyle.italic,
                    onClick = onItalic,
                )
                DockIconButton(
                    icon = Icons.Default.FormatUnderlined,
                    contentDescription = stringResource(R.string.editor_format_underline),
                    active = typingStyle.underline,
                    onClick = onUnderline,
                )
                DockIconButton(
                    icon = Icons.Default.FormatStrikethrough,
                    contentDescription = stringResource(R.string.editor_format_strike),
                    active = typingStyle.strikethrough,
                    onClick = onStrike,
                )
                DockIconButton(
                    icon = Icons.Default.Code,
                    contentDescription = stringResource(R.string.editor_format_code),
                    active = typingStyle.code,
                    onClick = onCode,
                )
                DockTextButton(
                    label = "x²",
                    contentDescription = stringResource(R.string.editor_format_superscript),
                    active = typingStyle.script == RichScript.SUPERSCRIPT,
                    onClick = onSuperscript,
                )
                DockTextButton(
                    label = "x₂",
                    contentDescription = stringResource(R.string.editor_format_subscript),
                    active = typingStyle.script == RichScript.SUBSCRIPT,
                    onClick = onSubscript,
                )
                ToolbarDivider()

                // Màu chữ & Bút tô sáng (highlight) & Format Painter
                val inkColor = richTextColor(typingStyle.textColor)
                DockColorButton(
                    icon = Icons.Default.FormatColorText,
                    indicatorColor = if (inkColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else inkColor,
                    contentDescription = stringResource(R.string.editor_format_text_color),
                    active = openPanel == ToolbarPanel.TEXT_COLOR,
                    onClick = { togglePanel(ToolbarPanel.TEXT_COLOR) },
                )
                val hlColor = richHighlightColor(typingStyle.highlightColor)
                DockColorButton(
                    icon = Icons.Default.BorderColor,
                    indicatorColor = if (hlColor == Color.Transparent) MaterialTheme.colorScheme.secondary else hlColor,
                    contentDescription = stringResource(R.string.editor_format_highlight),
                    active = openPanel == ToolbarPanel.HIGHLIGHT,
                    onClick = { togglePanel(ToolbarPanel.HIGHLIGHT) },
                )
                DockIconButton(
                    icon = Icons.Default.FormatPaint,
                    contentDescription = stringResource(R.string.editor_painter_label),
                    active = hasCopiedFormat,
                    onClick = {
                        if (hasCopiedFormat) onApplyCopiedFormat() else onCopyFormat()
                    },
                )
                ToolbarDivider()

                // Nhóm đoạn văn: Align / List / Quote / Divider
                val alignIcon = when (currentParagraph.align) {
                    RichAlign.CENTER -> Icons.Default.FormatAlignCenter
                    RichAlign.RIGHT -> Icons.AutoMirrored.Filled.FormatAlignRight
                    RichAlign.JUSTIFY -> Icons.Default.FormatAlignJustify
                    RichAlign.LEFT -> Icons.AutoMirrored.Filled.FormatAlignLeft
                }
                DockIconButton(
                    icon = alignIcon,
                    contentDescription = stringResource(R.string.editor_format_paragraph_panel),
                    active = openPanel == ToolbarPanel.PARAGRAPH,
                    onClick = { togglePanel(ToolbarPanel.PARAGRAPH) },
                )
                DockIconButton(
                    icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = stringResource(R.string.editor_format_bullet),
                    active = currentParagraph.blockType == RichBlockType.BULLET,
                    onClick = { onBlockType(RichBlockType.BULLET) },
                )
                DockIconButton(
                    icon = Icons.Default.FormatListNumbered,
                    contentDescription = stringResource(R.string.editor_format_numbered),
                    active = currentParagraph.blockType == RichBlockType.NUMBERED,
                    onClick = { onBlockType(RichBlockType.NUMBERED) },
                )
                DockIconButton(
                    icon = Icons.Default.CheckBox,
                    contentDescription = stringResource(R.string.editor_format_checkbox),
                    active = currentParagraph.blockType.isChecklist,
                    onClick = { onBlockType(RichBlockType.CHECK_OFF) },
                )
                DockIconButton(
                    icon = Icons.Default.FormatQuote,
                    contentDescription = stringResource(R.string.editor_format_quote),
                    active = currentParagraph.blockType == RichBlockType.QUOTE,
                    onClick = { onBlockType(RichBlockType.QUOTE) },
                )
                DockIconButton(
                    icon = Icons.Default.HorizontalRule,
                    contentDescription = stringResource(R.string.editor_format_divider),
                    active = false,
                    onClick = onDivider,
                )
                ToolbarDivider()

                // Tìm & thay thế + Xoá định dạng
                DockIconButton(
                    icon = Icons.Default.Search,
                    contentDescription = stringResource(R.string.editor_tools_find_replace),
                    active = findBarVisible,
                    onClick = onToggleFind,
                )
                DockIconButton(
                    icon = Icons.Default.FormatClear,
                    contentDescription = stringResource(R.string.editor_format_clear),
                    active = false,
                    onClick = onClearFormat,
                )
            }
        }
    }
}

@Composable
private fun HeadingAndSizePanel(
    currentBlock: RichBlockType,
    currentScale: Float,
    onBlockType: (RichBlockType) -> Unit,
    onSizeScale: (Float) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PanelPill("P", currentBlock == RichBlockType.BODY) { onBlockType(RichBlockType.BODY) }
        PanelPill("H1", currentBlock == RichBlockType.H1) { onBlockType(RichBlockType.H1) }
        PanelPill("H2", currentBlock == RichBlockType.H2) { onBlockType(RichBlockType.H2) }
        PanelPill("H3", currentBlock == RichBlockType.H3) { onBlockType(RichBlockType.H3) }
        ToolbarDivider()
        RichDocument.SIZE_PRESETS.forEach { scale ->
            val pt = (RichDocument.BASE_FONT_SP * scale).toInt()
            PanelPill(
                label = "${pt}pt",
                active = abs(currentScale - scale) < 0.05f,
            ) { onSizeScale(scale) }
        }
    }
}

@Composable
private fun TextColorPanel(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.editor_format_text_color),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        repeat(RichDocument.TEXT_COLOR_COUNT) { idx ->
            val color = richTextColor(idx)
            val isSelected = selected == idx
            val displayColor = if (idx == 0) MaterialTheme.colorScheme.onSurface else color
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(displayColor)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = if (idx == 0) MaterialTheme.colorScheme.surface else Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightColorPanel(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.editor_format_highlight),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        repeat(RichDocument.HIGHLIGHT_COLOR_COUNT) { idx ->
            val color = richHighlightColor(idx)
            val isSelected = selected == idx
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (idx == 0) MaterialTheme.colorScheme.surfaceContainerHighest else color)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center,
            ) {
                if (idx == 0) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                } else if (isSelected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ParagraphPanel(
    current: RichParagraphStyle,
    onAlign: (RichAlign) -> Unit,
    onIndent: (Int) -> Unit,
    onBlockType: (RichBlockType) -> Unit,
    onDivider: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DockIconButton(Icons.AutoMirrored.Filled.FormatAlignLeft, stringResource(R.string.editor_align_left), active = current.align == RichAlign.LEFT) { onAlign(RichAlign.LEFT) }
        DockIconButton(Icons.Default.FormatAlignCenter, stringResource(R.string.editor_align_center), active = current.align == RichAlign.CENTER) { onAlign(RichAlign.CENTER) }
        DockIconButton(Icons.AutoMirrored.Filled.FormatAlignRight, stringResource(R.string.editor_align_right), active = current.align == RichAlign.RIGHT) { onAlign(RichAlign.RIGHT) }
        DockIconButton(Icons.Default.FormatAlignJustify, stringResource(R.string.editor_align_justify), active = current.align == RichAlign.JUSTIFY) { onAlign(RichAlign.JUSTIFY) }
        ToolbarDivider()
        DockIconButton(Icons.AutoMirrored.Filled.FormatIndentDecrease, stringResource(R.string.editor_indent_decrease), active = false) { onIndent(-1) }
        DockIconButton(Icons.AutoMirrored.Filled.FormatIndentIncrease, stringResource(R.string.editor_indent_increase), active = current.indent > 0) { onIndent(1) }
        ToolbarDivider()
        PanelIconPill(Icons.Default.Info, stringResource(R.string.editor_callout_note), current.blockType == RichBlockType.CALLOUT_NOTE) { onBlockType(RichBlockType.CALLOUT_NOTE) }
        PanelIconPill(Icons.Default.Lightbulb, stringResource(R.string.editor_callout_tip), current.blockType == RichBlockType.CALLOUT_TIP) { onBlockType(RichBlockType.CALLOUT_TIP) }
        PanelIconPill(Icons.Default.WarningAmber, stringResource(R.string.editor_callout_warn), current.blockType == RichBlockType.CALLOUT_WARN) { onBlockType(RichBlockType.CALLOUT_WARN) }
        PanelIconPill(Icons.Default.Code, stringResource(R.string.editor_code_block), current.blockType == RichBlockType.CODE_BLOCK) { onBlockType(RichBlockType.CODE_BLOCK) }
        PanelIconPill(Icons.Default.HorizontalRule, stringResource(R.string.editor_format_divider), false, onDivider)
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                active -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DockTextButton(
    label: String,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun DockColorButton(
    icon: ImageVector,
    indicatorColor: Color,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(indicatorColor),
            )
        }
    }
}

@Composable
private fun PanelPill(label: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PanelIconPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ToolbarDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(22.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}
