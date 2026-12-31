package com.an.notes.feature.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.an.notes.core.data.db.NoteWithTags
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class DayKey(val year: Int, val month: Int, val day: Int)

private fun dayKeyOf(millis: Long): DayKey {
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    return DayKey(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
}

/**
 * Chế độ xem **Lịch ghi chú** theo tháng (100% offline):
 * - Chấm màu xanh cho ngày có ghi chú cập nhật/tạo mới.
 * - Chấm màu cam/chính cho ngày có nhắc hẹn.
 * - Chạm vào ngày bất kỳ để xem ngay các ghi chú của ngày đó bên dưới.
 */
@Composable
fun CalendarNotesView(
    notes: List<NoteWithTags>,
    onOpen: (Long) -> Unit,
    onLongClick: (NoteWithTags) -> Unit,
    onCreateNoteForDay: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val todayCal = remember { Calendar.getInstance() }
    val todayKey = remember { DayKey(todayCal.get(Calendar.YEAR), todayCal.get(Calendar.MONTH), todayCal.get(Calendar.DAY_OF_MONTH)) }
    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDay by remember { mutableIntStateOf(todayKey.day) }

    val displayCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val year = displayCal.get(Calendar.YEAR)
    val month = displayCal.get(Calendar.MONTH)
    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = (displayCal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon=0 .. Sun=6
    val safeSelectedDay = selectedDay.coerceIn(1, daysInMonth)

    val monthLabel = remember(year, month) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayCal.time)
            .replaceFirstChar { it.uppercase(Locale.getDefault()) }
    }

    val updatedByDay = remember(notes, year, month) {
        notes.filter {
            val k = dayKeyOf(it.note.updatedAt)
            k.year == year && k.month == month
        }.groupBy { dayKeyOf(it.note.updatedAt).day }
    }
    val remindersByDay = remember(notes, year, month) {
        notes.mapNotNull { row ->
            val rem = row.note.reminderAt ?: return@mapNotNull null
            val k = dayKeyOf(rem)
            if (k.year == year && k.month == month) k.day to row else null
        }.groupBy({ it.first }, { it.second })
    }

    val selectedNotes = remember(updatedByDay, remindersByDay, safeSelectedDay) {
        val combined = LinkedHashMap<Long, NoteWithTags>()
        remindersByDay[safeSelectedDay].orEmpty().forEach { combined[it.note.id] = it }
        updatedByDay[safeSelectedDay].orEmpty().forEach { combined[it.note.id] = it }
        combined.values.toList()
    }

    val weekdays = listOf(
        stringResource(R.string.cal_mon),
        stringResource(R.string.cal_tue),
        stringResource(R.string.cal_wed),
        stringResource(R.string.cal_thu),
        stringResource(R.string.cal_fri),
        stringResource(R.string.cal_sat),
        stringResource(R.string.cal_sun),
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { monthOffset-- }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                        }
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { monthOffset++ }) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdays.forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))

                    val totalCells = firstDayOfWeek + daysInMonth
                    val weeks = (totalCells + 6) / 7
                    for (w in 0 until weeks) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (dow in 0..6) {
                                val cellIdx = w * 7 + dow
                                val day = cellIdx - firstDayOfWeek + 1
                                if (day < 1 || day > daysInMonth) {
                                    Spacer(Modifier.weight(1f).height(48.dp))
                                } else {
                                    val isToday = year == todayKey.year && month == todayKey.month && day == todayKey.day
                                    val isSelected = day == safeSelectedDay
                                    val hasNotes = !updatedByDay[day].isNullOrEmpty()
                                    val hasRem = !remindersByDay[day].isNullOrEmpty()
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                else androidx.compose.ui.graphics.Color.Transparent,
                                            )
                                            .then(
                                                if (isToday && !isSelected) {
                                                    Modifier.border(
                                                        1.5.dp,
                                                        MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(12.dp),
                                                    )
                                                } else Modifier,
                                            )
                                            .clickable { selectedDay = day },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$day",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurface,
                                            )
                                            if (hasNotes || hasRem) {
                                                Spacer(Modifier.height(2.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    if (hasNotes) {
                                                        Box(
                                                            Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.tertiary),
                                                        )
                                                    }
                                                    if (hasRem) {
                                                        Box(
                                                            Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.secondary),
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

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.cal_selected_day_label, safeSelectedDay, month + 1, year, selectedNotes.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (onCreateNoteForDay != null) {
                    FilledTonalButton(
                        onClick = {
                            val targetCal = Calendar.getInstance().apply {
                                set(year, month, safeSelectedDay, 9, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onCreateNoteForDay(targetCal.timeInMillis)
                        },
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(stringResource(R.string.cal_create_for_day))
                    }
                }
            }
        }

        if (selectedNotes.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.cal_empty_day),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                )
            }
        } else {
            items(selectedNotes, key = { it.note.id }) { row ->
                NoteCard(
                    row = row,
                    onClick = { onOpen(row.note.id) },
                    onLongClick = { onLongClick(row) },
                )
            }
        }
    }
}
