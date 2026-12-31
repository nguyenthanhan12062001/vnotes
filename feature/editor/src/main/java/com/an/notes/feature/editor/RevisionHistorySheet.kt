package com.an.notes.feature.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.common.text.DiffLineKind
import com.an.notes.core.common.text.SmartTextAnalyzer
import com.an.notes.core.data.db.NoteRevisionEntity
import java.util.Locale

/** Bảng xem, so sánh khác biệt từng dòng (diff) và khôi phục lịch sử phiên bản cục bộ. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionHistorySheet(
    revisions: List<NoteRevisionEntity>,
    currentPlainText: String = "",
    onDismiss: () -> Unit,
    onRestore: (NoteRevisionEntity) -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    var expandedDiffId by remember { mutableStateOf<Long?>(null) }
    val copiedToast = stringResource(R.string.editor_history_copied)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.editor_history_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))

            if (revisions.isEmpty()) {
                Text(
                    text = stringResource(R.string.editor_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(revisions, key = { it.id }) { rev ->
                        val revPlain = remember(rev.body) {
                            RichDocumentCodec.extractPlainText(rev.body).trim()
                        }
                        val preview = remember(revPlain) { revPlain.replace('\n', ' ').trim() }
                        val showDiff = expandedDiffId == rev.id
                        val diffLines = remember(showDiff, revPlain, currentPlainText) {
                            if (showDiff) {
                                SmartTextAnalyzer.computeLineDiff(revPlain, currentPlainText)
                                    .filter { it.kind != DiffLineKind.SAME || it.text.isNotBlank() }
                                    .take(40)
                            } else {
                                emptyList()
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatTime(rev.createdAt, locale),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        if (rev.title.isNotBlank()) {
                                            Text(
                                                text = rev.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (preview.isNotBlank()) {
                                            Text(
                                                text = preview,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    TextButton(onClick = { onRestore(rev) }) {
                                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.editor_history_restore))
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    TextButton(onClick = {
                                        expandedDiffId = if (showDiff) null else rev.id
                                    }) {
                                        Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            stringResource(
                                                if (showDiff) R.string.editor_history_diff_hide else R.string.editor_history_diff_show,
                                            ),
                                        )
                                    }
                                    if (revPlain.isNotEmpty()) {
                                        TextButton(onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText(rev.title, revPlain))
                                            Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                                        }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.editor_history_copy_snippet))
                                        }
                                    }
                                }
                                if (showDiff && diffLines.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                MaterialTheme.colorScheme.surfaceContainerLowest,
                                                RoundedCornerShape(10.dp),
                                            )
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        diffLines.forEach { d ->
                                            val bg = when (d.kind) {
                                                DiffLineKind.ADDED -> Color(0x2816A34A)
                                                DiffLineKind.REMOVED -> Color(0x28DC2626)
                                                DiffLineKind.SAME -> Color.Transparent
                                            }
                                            val prefix = when (d.kind) {
                                                DiffLineKind.ADDED -> "+ "
                                                DiffLineKind.REMOVED -> "- "
                                                DiffLineKind.SAME -> "  "
                                            }
                                            Text(
                                                text = "$prefix${d.text}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(bg, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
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
