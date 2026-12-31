package com.an.notes.feature.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.an.notes.core.data.db.NoteWithTags

/** Sheet kéo-thả (long-press drag + nút mũi tên) sắp xếp thứ tự ghi chú đã ghim. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinnedReorderSheet(
    pinnedNotes: List<NoteWithTags>,
    onDismiss: () -> Unit,
    onSaveOrder: (List<Long>) -> Unit,
) {
    var items by remember(pinnedNotes) { mutableStateOf(pinnedNotes) }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current

    fun moveItem(from: Int, to: Int) {
        if (from == to || from !in items.indices || to !in items.indices) return
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(from)
        mutable.add(to, moved)
        items = mutable
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("pinned_reorder_sheet"),
        ) {
            Text(
                text = stringResource(R.string.pinned_reorder_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.pinned_reorder_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(items, key = { _, row -> row.note.id }) { index, row ->
                    val isDragging = draggingId == row.note.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                                shadowElevation = if (isDragging) 12f else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                            .pointerInput(row.note.id, items.size) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingId = row.note.id
                                        dragOffsetY = 0f
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount.y
                                        val rowHeightPx = 150f
                                        val currentIdx = items.indexOfFirst { it.note.id == row.note.id }
                                        if (dragOffsetY > rowHeightPx && currentIdx < items.lastIndex) {
                                            moveItem(currentIdx, currentIdx + 1)
                                            dragOffsetY -= rowHeightPx
                                        } else if (dragOffsetY < -rowHeightPx && currentIdx > 0) {
                                            moveItem(currentIdx, currentIdx - 1)
                                            dragOffsetY += rowHeightPx
                                        }
                                    },
                                    onDragEnd = {
                                        draggingId = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        dragOffsetY = 0f
                                    },
                                )
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDragging) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (isDragging) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = row.note.title.ifBlank { stringResource(R.string.notes_graph_untitled) },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            )
                            IconButton(
                                enabled = index > 0,
                                onClick = { moveItem(index, index - 1) },
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = null)
                            }
                            IconButton(
                                enabled = index < items.lastIndex,
                                onClick = { moveItem(index, index + 1) },
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = null)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onSaveOrder(items.map { it.note.id })
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("pinned_reorder_done"),
            ) {
                Text(stringResource(R.string.pinned_reorder_done))
            }
        }
    }
}
