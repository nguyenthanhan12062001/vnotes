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
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.model.NoteTable

/** Trình chỉnh sửa bảng kẻ ô tương tác thật bên trong ghi chú. */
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
                onAddRow = { onAddRow(table.id) },
                onRemoveRow = { onRemoveRow(table.id) },
                onAddCol = { onAddCol(table.id) },
                onRemoveCol = { onRemoveCol(table.id) },
                onToggleHeader = { onToggleHeader(table.id) },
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
    onAddRow: () -> Unit,
    onRemoveRow: () -> Unit,
    onAddCol: () -> Unit,
    onRemoveCol: () -> Unit,
    onToggleHeader: () -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val headerBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val cellBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)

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
                            Box(
                                modifier = Modifier
                                    .width(116.dp)
                                    .background(if (isHeader) headerBg else cellBg)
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
                                    modifier = Modifier.fillMaxWidth(),
                                )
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
                TextButton(onClick = onAddRow) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.editor_table_add_row), fontSize = 12.sp)
                }
                TextButton(onClick = onRemoveRow, enabled = table.rows.size > 1) {
                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.editor_table_remove_row), fontSize = 12.sp)
                }
                TextButton(onClick = onAddCol, enabled = table.columnCount < 8) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.editor_table_add_col), fontSize = 12.sp)
                }
                TextButton(onClick = onRemoveCol, enabled = table.columnCount > 1) {
                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(stringResource(R.string.editor_table_remove_col), fontSize = 12.sp)
                }
            }
        }
    }
}
