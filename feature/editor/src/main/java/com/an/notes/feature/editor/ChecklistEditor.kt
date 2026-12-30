package com.an.notes.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Trình sửa danh sách việc cần làm. */
@Composable
fun ChecklistEditor(vm: EditorViewModel) {
    val state = vm.state
    val removeLabel = stringResource(R.string.editor_checklist_remove)
    Column(modifier = Modifier.fillMaxWidth()) {
        state.items.forEach { item ->
            key(item.id) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = item.done, onCheckedChange = { vm.toggleItem(item.id) })
                    OutlinedTextField(
                        value = item.text,
                        onValueChange = { vm.setItemText(item.id, it) },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(stringResource(R.string.editor_checklist_item_hint)) },
                        maxLines = 4,
                    )
                    IconButton(onClick = { vm.removeItem(item.id) }) {
                        Icon(Icons.Default.Close, contentDescription = removeLabel)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { vm.addItem() }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text(stringResource(R.string.editor_checklist_add))
            }
            AssistChip(
                onClick = { },
                label = {
                    Text(
                        stringResource(
                            R.string.editor_checklist_done,
                            state.items.count { it.done },
                            state.items.size,
                        ),
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Checklist,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
            )
        }
    }
}
