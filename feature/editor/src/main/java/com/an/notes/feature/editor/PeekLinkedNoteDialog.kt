package com.an.notes.feature.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.rich.NoteLinkCandidate
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.ui.R as CoreR

/**
 * Thẻ xem nhanh (Floating Peek) nội dung của một ghi chú được liên kết `[[...]]`
 * mà không phải thoát khỏi ghi chú đang viết; hỗ trợ chép đoạn trích hoặc mở toàn bộ.
 */
@Composable
fun PeekLinkedNoteDialog(
    target: NoteLinkCandidate,
    onDismiss: () -> Unit,
    onOpenFullNote: (Long) -> Unit,
) {
    val context = LocalContext.current
    val plainPreview = remember(target.body) {
        RichDocumentCodec.extractPlainText(target.body).trim()
    }
    val copiedMsg = stringResource(R.string.editor_peek_copied)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = target.title.ifBlank { stringResource(R.string.editor_peek_title) },
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = plainPreview.ifEmpty { "—" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onOpenFullNote(target.id)
            }) {
                Text(stringResource(R.string.editor_peek_open))
            }
        },
        dismissButton = {
            if (plainPreview.isNotEmpty()) {
                TextButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(target.title, plainPreview))
                    Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                }) {
                    Text(stringResource(R.string.editor_peek_copy))
                }
            }
            TextButton(onClick = onDismiss) {
                Text(stringResource(CoreR.string.action_close))
            }
        },
    )
}
