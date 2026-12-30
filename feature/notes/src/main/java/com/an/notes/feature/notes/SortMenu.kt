package com.an.notes.feature.notes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** Nhãn hiển thị của từng kiểu sắp xếp (resource id, dịch theo ngôn ngữ đang chọn). */
fun SortMode.labelRes(): Int = when (this) {
    SortMode.UPDATED_DESC -> R.string.notes_sort_updated_desc
    SortMode.UPDATED_ASC -> R.string.notes_sort_updated_asc
    SortMode.CREATED_DESC -> R.string.notes_sort_created_desc
    SortMode.TITLE_ASC -> R.string.notes_sort_title_asc
}

/** Menu chọn kiểu sắp xếp, đặt cùng hàng với các chip lọc. */
@Composable
fun SortMenu(
    current: SortMode,
    onSelect: (SortMode) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        FilterChip(
            selected = true,
            onClick = { expanded = true },
            label = {
                Text(
                    text = stringResource(R.string.notes_sort_label, stringResource(current.labelRes())),
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.padding(0.dp))
            },
            trailingIcon = {
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SortMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(stringResource(mode.labelRes())) },
                    onClick = {
                        expanded = false
                        onSelect(mode)
                    },
                )
            }
        }
    }
}
