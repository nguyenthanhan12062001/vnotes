package com.an.notes.feature.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.rich.HeadingEntry
import com.an.notes.core.common.rich.NoteLinkCandidate
import com.an.notes.core.common.text.SmartTextAnalyzer

/**
 * Bảng công cụ **Mục lục & Liên kết** kiểu Notion/Obsidian (100% offline):
 * - Tab 0: Mục lục tự động từ H1–H3 (chạm để nhảy con trỏ tới đoạn tương ứng).
 * - Tab 1: Liên kết `[[Ghi chú]]` đi ra (xem nhanh, mở ghi chú có sẵn, tạo mới nếu chưa có, hoặc chèn nhanh).
 * - Tab 2: Backlinks & Ghi chú liên quan gợi ý theo nội dung.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutlineLinksSheet(
    headings: List<HeadingEntry>,
    outgoingLinks: List<String>,
    backlinks: List<NoteLinkCandidate>,
    allCandidates: List<NoteLinkCandidate>,
    currentNoteId: Long,
    currentTitle: String = "",
    currentPlainBody: String = "",
    onDismiss: () -> Unit,
    onJumpToHeading: (Int) -> Unit,
    onOpenNote: (Long) -> Unit,
    onPeekNote: (NoteLinkCandidate) -> Unit = {},
    onCreateLinkedNote: (String) -> Unit,
    onInsertLinkText: (String) -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    var showInsertPicker by remember { mutableStateOf(false) }
    val relatedNotes = remember(currentNoteId, currentTitle, currentPlainBody, allCandidates) {
        SmartTextAnalyzer.findRelatedNotes(
            currentId = currentNoteId,
            currentTitle = currentTitle,
            currentPlainBody = currentPlainBody,
            candidates = allCandidates,
            limit = 4,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.editor_outline_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            TabRow(
                selectedTabIndex = tab,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text(stringResource(R.string.editor_tab_toc, headings.size)) },
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text(stringResource(R.string.editor_tab_links, outgoingLinks.size)) },
                )
                Tab(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    text = { Text(stringResource(R.string.editor_tab_backlinks, backlinks.size)) },
                )
            }

            Spacer(Modifier.height(10.dp))

            when (tab) {
                0 -> {
                    if (headings.isEmpty()) {
                        EmptyTabHint(stringResource(R.string.editor_toc_empty))
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(headings) { entry ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onJumpToHeading(entry.charOffset)
                                            onDismiss()
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = (12 + (entry.level - 1) * 18).dp,
                                                end = 14.dp,
                                                top = 12.dp,
                                                bottom = 12.dp,
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "H${entry.level}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = entry.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (entry.level == 1) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        val insertable = remember(allCandidates, currentNoteId) {
                            allCandidates.filter { it.id != currentNoteId && !it.trashed && it.title.isNotBlank() }
                        }
                        if (insertable.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = { showInsertPicker = !showInsertPicker },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.AddLink, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.editor_insert_wiki_link))
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        if (showInsertPicker) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(insertable, key = { it.id }) { cand ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onInsertLinkText("[[${cand.title}]]")
                                                showInsertPicker = false
                                                onDismiss()
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Default.Link, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = cand.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (outgoingLinks.isEmpty()) {
                            EmptyTabHint(stringResource(R.string.editor_links_empty))
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(outgoingLinks) { linkTitle ->
                                    val target = allCandidates.firstOrNull {
                                        !it.trashed && it.title.equals(linkTitle, ignoreCase = true)
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (target != null) onOpenNote(target.id)
                                                else onCreateLinkedNote(linkTitle)
                                                onDismiss()
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = if (target != null) Icons.Default.OpenInNew else Icons.Default.NoteAdd,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = linkTitle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = stringResource(
                                                        if (target != null) R.string.editor_link_open_existing else R.string.editor_link_create_new,
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (target != null) {
                                                IconButton(onClick = {
                                                    onDismiss()
                                                    onPeekNote(target)
                                                }) {
                                                    Icon(
                                                        Icons.Default.Visibility,
                                                        contentDescription = stringResource(R.string.editor_outline_peek),
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (backlinks.isEmpty() && relatedNotes.isEmpty()) {
                        EmptyTabHint(stringResource(R.string.editor_backlinks_empty))
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(backlinks, key = { it.id }) { ref ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onOpenNote(ref.id)
                                            onDismiss()
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Default.CallReceived,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = ref.title.ifBlank { linkFallbackTitle(ref.id) },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = {
                                            onDismiss()
                                            onPeekNote(ref)
                                        }) {
                                            Icon(
                                                Icons.Default.Visibility,
                                                contentDescription = stringResource(R.string.editor_outline_peek),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (relatedNotes.isNotEmpty()) {
                                item(key = "related_header") {
                                    Row(
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.editor_outline_related),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                items(relatedNotes, key = { "rel-${it.id}" }) { rel ->
                                    val fullCand = allCandidates.firstOrNull { it.id == rel.id }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onOpenNote(rel.id)
                                                onDismiss()
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Default.Link,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(17.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = rel.title.ifBlank { linkFallbackTitle(rel.id) },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (fullCand != null) {
                                                IconButton(onClick = {
                                                    onDismiss()
                                                    onPeekNote(fullCand)
                                                }) {
                                                    Icon(
                                                        Icons.Default.Visibility,
                                                        contentDescription = stringResource(R.string.editor_outline_peek),
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun linkFallbackTitle(id: Long): String = "#$id"

@Composable
private fun EmptyTabHint(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.FormatListBulleted,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(32.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
