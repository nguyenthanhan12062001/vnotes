package com.an.notes.feature.notes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.text.SmartTextAnalyzer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Thanh ghi nhanh tại chỗ ngay trên màn hình chính:
 * - Gõ 1 dòng hoặc nhiều dòng rồi nhấn Gửi để lưu tức thì (không cần rời danh sách).
 * - Nút chuyển nhanh sang Checklist.
 * - Tự nhận diện cụm ngày giờ tự nhiên ("mai 9h", "tối nay", "15/05 14:30") để gắn nhắc hẹn 1 chạm.
 */
@Composable
fun InlineQuickCaptureBar(
    onSubmit: (text: String, asChecklist: Boolean, reminderAt: Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember { mutableStateOf("") }
    var asChecklist by remember { mutableStateOf(false) }
    var attachSuggestedReminder by remember { mutableStateOf(true) }

    val suggested = remember(draft) {
        if (draft.length >= 4) SmartTextAnalyzer.extractSuggestedReminder(draft) else null
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()) }

    fun submitNow() {
        val clean = draft.trim()
        if (clean.isEmpty()) return
        val remAt = if (attachSuggestedReminder) suggested?.triggerAtMillis else null
        onSubmit(clean, asChecklist, remAt)
        draft = ""
        asChecklist = false
        attachSuggestedReminder = true
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("inline_quick_capture"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FlashOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = stringResource(R.string.quick_capture_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it.take(1_000) },
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitNow() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_capture_input"),
                    )
                }
                IconToggleButton(
                    checked = asChecklist,
                    onCheckedChange = { asChecklist = it },
                    modifier = Modifier.testTag("quick_capture_checklist_toggle"),
                ) {
                    Icon(
                        imageVector = if (asChecklist) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                        contentDescription = stringResource(R.string.quick_capture_checklist_cd),
                        tint = if (asChecklist) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                AnimatedVisibility(visible = draft.isNotBlank()) {
                    IconButton(
                        onClick = { submitNow() },
                        modifier = Modifier.testTag("quick_capture_submit"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.quick_capture_save),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (suggested != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    AssistChip(
                        onClick = { attachSuggestedReminder = !attachSuggestedReminder },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (attachSuggestedReminder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        label = {
                            val formatted = remember(suggested.triggerAtMillis) {
                                timeFmt.format(Date(suggested.triggerAtMillis))
                            }
                            Text(
                                text = stringResource(R.string.quick_capture_reminder_chip, formatted),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        modifier = Modifier.testTag("quick_capture_reminder_chip"),
                    )
                }
            }
        }
    }
}
