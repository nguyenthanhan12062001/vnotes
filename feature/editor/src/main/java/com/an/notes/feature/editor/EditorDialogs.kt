package com.an.notes.feature.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.an.notes.core.ui.R as CoreR
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Hộp thoại thêm thẻ. Tên thẻ được cắt còn 32 ký tự ngay khi nhập. */
@Composable
fun TagDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.editor_tag_add)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it.take(32) },
                placeholder = { Text(stringResource(R.string.editor_tag_name)) },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (value.isNotBlank()) onConfirm(value) },
                enabled = value.isNotBlank(),
            ) { Text(stringResource(CoreR.string.action_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(CoreR.string.action_cancel)) }
        },
    )
}

/**
 * Hộp thoại chọn nhắc hẹn theo mốc có sẵn (không dùng hộp thoại ngày giờ hệ
 * thống để tránh phải xin quyền và tránh phụ thuộc API mới).
 */
@Composable
fun ReminderDialog(
    current: Long?,
    onDismiss: () -> Unit,
    onPick: (Long?) -> Unit,
) {
    val now = System.currentTimeMillis()
    val presets = listOf(
        stringResource(R.string.editor_reminder_in_15_min) to now + 15 * 60_000L,
        stringResource(R.string.editor_reminder_in_1_hour) to now + 60 * 60_000L,
        stringResource(R.string.editor_reminder_in_3_hours) to now + 3 * 60 * 60_000L,
        stringResource(R.string.editor_reminder_today_20) to nextAt(hour = 20, minute = 0),
        stringResource(R.string.editor_reminder_tomorrow_8) to tomorrowAt(hour = 8, minute = 0),
    )
    val locale = Locale.getDefault()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.editor_reminder_title)) },
        text = {
            Column {
                if (current != null) {
                    Text(
                        text = stringResource(
                            R.string.editor_reminder_current,
                            formatTime(current, locale),
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                presets.forEach { (label, millis) ->
                    TextButton(
                        onClick = { onPick(millis) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(label) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPick(null) },
                enabled = current != null,
            ) { Text(stringResource(R.string.editor_reminder_remove)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(CoreR.string.action_close)) }
        },
    )
}

internal fun nextAt(hour: Int, minute: Int): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    if (cal.timeInMillis <= System.currentTimeMillis()) {
        cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
}

internal fun tomorrowAt(hour: Int, minute: Int): Long {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, 1)
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

/** Định dạng theo locale của app (không dùng Locale.getDefault cứng). */
internal fun formatTime(millis: Long, locale: Locale): String =
    SimpleDateFormat("HH:mm dd/MM/yyyy", locale).format(Date(millis))
