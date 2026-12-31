package com.an.notes.feature.notes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.an.notes.core.ui.locale.LocalAppLanguage
import com.an.notes.core.ui.locale.ProvideAppLocale

/** Nhãn hiển thị của từng kiểu sắp xếp (resource id, dịch theo ngôn ngữ đang chọn). */
fun SortMode.labelRes(): Int = when (this) {
    SortMode.UPDATED_DESC -> R.string.notes_sort_updated_desc
    SortMode.UPDATED_ASC -> R.string.notes_sort_updated_asc
    SortMode.CREATED_DESC -> R.string.notes_sort_created_desc
    SortMode.TITLE_ASC -> R.string.notes_sort_title_asc
}

/** Nút sắp xếp đặt trực tiếp trên thanh header chính. */
@Composable
fun SortIconButton(
    current: SortMode,
    onSelect: (SortMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val appLanguage = LocalAppLanguage.current
    val sortCd = stringResource(R.string.notes_cd_sort)
    val sortEntries = SortMode.entries.map { mode -> mode to stringResource(mode.labelRes()) }

    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("sort_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = sortCd,
                tint = if (current != SortMode.UPDATED_DESC) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(21.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ProvideAppLocale(language = appLanguage) {
                sortEntries.forEach { (mode, label) ->
                    val isSelected = mode == current
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = label,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            expanded = false
                            onSelect(mode)
                        },
                    )
                }
            }
        }
    }
}
