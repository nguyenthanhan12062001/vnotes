package com.an.notes.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.model.NoteTable
import com.an.notes.core.common.text.SmartTextAnalyzer

/** Trình chỉnh sửa bảng kẻ ô tương tác thật bên trong ghi chú, kèm tự tính Tổng/TB & sắp xếp cột. */
@Composable
fun TableBlockList(
    tables: List<NoteTable>,
    fontFamily: FontFamily,
    onCellChange: (tableId: String, row: Int, col: Int, value: String) -> Unit,
    onAddRow: (tableId: String) -> Unit,
    onRemoveRow: (tableId: String) -> Unit,
    onAddCol: (tableId: String) -> Unit,
    onRemoveCol: (tableId: String) -> Unit,
    onToggleHeader: (tableId: String) -> Unit,
    onDeleteTable: (tableId: String) -> Unit,
    onInsertRowAt: ((tableId: String, afterRow: Int) -> Unit)? = null,
    onInsertColAt: ((tableId: String, afterCol: Int) -> Unit)? = null,
    onSortCol: ((tableId: String, col: Int, ascending: Boolean) -> Unit)? = null,
) {
    if (tables.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        tables.forEachIndexed { idx, table ->
            TableBlockCard(
                index = idx + 1,
                table = table,
                fontFamily = fontFamily,
                onCellChange = { r, c, v -> onCellChange(table.id, r, c, v) },
                onAddRow = { focusedRow ->
                    if (onInsertRowAt != null && focusedRow >= 0) {
                        onInsertRowAt(table.id, focusedRow)
                    } else {
                        onAddRow(table.id)
                    }
                },
                onRemoveRow = { onRemoveRow(table.id) },
                onAddCol = { focusedCol ->
                    if (onInsertColAt != null && focusedCol >= 0) {
                        onInsertColAt(table.id, focusedCol)
                    } else {
                        onAddCol(table.id)
                    }
                },
                onRemoveCol = { onRemoveCol(table.id) },
                onToggleHeader = { onToggleHeader(table.id) },
                onSortCol = { col, asc -> onSortCol?.invoke(table.id, col, asc) },
                onDelete = { onDeleteTable(table.id) },
            )
        }
    }
}

@Composable
private fun TableBlockCard(
    index: Int,
    table: NoteTable,
    fontFamily: FontFamily,
    onCellChange: (row: Int, col: Int, value: String) -> Unit,
    onAddRow: (focusedRow: Int) -> Unit,
    onRemoveRow: () -> Unit,
    onAddCol: (focusedCol: Int) -> Unit,
    onRemoveCol: () -> Unit,
    onToggleHeader: () -> Unit,
    onSortCol: (col: Int, ascending: Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val headerBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val cellBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    val focusBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    var focusedRow by remember(table.id) { mutableIntStateOf(-1) }
    var focusedCol by remember(table.id) { mutableIntStateOf(-1) }
    var sortAsc by remember(table.id) { mutableStateOf(true) }

    val columnStats = remember(table) { SmartTextAnalyzer.summarizeTableColumns(table) }
    val hasNumericStats = columnStats.any { it.numericCount >= 2 }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Default.TableChart,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.editor_table_title, index),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = table.hasHeader,
                    onClick = onToggleHeader,
                    label = { Text(stringResource(R.string.editor_table_header_row), fontSize = 11.sp) },
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.editor_table_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                table.rows.forEachIndexed { rIdx, row ->
                    val isHeader = table.hasHeader && rIdx == 0
                    Row {
                        row.forEachIndexed { cIdx, cellValue ->
                            val isFocused = focusedRow == rIdx && focusedCol == cIdx
                            Box(
                                modifier = Modifier
                                    .width(116.dp)
                                    .background(
                                        when {
                                            isFocused -> focusBg
                                            isHeader -> headerBg
                                            else -> cellBg
                                        },
                                    )
                                    .border(0.5.dp, borderColor)
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                            ) {
                                BasicTextField(
                                    value = cellValue,
                                    onValueChange = { onCellChange(rIdx, cIdx, it.take(120)) },
                                    textStyle = TextStyle(
                                        fontFamily = fontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { fs ->
                                            if (fs.isFocused) {
                                                focusedRow = rIdx
                                                focusedCol = cIdx
                                            }
                                        },
                                )
                            }
                        }
                    }
                }
                if (hasNumericStats) {
                    val sumPrefix = stringResource(R.string.editor_table_sum_label)
                    val avgPrefix = stringResource(R.string.editor_table_avg_label)
                    Row {
                        columnStats.forEach { stat ->
                            Box(
                                modifier = Modifier
                                    .width(116.dp)
                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                                    .border(0.5.dp, borderColor)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                if (stat.numericCount >= 2) {
                                    Text(
                                        text = "$sumPrefix: ${SmartTextAnalyzer.formatCompactNumber(stat.sum)}\n" +
                                            "$avgPrefix: ${SmartTextAnalyzer.formatCompactNumber(stat.average)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Medium,
                                    )
                                } else {
                                    Text(
                                        text = "—",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(onClick = { onAddRow(focusedRow) }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.editor_table_add_row), fontSize = 12.sp)
                }
                TextButton(onClick = onRemoveRow, enabled = table.rows.size > 1) {
                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.editor_table_remove_row), fontSize = 12.sp)
                }
                TextButton(onClick = { onAddCol(focusedCol) }, enabled = table.columnCount < 8) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.editor_table_add_col), fontSize = 12.sp)
                }
                TextButton(onClick = onRemoveCol, enabled = table.columnCount > 1) {
                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.editor_table_remove_col), fontSize = 12.sp)
                }
                if (table.rows.size > 2) {
                    TextButton(onClick = {
                        val colToSort = if (focusedCol in 0 until table.columnCount) focusedCol else 0
                        onSortCol(colToSort, sortAsc)
                        sortAsc = !sortAsc
                    }) {
                        Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.editor_table_sort_col), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
