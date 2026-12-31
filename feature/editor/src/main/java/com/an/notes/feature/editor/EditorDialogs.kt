package com.an.notes.feature.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.RepeatMode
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
 * Hộp thoại chọn nhắc hẹn theo mốc có sẵn, kèm chu kỳ lặp (Hằng ngày / Hằng tuần / Hằng tháng).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDialog(
    current: Long?,
    currentRepeat: RepeatMode = RepeatMode.NONE,
    onDismiss: () -> Unit,
    onPick: (Long?, RepeatMode) -> Unit,
) {
    var selectedRepeat by remember(currentRepeat) { mutableStateOf(currentRepeat) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingDateMillis by remember { mutableStateOf<Long?>(null) }

    val now = System.currentTimeMillis()
    val presets = listOf(
        stringResource(R.string.editor_reminder_in_15_min) to now + 15 * 60_000L,
        stringResource(R.string.editor_reminder_in_1_hour) to now + 60 * 60_000L,
        stringResource(R.string.editor_reminder_in_3_hours) to now + 3 * 60 * 60_000L,
        stringResource(R.string.editor_reminder_today_20) to nextAt(hour = 20, minute = 0),
        stringResource(R.string.editor_reminder_tomorrow_8) to tomorrowAt(hour = 8, minute = 0),
    )
    val locale = Locale.getDefault()

    if (showDatePicker) {
        val dateState = rememberDatePickerState(initialSelectedDateMillis = current ?: now)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = dateState.selectedDateMillis
                    if (picked != null) {
                        pendingDateMillis = picked
                        showDatePicker = false
                        showTimePicker = true
                    }
                }) { Text(stringResource(R.string.editor_reminder_next_time)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(CoreR.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = dateState)
        }
        return
    }

    if (showTimePicker) {
        val calNow = remember { Calendar.getInstance() }
        val timeState = rememberTimePickerState(
            initialHour = calNow.get(Calendar.HOUR_OF_DAY),
            initialMinute = calNow.get(Calendar.MINUTE),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(R.string.editor_reminder_pick_time)) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val base = pendingDateMillis ?: now
                    val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                        timeInMillis = base
                    }
                    val localCal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    showTimePicker = false
                    onPick(localCal.timeInMillis, selectedRepeat)
                }) { Text(stringResource(CoreR.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(CoreR.string.action_cancel))
                }
            },
        )
        return
    }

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
                Text(
                    text = stringResource(R.string.editor_reminder_repeat_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RepeatMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedRepeat == mode,
                            onClick = { selectedRepeat = mode },
                            label = { Text(repeatModeLabel(mode)) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                presets.forEach { (label, millis) ->
                    TextButton(
                        onClick = { onPick(millis, selectedRepeat) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(label) }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.editor_reminder_custom))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPick(null, RepeatMode.NONE) },
                enabled = current != null,
            ) { Text(stringResource(R.string.editor_reminder_remove)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(CoreR.string.action_close)) }
        },
    )
}

@Composable
internal fun repeatModeLabel(mode: RepeatMode): String = when (mode) {
    RepeatMode.NONE -> stringResource(R.string.editor_repeat_none)
    RepeatMode.DAILY -> stringResource(R.string.editor_repeat_daily)
    RepeatMode.WEEKLY -> stringResource(R.string.editor_repeat_weekly)
    RepeatMode.MONTHLY -> stringResource(R.string.editor_repeat_monthly)
}

/** Hộp thoại chọn hoặc tạo sổ tay (Notebook / Folder). */
@Composable
fun NotebookDialog(
    current: String,
    existingNotebooks: List<String>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    var input by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.editor_notebook_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(40) },
                    placeholder = { Text(stringResource(R.string.editor_notebook_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (existingNotebooks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        existingNotebooks.forEach { nb ->
                            FilterChip(
                                selected = input == nb,
                                onClick = { input = nb },
                                label = { Text(nb) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelect(input.trim()) }) {
                Text(stringResource(CoreR.string.action_save))
            }
        },
        dismissButton = {
            Row {
                if (current.isNotBlank()) {
                    TextButton(onClick = { onSelect("") }) {
                        Text(stringResource(R.string.editor_notebook_clear))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(CoreR.string.action_cancel))
                }
            }
        },
    )
}

/** Hộp thoại lưu ghi chú hiện tại thành Mẫu (Template). */
@Composable
fun SaveTemplateDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName.take(48)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.editor_template_save_title)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(48) },
                placeholder = { Text(stringResource(R.string.editor_template_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onSave(name.trim()) },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(CoreR.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(CoreR.string.action_cancel)) }
        },
    )
}

/** Bảng xuất & chia sẻ ghi chú ra PDF, PNG, Markdown hoặc TXT. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onExportPng: () -> Unit,
    onExportMarkdown: () -> Unit,
    onExportTxt: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.editor_export_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            ExportOptionRow(Icons.Default.PictureAsPdf, stringResource(R.string.editor_export_pdf), onExportPdf)
            ExportOptionRow(Icons.Default.Image, stringResource(R.string.editor_export_png), onExportPng)
            ExportOptionRow(Icons.Default.Description, stringResource(R.string.editor_export_markdown), onExportMarkdown)
            ExportOptionRow(Icons.Default.TextSnippet, stringResource(R.string.editor_export_txt), onExportTxt)
        }
    }
}

@Composable
private fun ExportOptionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        }
    }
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
