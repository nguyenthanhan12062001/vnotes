package com.an.notes.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.filled.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatClear
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.rich.DocumentStats
import com.an.notes.core.common.rich.InlineStyleMask
import com.an.notes.core.common.rich.RichAlign
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichCase
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.RichParagraphStyle
import com.an.notes.core.common.rich.RichScript
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.ui.theme.AppFonts
import com.an.notes.core.ui.theme.paragraphShadingColor
import com.an.notes.core.ui.theme.richHighlightColor
import com.an.notes.core.ui.theme.richTextColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Bảng Ribbon định dạng đầy đủ kiểu **Microsoft Word Mobile** với 4 thẻ:
 * Kiểu chữ | Đoạn văn | Chèn | Công cụ.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormatRibbonSheet(
    typingStyle: InlineStyleMask,
    currentParagraph: RichParagraphStyle,
    stats: DocumentStats,
    hasCopiedFormat: Boolean,
    onDismiss: () -> Unit,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onUnderline: () -> Unit,
    onStrike: () -> Unit,
    onCode: () -> Unit,
    onSuperscript: () -> Unit,
    onSubscript: () -> Unit,
    onSizeScale: (Float) -> Unit,
    onSpanFont: (String) -> Unit,
    onLetterSpacing: (Float) -> Unit,
    onCaseTransform: (RichCase) -> Unit,
    onTextColor: (Int) -> Unit,
    onHighlightColor: (Int) -> Unit,
    onApplyPreset: (RichBlockType, Float, Boolean, Boolean, Int) -> Unit,
    onAlign: (RichAlign) -> Unit,
    onIndent: (Int) -> Unit,
    onLineSpacing: (Float) -> Unit,
    onBlockType: (RichBlockType) -> Unit,
    onParagraphShading: (Int) -> Unit,
    onParagraphBorder: (Int) -> Unit,
    onDivider: () -> Unit,
    onInsertSnippet: (String) -> Unit,
    onCopyFormat: () -> Unit,
    onOpenFind: () -> Unit,
    onClearSelectionFormat: () -> Unit,
    onClearAllFormat: () -> Unit,
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
        ) {
            SecondaryTabRow(
                selectedTabIndex = tabIndex,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                val tabs = listOf(
                    R.string.editor_ribbon_tab_text,
                    R.string.editor_ribbon_tab_paragraph,
                    R.string.editor_ribbon_tab_insert,
                    R.string.editor_ribbon_tab_tools,
                )
                tabs.forEachIndexed { idx, resId ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = {
                            Text(
                                text = stringResource(resId),
                                maxLines = 1,
                                fontWeight = if (tabIndex == idx) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (tabIndex) {
                    0 -> FontRibbonTab(
                        typingStyle = typingStyle,
                        currentParagraph = currentParagraph,
                        onBold = onBold,
                        onItalic = onItalic,
                        onUnderline = onUnderline,
                        onStrike = onStrike,
                        onCode = onCode,
                        onSuperscript = onSuperscript,
                        onSubscript = onSubscript,
                        onSizeScale = onSizeScale,
                        onSpanFont = onSpanFont,
                        onLetterSpacing = onLetterSpacing,
                        onCaseTransform = onCaseTransform,
                        onTextColor = onTextColor,
                        onHighlightColor = onHighlightColor,
                        onApplyPreset = { block, scale, bold, italic, color ->
                            onApplyPreset(block, scale, bold, italic, color)
                        },
                        onCopyFormat = {
                            onCopyFormat()
                            onDismiss()
                        },
                        onClearFormat = onClearSelectionFormat,
                    )
                    1 -> ParagraphRibbonTab(
                        current = currentParagraph,
                        onAlign = onAlign,
                        onIndent = onIndent,
                        onLineSpacing = onLineSpacing,
                        onBlockType = onBlockType,
                        onShading = onParagraphShading,
                        onBorder = onParagraphBorder,
                    )
                    2 -> InsertRibbonTab(
                        onDivider = {
                            onDivider()
                            onDismiss()
                        },
                        onInsertSnippet = { text ->
                            onInsertSnippet(text)
                            onDismiss()
                        },
                    )
                    3 -> ToolsRibbonTab(
                        stats = stats,
                        hasCopiedFormat = hasCopiedFormat,
                        onOpenFind = {
                            onOpenFind()
                            onDismiss()
                        },
                        onCopyFormat = {
                            onCopyFormat()
                            onDismiss()
                        },
                        onClearAllFormat = {
                            onClearAllFormat()
                            onDismiss()
                        },
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FontRibbonTab(
    typingStyle: InlineStyleMask,
    currentParagraph: RichParagraphStyle,
    onBold: () -> Unit,
    onItalic: () -> Unit,
    onUnderline: () -> Unit,
    onStrike: () -> Unit,
    onCode: () -> Unit,
    onSuperscript: () -> Unit,
    onSubscript: () -> Unit,
    onSizeScale: (Float) -> Unit,
    onSpanFont: (String) -> Unit,
    onLetterSpacing: (Float) -> Unit,
    onCaseTransform: (RichCase) -> Unit,
    onTextColor: (Int) -> Unit,
    onHighlightColor: (Int) -> Unit,
    onApplyPreset: (RichBlockType, Float, Boolean, Boolean, Int) -> Unit,
    onCopyFormat: () -> Unit,
    onClearFormat: () -> Unit,
) {
    // 1. Style Gallery kiểu Word
    SectionLabel(stringResource(R.string.editor_ribbon_styles))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StyleGalleryCard(
            title = stringResource(R.string.editor_style_normal),
            sampleSize = 14f,
            weight = FontWeight.Normal,
            active = currentParagraph.blockType == RichBlockType.BODY && abs(typingStyle.sizeScale - 1f) < 0.05f,
        ) { onApplyPreset(RichBlockType.BODY, 1f, false, false, 0) }
        StyleGalleryCard(
            title = stringResource(R.string.editor_style_title),
            sampleSize = 18f,
            weight = FontWeight.ExtraBold,
            active = currentParagraph.blockType == RichBlockType.H1,
        ) { onApplyPreset(RichBlockType.H1, 1f, true, false, 0) }
        StyleGalleryCard(
            title = stringResource(R.string.editor_style_subtitle),
            sampleSize = 15f,
            weight = FontWeight.Medium,
            italic = true,
            textColor = richTextColor(11),
            active = currentParagraph.blockType == RichBlockType.H3 && typingStyle.italic,
        ) { onApplyPreset(RichBlockType.H3, 1f, false, true, 11) }
        StyleGalleryCard(
            title = "Heading 1",
            sampleSize = 17f,
            weight = FontWeight.Bold,
            textColor = richTextColor(8),
            active = currentParagraph.blockType == RichBlockType.H1 && typingStyle.textColor == 8,
        ) { onApplyPreset(RichBlockType.H1, 1f, true, false, 8) }
        StyleGalleryCard(
            title = "Heading 2",
            sampleSize = 16f,
            weight = FontWeight.Bold,
            textColor = richTextColor(7),
            active = currentParagraph.blockType == RichBlockType.H2,
        ) { onApplyPreset(RichBlockType.H2, 1f, true, false, 7) }
        StyleGalleryCard(
            title = stringResource(R.string.editor_style_quote),
            sampleSize = 14f,
            weight = FontWeight.Normal,
            italic = true,
            active = currentParagraph.blockType == RichBlockType.QUOTE,
        ) { onApplyPreset(RichBlockType.QUOTE, 1f, false, true, 0) }
        StyleGalleryCard(
            title = stringResource(R.string.editor_style_emphasis),
            sampleSize = 14f,
            weight = FontWeight.Bold,
            italic = true,
            textColor = richTextColor(1),
            active = typingStyle.bold && typingStyle.italic && typingStyle.textColor == 1,
        ) { onApplyPreset(RichBlockType.BODY, 1f, true, true, 1) }
    }

    // 2. Toggle style nhanh: B I U S </> x² x₂
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ToggleTile(Icons.Default.FormatBold, stringResource(R.string.editor_format_bold), typingStyle.bold, Modifier.weight(1f), onBold)
        ToggleTile(Icons.Default.FormatItalic, stringResource(R.string.editor_format_italic), typingStyle.italic, Modifier.weight(1f), onItalic)
        ToggleTile(Icons.Default.FormatUnderlined, stringResource(R.string.editor_format_underline), typingStyle.underline, Modifier.weight(1f), onUnderline)
        ToggleTile(Icons.Default.FormatStrikethrough, stringResource(R.string.editor_format_strike), typingStyle.strikethrough, Modifier.weight(1f), onStrike)
        ToggleTile(Icons.Default.Code, stringResource(R.string.editor_format_code), typingStyle.code, Modifier.weight(1f), onCode)
        ToggleTextTile("x²", typingStyle.script == RichScript.SUPERSCRIPT, Modifier.weight(1f), onSuperscript)
        ToggleTextTile("x₂", typingStyle.script == RichScript.SUBSCRIPT, Modifier.weight(1f), onSubscript)
    }

    // 3. Cỡ chữ với nút +/- pt và preset
    SectionLabel(stringResource(R.string.editor_ribbon_font_size))
    val currentPt = (RichDocument.BASE_FONT_SP * typingStyle.sizeScale).roundToInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    onSizeScale(((currentPt - 2).coerceAtLeast(11)) / RichDocument.BASE_FONT_SP)
                },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Remove, contentDescription = "-")
            }
        }
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        ) {
            Box(
                modifier = Modifier.height(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.editor_ribbon_font_pt, currentPt),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    onSizeScale(((currentPt + 2).coerceAtMost(38)) / RichDocument.BASE_FONT_SP)
                },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Add, contentDescription = "+")
            }
        }
    }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RichDocument.SIZE_PRESETS.forEach { preset ->
            val pt = (RichDocument.BASE_FONT_SP * preset).roundToInt()
            RibbonChip(
                label = "$pt",
                active = abs(typingStyle.sizeScale - preset) < 0.05f,
            ) { onSizeScale(preset) }
        }
    }

    // 4. Đổi phông riêng cho vùng chữ đang chọn (pha trộn phông viết tay / serif / mono trong 1 note!)
    SectionLabel(stringResource(R.string.editor_ribbon_selection_font))
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RibbonChip(
            label = stringResource(R.string.editor_ribbon_font_note_default),
            active = typingStyle.fontKey.isEmpty(),
        ) { onSpanFont("") }
        NoteFont.entries.forEach { font ->
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSpanFont(font.name) },
                shape = RoundedCornerShape(12.dp),
                color = if (typingStyle.fontKey == font.name) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    1.dp,
                    if (typingStyle.fontKey == font.name) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    },
                ),
            ) {
                Text(
                    text = font.displayName,
                    fontFamily = AppFonts.fontFamily(font),
                    fontSize = 14.sp,
                    color = if (typingStyle.fontKey == font.name) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
        }
    }

    // 5. Đổi chữ HOA/thường kiểu Aa của Word
    SectionLabel(stringResource(R.string.editor_ribbon_case))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RibbonChip(stringResource(R.string.editor_case_upper), false) { onCaseTransform(RichCase.UPPER) }
        RibbonChip(stringResource(R.string.editor_case_lower), false) { onCaseTransform(RichCase.LOWER) }
        RibbonChip(stringResource(R.string.editor_case_title), false) { onCaseTransform(RichCase.TITLE) }
        RibbonChip(stringResource(R.string.editor_case_sentence), false) { onCaseTransform(RichCase.SENTENCE) }
    }

    // 6. Giãn ký tự
    SectionLabel(stringResource(R.string.editor_ribbon_letter_spacing))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val options = listOf(
            R.string.editor_spacing_tight to -0.02f,
            R.string.editor_spacing_normal to 0f,
            R.string.editor_spacing_loose to 0.05f,
            R.string.editor_spacing_wide to 0.1f,
        )
        options.forEach { (resId, value) ->
            RibbonChip(
                label = stringResource(resId),
                active = abs(typingStyle.letterSpacing - value) < 0.01f,
                modifier = Modifier.weight(1f),
            ) { onLetterSpacing(value) }
        }
    }

    // 7. 12 Màu chữ kiểu Word
    SectionLabel(stringResource(R.string.editor_format_text_color))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(RichDocument.TEXT_COLOR_COUNT) { idx ->
            val color = richTextColor(idx)
            ColorSwatch(
                color = if (idx == 0) MaterialTheme.colorScheme.onSurface else color,
                selected = typingStyle.textColor == idx,
                isReset = false,
                checkTint = if (idx == 0) MaterialTheme.colorScheme.surface else Color.White,
            ) { onTextColor(idx) }
        }
    }

    // 8. 9 Bút tô sáng (Highlight)
    SectionLabel(stringResource(R.string.editor_format_highlight))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(RichDocument.HIGHLIGHT_COLOR_COUNT) { idx ->
            val color = richHighlightColor(idx)
            ColorSwatch(
                color = if (idx == 0) MaterialTheme.colorScheme.surfaceContainerHighest else color,
                selected = typingStyle.highlightColor == idx,
                isReset = idx == 0,
                checkTint = MaterialTheme.colorScheme.onSurface,
            ) { onHighlightColor(idx) }
        }
    }

    // 9. Format Painter & Xoá định dạng
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ActionTile(
            icon = Icons.Default.FormatPaint,
            label = stringResource(R.string.editor_painter_label),
            modifier = Modifier.weight(1f),
            onClick = onCopyFormat,
        )
        ActionTile(
            icon = Icons.Default.FormatClear,
            label = stringResource(R.string.editor_format_clear),
            modifier = Modifier.weight(1f),
            onClick = onClearFormat,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParagraphRibbonTab(
    current: RichParagraphStyle,
    onAlign: (RichAlign) -> Unit,
    onIndent: (Int) -> Unit,
    onLineSpacing: (Float) -> Unit,
    onBlockType: (RichBlockType) -> Unit,
    onShading: (Int) -> Unit,
    onBorder: (Int) -> Unit,
) {
    SectionLabel(stringResource(R.string.editor_ribbon_align))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToggleTile(Icons.AutoMirrored.Filled.FormatAlignLeft, stringResource(R.string.editor_align_left), current.align == RichAlign.LEFT, Modifier.weight(1f)) { onAlign(RichAlign.LEFT) }
        ToggleTile(Icons.Default.FormatAlignCenter, stringResource(R.string.editor_align_center), current.align == RichAlign.CENTER, Modifier.weight(1f)) { onAlign(RichAlign.CENTER) }
        ToggleTile(Icons.AutoMirrored.Filled.FormatAlignRight, stringResource(R.string.editor_align_right), current.align == RichAlign.RIGHT, Modifier.weight(1f)) { onAlign(RichAlign.RIGHT) }
        ToggleTile(Icons.Default.FormatAlignJustify, stringResource(R.string.editor_align_justify), current.align == RichAlign.JUSTIFY, Modifier.weight(1f)) { onAlign(RichAlign.JUSTIFY) }
    }

    SectionLabel(stringResource(R.string.editor_ribbon_indent))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToggleTile(Icons.AutoMirrored.Filled.FormatIndentDecrease, stringResource(R.string.editor_indent_decrease), false, Modifier.weight(1f)) { onIndent(-1) }
        Surface(
            modifier = Modifier.weight(1.2f),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        ) {
            Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.editor_ribbon_indent_level, current.indent, RichDocument.MAX_INDENT),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        ToggleTile(Icons.AutoMirrored.Filled.FormatIndentIncrease, stringResource(R.string.editor_indent_increase), current.indent > 0, Modifier.weight(1f)) { onIndent(1) }
    }

    SectionLabel(stringResource(R.string.editor_ribbon_line_spacing))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RichDocument.LINE_SPACING_PRESETS.forEach { preset ->
            val label = if (preset == 1.0f || preset == 2.0f) "${preset.toInt()}.0×" else "${preset}×"
            RibbonChip(
                label = label,
                active = abs(current.lineSpacing - preset) < 0.04f,
                modifier = Modifier.weight(1f),
            ) { onLineSpacing(preset) }
        }
    }

    SectionLabel(stringResource(R.string.editor_ribbon_lists_blocks))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BlockChip(Icons.AutoMirrored.Filled.FormatListBulleted, stringResource(R.string.editor_format_bullet), current.blockType == RichBlockType.BULLET) { onBlockType(RichBlockType.BULLET) }
        BlockChip(Icons.Default.FormatListNumbered, stringResource(R.string.editor_format_numbered), current.blockType == RichBlockType.NUMBERED) { onBlockType(RichBlockType.NUMBERED) }
        BlockChip(Icons.Default.CheckBox, stringResource(R.string.editor_format_checkbox), current.blockType.isChecklist) { onBlockType(RichBlockType.CHECK_OFF) }
        BlockChip(Icons.Default.FormatQuote, stringResource(R.string.editor_format_quote), current.blockType == RichBlockType.QUOTE) { onBlockType(RichBlockType.QUOTE) }
        BlockChip(Icons.Default.Info, stringResource(R.string.editor_callout_note), current.blockType == RichBlockType.CALLOUT_NOTE) { onBlockType(RichBlockType.CALLOUT_NOTE) }
        BlockChip(Icons.Default.Lightbulb, stringResource(R.string.editor_callout_tip), current.blockType == RichBlockType.CALLOUT_TIP) { onBlockType(RichBlockType.CALLOUT_TIP) }
        BlockChip(Icons.Default.WarningAmber, stringResource(R.string.editor_callout_warn), current.blockType == RichBlockType.CALLOUT_WARN) { onBlockType(RichBlockType.CALLOUT_WARN) }
        BlockChip(Icons.Default.Code, stringResource(R.string.editor_code_block), current.blockType == RichBlockType.CODE_BLOCK) { onBlockType(RichBlockType.CODE_BLOCK) }
    }

    SectionLabel(stringResource(R.string.editor_ribbon_shading))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(RichDocument.SHADING_COLOR_COUNT) { idx ->
            val color = paragraphShadingColor(idx)
            ColorSwatch(
                color = if (idx == 0) MaterialTheme.colorScheme.surfaceContainerHighest else color,
                selected = current.shadingColor == idx,
                isReset = idx == 0,
                checkTint = MaterialTheme.colorScheme.onSurface,
            ) { onShading(idx) }
        }
    }

    SectionLabel(stringResource(R.string.editor_ribbon_left_border))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(RichDocument.BORDER_COLOR_COUNT) { idx ->
            val color = richTextColor(idx)
            ColorSwatch(
                color = if (idx == 0) MaterialTheme.colorScheme.surfaceContainerHighest else color,
                selected = current.leftBorderColor == idx,
                isReset = idx == 0,
                checkTint = Color.White,
            ) { onBorder(idx) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InsertRibbonTab(
    onDivider: () -> Unit,
    onInsertSnippet: (String) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val now = remember { Date() }
    val dateStr = remember(locale) { SimpleDateFormat("dd/MM/yyyy", locale).format(now) }
    val timeStr = remember(locale) { SimpleDateFormat("HH:mm", locale).format(now) }
    val fullStr = "$dateStr $timeStr"

    SectionLabel(stringResource(R.string.editor_insert_date_time))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BlockChip(Icons.Default.CalendarToday, "${stringResource(R.string.editor_insert_today)} ($dateStr)", false) {
            onInsertSnippet(dateStr)
        }
        BlockChip(Icons.Default.Schedule, "${stringResource(R.string.editor_insert_now)} ($timeStr)", false) {
            onInsertSnippet(timeStr)
        }
        BlockChip(Icons.Default.EventNote, stringResource(R.string.editor_insert_full_datetime), false) {
            onInsertSnippet(fullStr)
        }
        BlockChip(Icons.Default.HorizontalRule, stringResource(R.string.editor_format_divider), false) {
            onDivider()
        }
    }

    SectionLabel(stringResource(R.string.editor_insert_templates))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val meetingTemplate = remember(dateStr) {
            "\nBiên bản họp — $dateStr\n• Thành phần: \n• Nội dung chính: \n• Việc cần làm tiếp theo:\n  - \n"
        }
        val dailyTemplate = remember(dateStr) {
            "\nKế hoạch ngày $dateStr\nƯu tiên hàng đầu:\n1. \n2. \n3. \nGhi chú cuối ngày:\n"
        }
        val tableTemplate = "\n| Cột 1 | Cột 2 | Cột 3 |\n| --- | --- | --- |\n| ... | ... | ... |\n| ... | ... | ... |\n"

        TemplateRow(Icons.Default.Description, stringResource(R.string.editor_template_meeting)) { onInsertSnippet(meetingTemplate) }
        TemplateRow(Icons.Default.EventNote, stringResource(R.string.editor_template_daily)) { onInsertSnippet(dailyTemplate) }
        TemplateRow(Icons.Default.TableChart, stringResource(R.string.editor_template_table)) { onInsertSnippet(tableTemplate) }
    }

    SectionLabel(stringResource(R.string.editor_insert_symbols))
    val symbols = listOf(
        "→", "←", "↑", "↓", "↔", "★", "☆", "✓", "✗", "•",
        "±", "×", "÷", "°", "₫", "€", "$", "%", "∞", "≈",
        "≠", "≤", "≥", "§", "©", "®", "™", "«", "»", "—",
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        symbols.forEach { sym ->
            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onInsertSnippet(sym) },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = sym, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun ToolsRibbonTab(
    stats: DocumentStats,
    hasCopiedFormat: Boolean,
    onOpenFind: () -> Unit,
    onCopyFormat: () -> Unit,
    onClearAllFormat: () -> Unit,
) {
    SectionLabel(stringResource(R.string.editor_tools_stats))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            StatPill(stats.words.toString(), stringResource(R.string.editor_tools_words))
            StatPill(stats.characters.toString(), stringResource(R.string.editor_tools_chars))
            StatPill(stats.paragraphs.toString(), stringResource(R.string.editor_tools_paragraphs))
            StatPill(stringResource(R.string.editor_tools_read_min, stats.readingMinutes), stringResource(R.string.editor_tools_read_time))
        }
    }

    ToolRowCard(
        icon = Icons.Default.Search,
        title = stringResource(R.string.editor_tools_find_replace),
        subtitle = stringResource(R.string.editor_find_hint),
        onClick = onOpenFind,
    )
    ToolRowCard(
        icon = Icons.Default.FormatPaint,
        title = stringResource(R.string.editor_painter_label),
        subtitle = if (hasCopiedFormat) {
            stringResource(R.string.editor_painter_active_hint)
        } else {
            stringResource(R.string.editor_tools_painter_desc)
        },
        highlighted = hasCopiedFormat,
        onClick = onCopyFormat,
    )
    ToolRowCard(
        icon = Icons.Default.FormatClear,
        title = stringResource(R.string.editor_tools_clear_all),
        subtitle = stringResource(R.string.editor_tools_clear_all_desc),
        onClick = onClearAllFormat,
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun StyleGalleryCard(
    title: String,
    sampleSize: Float,
    weight: FontWeight,
    italic: Boolean = false,
    textColor: Color = Color.Unspecified,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (active) 2.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "AaBb",
                fontSize = sampleSize.sp,
                fontWeight = weight,
                fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                color = if (textColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else textColor,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ToggleTile(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ToggleTextTile(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun RibbonChip(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        ),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BlockChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    isReset: Boolean,
    checkTint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isReset -> Icon(
                Icons.Default.Close,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            selected -> Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = checkTint,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun ActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun TemplateRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun StatPill(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToolRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (highlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
