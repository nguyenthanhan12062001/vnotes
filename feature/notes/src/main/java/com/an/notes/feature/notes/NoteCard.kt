package com.an.notes.feature.notes

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.TableChart
import com.an.notes.core.common.cache.NoteParseCache
import com.an.notes.core.common.rich.NoteLinksHelper
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.rich.WebLinksHelper
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.text.SmartTextAnalyzer
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.media.BitmapMemoryCache
import com.an.notes.core.ui.motion.sharedNoteBounds
import com.an.notes.core.ui.theme.AppFonts
import com.an.notes.core.ui.theme.LocalAppStyle
import com.an.notes.core.ui.theme.LocalDefaultNoteFont
import com.an.notes.core.ui.theme.LocalIsDarkTheme
import com.an.notes.core.ui.theme.LocalPaperPattern
import com.an.notes.core.ui.theme.NotebookPinBadge
import com.an.notes.core.ui.theme.NotebookRibbonTab
import com.an.notes.core.ui.theme.WashiTapeStrip
import com.an.notes.core.ui.theme.bookmarkRibbonColor
import com.an.notes.core.ui.theme.noteBorderColor
import com.an.notes.core.ui.theme.noteContainerColor
import com.an.notes.core.ui.theme.notebookPaper
import com.an.notes.core.ui.theme.richHighlightColor
import com.an.notes.core.ui.theme.richTextColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Thẻ ghi chú phong cách Google Keep hiện đại:
 * - Bo góc lớn, viền mảnh tinh tế, 12 bảng màu dịu mắt.
 * - Hiển thị tiêu đề và bản xem trước đúng **phông chữ riêng** của từng ghi chú.
 * - Tuyệt đối không đọc `body` khi ghi chú đang khoá (mã hoá AES).
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun NoteCard(
    row: NoteWithTags,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    searchQuery: String = "",
    onToggleChecklistItem: ((String) -> Unit)? = null,
) {
    val highlightQuery = remember(searchQuery) {
        SmartTextAnalyzer.parseSmartSearchQuery(searchQuery).textQuery
    }
    val note = row.note
    val defaultFont = LocalDefaultNoteFont.current
    val appStyle = LocalAppStyle.current
    val paperPattern = LocalPaperPattern.current
    val isNotebookMode = appStyle == AppStyle.NOTEBOOK
    val darkTheme = LocalIsDarkTheme.current
    val cardDensity = com.an.notes.core.ui.theme.LocalCardDensity.current
    val cardCornerStyle = com.an.notes.core.ui.theme.LocalCardCornerStyle.current
    val noteFont = remember(note.fontKey, defaultFont) {
        NoteFont.fromName(note.fontKey) ?: defaultFont
    }
    val fontFamily = AppFonts.fontFamily(noteFont)
    val fontScale = AppFonts.sizeMultiplier(noteFont)

    val containerColor = noteContainerColor(note.color)
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else noteBorderColor(note.color)
    val corner = if (isNotebookMode) 10.dp else com.an.notes.core.ui.theme.cardCornerRadius(cardCornerStyle)
    val innerPad = com.an.notes.core.ui.theme.cardContentPadding(cardDensity)
    val coverPath = if (note.locked) "" else note.firstAttachmentPath
    val nonAudioCount = if (note.locked) 0 else note.attachmentCount
    val audioCount = if (note.locked) 0 else note.audioCount
    val tableCount = if (note.locked) 0 else note.tableCount
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "note_card_press",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .sharedNoteBounds(note.id)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(corner))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(corner),
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.5.dp else 1.dp, borderColor),
        tonalElevation = if (note.color == 0) 1.dp else 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isNotebookMode) {
                        Modifier.notebookPaper(
                            pattern = paperPattern,
                            darkTheme = darkTheme,
                            showMarginLine = false,
                            showBindingHoles = false,
                            lineSpacingDp = 22.dp,
                        )
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (note.bookmarkColor > 0) {
                NotebookRibbonTab(
                    color = bookmarkRibbonColor(note.bookmarkColor, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 12.dp),
                )
            }
            val matchBg = MaterialTheme.colorScheme.secondaryContainer
            val matchFg = MaterialTheme.colorScheme.onSecondaryContainer
            Column(modifier = Modifier.fillMaxWidth()) {
                if (coverPath.isNotEmpty()) {
                    NoteCardMediaHeader(
                        path = coverPath,
                        extraVisualCount = (nonAudioCount - 1).coerceAtLeast(0),
                        isNotebookMode = isNotebookMode,
                    )
                }
                Column(
                    modifier = Modifier.padding(
                        start = innerPad,
                        end = innerPad,
                        top = when {
                            coverPath.isNotEmpty() -> (innerPad - 4.dp).coerceAtLeast(6.dp)
                            note.washiTape > 0 -> innerPad + 6.dp
                            else -> innerPad
                        },
                        bottom = innerPad,
                    ),
                ) {
            // Header: tiêu đề + icon trạng thái nhỏ gọn
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                if (note.sticker.isNotBlank()) {
                    Text(
                        text = note.sticker,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(end = 5.dp, top = 1.dp),
                    )
                }
                val rawTitle = note.title.ifBlank { stringResource(CoreR.string.note_untitled) }
                val titleAnnotated = remember(rawTitle, highlightQuery, matchBg, matchFg) {
                    applyQueryHighlight(rawTitle, highlightQuery, matchBg, matchFg)
                }
                Text(
                    text = titleAnnotated,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = fontFamily,
                        fontSize = (16f * fontScale).sp,
                        lineHeight = (22f * fontScale).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (note.locked || note.pinned || note.favorite) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 6.dp, top = 2.dp),
                    ) {
                        if (note.locked) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = stringResource(R.string.notes_cd_locked),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        if (note.favorite) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = stringResource(R.string.notes_cd_favorite),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        if (note.pinned) {
                            if (isNotebookMode) {
                                NotebookPinBadge(accentColor = MaterialTheme.colorScheme.primary)
                            } else {
                                Icon(
                                    Icons.Default.PushPin,
                                    contentDescription = stringResource(R.string.notes_cd_pinned),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Nội dung preview (tuyệt đối không giải mã/đọc body nếu đã khoá)
            when {
                note.locked -> LockedPreviewBanner()
                note.isChecklist -> ChecklistPreview(
                    noteId = note.id,
                    updatedAt = note.updatedAt,
                    checklistJson = note.checklist,
                    fontFamily = fontFamily,
                    fontScale = fontScale,
                    onToggleItem = onToggleChecklistItem,
                )
                note.body.isNotBlank() -> RichBodyPreview(
                    noteId = note.id,
                    updatedAt = note.updatedAt,
                    rawBody = note.body,
                    fontFamily = fontFamily,
                    fontScale = fontScale,
                    searchQuery = highlightQuery,
                )
            }

            val hasReminder = note.reminderAt != null
            val hasTags = row.tags.isNotEmpty()
            val hasNotebook = note.notebook.isNotBlank()
            val hasMedia = nonAudioCount > 0 || audioCount > 0 || tableCount > 0
            val showFontTag = note.fontKey.isNotBlank() && noteFont != defaultFont

            if (hasReminder || hasTags || hasNotebook || hasMedia || showFontTag) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (hasNotebook) {
                        PillBadge(
                            text = note.notebook,
                            icon = {
                                Icon(
                                    Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    if (nonAudioCount > 0) {
                        PillBadge(
                            text = "$nonAudioCount",
                            icon = {
                                Icon(
                                    Icons.Default.AttachFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (audioCount > 0) {
                        PillBadge(
                            text = "$audioCount",
                            icon = {
                                Icon(
                                    Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (tableCount > 0) {
                        PillBadge(
                            text = "$tableCount",
                            icon = {
                                Icon(
                                    Icons.Default.TableChart,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    note.reminderAt?.let { millis ->
                        val dateText = remember(millis) {
                            SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(millis))
                        }
                        PillBadge(
                            text = dateText,
                            icon = {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = stringResource(R.string.notes_cd_reminder),
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    row.tags.take(3).forEach { tag ->
                        PillBadge(
                            text = "#${tag.name}",
                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (row.tags.size > 3) {
                        PillBadge(
                            text = "+${row.tags.size - 3}",
                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (showFontTag) {
                        PillBadge(
                            text = noteFont.displayName,
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
                }
            }
            if (note.washiTape > 0) {
                WashiTapeStrip(
                    styleIndex = note.washiTape,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 0.dp),
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCardMediaHeader(
    path: String,
    extraVisualCount: Int,
    isNotebookMode: Boolean,
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, path) {
        value = withContext(Dispatchers.IO) {
            BitmapMemoryCache.getOrDecode(path, targetMaxDim = 520)
        }
    }
    val img = bitmap ?: return
    val framePadding = if (isNotebookMode) 8.dp else 0.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = framePadding, end = framePadding, top = framePadding)
            .clip(if (isNotebookMode) RoundedCornerShape(8.dp) else RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
    ) {
        Image(
            bitmap = img,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 104.dp, max = 148.dp),
        )
        if (extraVisualCount > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f),
            ) {
                Text(
                    text = "+$extraVisualCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}


@Composable
private fun LockedPreviewBanner() {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(CoreR.string.note_locked_preview),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChecklistPreview(
    noteId: Long,
    updatedAt: Long,
    checklistJson: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontScale: Float,
    onToggleItem: ((String) -> Unit)? = null,
) {
    val items = remember(noteId, updatedAt, checklistJson) {
        NoteParseCache.checklist(noteId, updatedAt, checklistJson)
    }
    if (items.isEmpty()) return
    val done = items.count { it.done }
    val total = items.size

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LinearProgressIndicator(
                progress = { done.toFloat() / total.coerceAtLeast(1).toFloat() },
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                strokeCap = StrokeCap.Round,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.notes_checklist_progress, done, total),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items.take(4).forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .then(
                        if (onToggleItem != null) {
                            Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onToggleItem(item.id) }
                                .padding(vertical = 2.dp)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                Icon(
                    imageVector = if (item.done) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (item.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                val linkColor = MaterialTheme.colorScheme.primary
                val itemAnnotated = remember(item.text, linkColor, item.done) {
                    val links = WebLinksHelper.findLinks(item.text)
                    if (links.isEmpty()) {
                        AnnotatedString(item.text)
                    } else {
                        buildAnnotatedString {
                            append(item.text)
                            links.forEach { link ->
                                addStyle(
                                    SpanStyle(
                                        color = linkColor,
                                        textDecoration = if (item.done) {
                                            TextDecoration.combine(
                                                listOf(TextDecoration.Underline, TextDecoration.LineThrough),
                                            )
                                        } else {
                                            TextDecoration.Underline
                                        },
                                    ),
                                    link.start,
                                    link.end,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = itemAnnotated,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = fontFamily,
                        fontSize = (13.5f * fontScale).sp,
                        lineHeight = (19f * fontScale).sp,
                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (item.done) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (items.size > 4) {
            Text(
                text = "+${items.size - 4}…",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RichBodyPreview(
    noteId: Long,
    updatedAt: Long,
    rawBody: String,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    fontScale: Float,
    searchQuery: String = "",
) {
    val doc = remember(noteId, updatedAt, rawBody) {
        NoteParseCache.richDocument(noteId, updatedAt, rawBody)
    }
    val textColors = List(RichDocument.TEXT_COLOR_COUNT) { idx -> richTextColor(idx) }
    val highlightColors = List(RichDocument.HIGHLIGHT_COLOR_COUNT) { idx -> richHighlightColor(idx) }
    val quoteColor = MaterialTheme.colorScheme.onSurfaceVariant
    val linkColor = MaterialTheme.colorScheme.primary
    val matchBg = MaterialTheme.colorScheme.secondaryContainer
    val matchFg = MaterialTheme.colorScheme.onSecondaryContainer

    val previewText = remember(doc, textColors, highlightColors, quoteColor, linkColor, searchQuery, matchBg, matchFg) {
        val base = buildCardPreviewAnnotated(doc, textColors, highlightColors, quoteColor, linkColor)
        if (searchQuery.isBlank()) {
            base
        } else {
            val baseRanges = NoteLinksHelper.findAccentInsensitiveRanges(base.text, searchQuery)
            if (baseRanges.isNotEmpty()) {
                overlayQueryHighlight(base, searchQuery, matchBg, matchFg)
            } else {
                val snippet = SmartTextAnalyzer.extractMatchSnippet(doc.text, searchQuery)
                if (snippet != null) {
                    applyQueryHighlight("… $snippet", searchQuery, matchBg, matchFg)
                } else {
                    base
                }
            }
        }
    }

    if (previewText.isEmpty()) return
    Text(
        text = previewText,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = fontFamily,
            fontSize = (13.5f * fontScale).sp,
            lineHeight = (19.5f * fontScale).sp,
        ),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
        maxLines = 7,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun applyQueryHighlight(
    text: String,
    query: String,
    bg: Color,
    fg: Color,
): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val ranges = NoteLinksHelper.findAccentInsensitiveRanges(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        ranges.forEach { r ->
            addStyle(
                SpanStyle(background = bg, color = fg, fontWeight = FontWeight.SemiBold),
                r.first.coerceIn(0, text.length),
                (r.last + 1).coerceIn(0, text.length),
            )
        }
    }
}

private fun overlayQueryHighlight(
    source: AnnotatedString,
    query: String,
    bg: Color,
    fg: Color,
): AnnotatedString {
    val ranges = NoteLinksHelper.findAccentInsensitiveRanges(source.text, query)
    if (ranges.isEmpty()) return source
    return buildAnnotatedString {
        append(source)
        ranges.forEach { r ->
            addStyle(
                SpanStyle(background = bg, color = fg, fontWeight = FontWeight.SemiBold),
                r.first.coerceIn(0, source.length),
                (r.last + 1).coerceIn(0, source.length),
            )
        }
    }
}

private fun buildCardPreviewAnnotated(
    doc: com.an.notes.core.common.rich.RichDocument,
    textColors: List<Color>,
    highlightColors: List<Color>,
    quoteColor: Color,
    linkColor: Color,
): AnnotatedString = buildAnnotatedString {
    val lines = doc.text.split("\n")
    var charOffset = 0
    var appendedLines = 0
    for ((pIdx, line) in lines.withIndex()) {
        val lineStart = charOffset
        val lineEnd = lineStart + line.length
        charOffset = lineEnd + 1

        val pStyle = doc.paragraphStyleAt(pIdx)
        if (line.isBlank() && pStyle.blockType != RichBlockType.DIVIDER) continue
        if (appendedLines >= 6) break
        if (appendedLines > 0) append('\n')

        val prefix = when (pStyle.blockType) {
            RichBlockType.BULLET -> "• "
            RichBlockType.CHECK_ON -> "☑ "
            RichBlockType.CHECK_OFF -> "☐ "
            RichBlockType.QUOTE -> "│ "
            RichBlockType.NUMBERED -> "• "
            RichBlockType.DIVIDER -> "────────"
            else -> ""
        }
        val outLineStart = length
        if (prefix.isNotEmpty()) append(prefix)
        val contentStart = length
        if (pStyle.blockType != RichBlockType.DIVIDER) {
            append(line)
            for (span in doc.spans) {
                if (span.end <= lineStart || span.start >= lineEnd) continue
                val s = contentStart + (span.start - lineStart).coerceIn(0, line.length)
                val e = contentStart + (span.end - lineStart).coerceIn(0, line.length)
                if (e <= s) continue
                val decorations = buildList {
                    if (span.underline) add(TextDecoration.Underline)
                    if (span.strikethrough) add(TextDecoration.LineThrough)
                }
                addStyle(
                    SpanStyle(
                        fontWeight = if (span.bold) FontWeight.Bold else null,
                        fontStyle = if (span.italic) FontStyle.Italic else null,
                        textDecoration = if (decorations.isEmpty()) null else TextDecoration.combine(decorations),
                        color = textColors.getOrNull(span.textColor)?.takeIf { it != Color.Unspecified } ?: Color.Unspecified,
                        background = if (span.highlightColor > 0) highlightColors.getOrNull(span.highlightColor) ?: Color.Unspecified else Color.Unspecified,
                        fontFamily = if (span.code) AppFonts.JetBrainsMono else null,
                    ),
                    s,
                    e,
                )
            }
            if (pStyle.blockType != RichBlockType.CODE_BLOCK && line.length >= 4) {
                for (link in WebLinksHelper.findLinks(line)) {
                    val absStart = lineStart + link.start
                    val absEnd = lineStart + link.end
                    val overlapsCode = doc.spans.any { it.code && it.start < absEnd && it.end > absStart }
                    if (!overlapsCode) {
                        addStyle(
                            SpanStyle(
                                color = linkColor,
                                textDecoration = TextDecoration.Underline,
                            ),
                            contentStart + link.start,
                            contentStart + link.end,
                        )
                    }
                }
            }
            if (pStyle.blockType.isHeading) {
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), outLineStart, length)
            } else if (pStyle.blockType == RichBlockType.QUOTE) {
                addStyle(SpanStyle(fontStyle = FontStyle.Italic, color = quoteColor), outLineStart, length)
            } else if (pStyle.blockType == RichBlockType.CHECK_ON) {
                addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = quoteColor), contentStart, length)
            }
        }
        appendedLines++
    }
}

@Composable
private fun PillBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                icon()
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
