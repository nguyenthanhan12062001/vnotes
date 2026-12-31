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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.rich.NoteLinkCandidate
import com.an.notes.core.common.text.CursorAutocomplete
import com.an.notes.core.common.text.SearchKey
import com.an.notes.core.common.text.SuggestedReminder

/**
 * Gợi ý autocomplete tại con trỏ cho `[[liên kết ghi chú]]` và `#thẻ`, hoàn toàn offline.
 */
@Composable
fun CursorAutocompletePopup(
    trigger: CursorAutocomplete,
    candidates: List<NoteLinkCandidate>,
    currentNoteId: Long,
    knownTags: List<String>,
    suggestedTags: List<String>,
    onSelectWikiLink: (replaceStart: Int, replaceEnd: Int, title: String) -> Unit,
    onSelectTag: (replaceStart: Int, replaceEnd: Int, tag: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (trigger) {
        is CursorAutocomplete.WikiLink -> {
            val matches = remember(trigger.query, candidates, currentNoteId) {
                val qNorm = SearchKey.normalize(trigger.query)
                candidates.asSequence()
                    .filter { it.id != currentNoteId && !it.trashed && it.title.isNotBlank() }
                    .filter { qNorm.isEmpty() || SearchKey.normalize(it.title).contains(qNorm) }
                    .take(6)
                    .toList()
            }
            if (matches.isEmpty()) return
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("editor_autocomplete_wiki"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Default.Link,
                        contentDescription = stringResource(R.string.editor_autocomplete_notes),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    matches.forEach { cand ->
                        AssistChip(
                            onClick = { onSelectWikiLink(trigger.replaceStart, trigger.replaceEnd, cand.title) },
                            label = { Text(cand.title) },
                        )
                    }
                }
            }
        }

        is CursorAutocomplete.Tag -> {
            val qNorm = SearchKey.normalize(trigger.query)
            val pool = remember(trigger.query, knownTags, suggestedTags) {
                (knownTags + suggestedTags)
                    .distinctBy { it.lowercase() }
                    .filter { qNorm.isEmpty() || SearchKey.normalize(it).contains(qNorm) }
                    .take(8)
            }
            val listToShow = if (pool.isEmpty() && trigger.query.isNotBlank()) {
                listOf(trigger.query)
            } else {
                pool
            }
            if (listToShow.isEmpty()) return
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("editor_autocomplete_tag"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Default.Label,
                        contentDescription = stringResource(R.string.editor_autocomplete_tags),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    listToShow.forEach { tag ->
                        AssistChip(
                            onClick = { onSelectTag(trigger.replaceStart, trigger.replaceEnd, tag) },
                            label = { Text("#$tag") },
                        )
                    }
                }
            }
        }
    }
}

/** Thanh gợi ý đặt nhắc hẹn 1 chạm khi nội dung có cụm thời gian tự nhiên ("mai 9h", "tối nay",...). */
@Composable
fun SmartReminderSuggestionBar(
    suggestion: SuggestedReminder,
    formattedTime: String,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("editor_smart_reminder_bar"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            AssistChip(
                onClick = onApply,
                label = {
                    Text(
                        text = stringResource(R.string.editor_smart_reminder_chip, formattedTime),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(com.an.notes.core.ui.R.string.action_close),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
