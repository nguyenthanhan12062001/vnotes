package com.an.notes.feature.editor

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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LowPriority
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.rich.WebLinksHelper
import com.an.notes.core.ui.locale.LocalAppLanguage
import com.an.notes.core.ui.locale.ProvideAppLocale
import com.an.notes.core.ui.rich.WebLinkVisualTransformation
import com.an.notes.core.ui.rich.openWebLinkSafely

/** Trình sửa danh sách việc cần làm phong cách Google Keep không viền. */
@Composable
fun ChecklistEditor(
    vm: EditorViewModel,
    fontFamily: FontFamily,
    fontScale: Float,
) {
    val state = vm.state
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val linkColor = MaterialTheme.colorScheme.primary
    val linkVisual = remember(linkColor) { WebLinkVisualTransformation(linkColor) }
    val removeLabel = stringResource(R.string.editor_checklist_remove)
    val openLinkLabel = stringResource(R.string.editor_cd_open_link)
    val moveUpLabel = stringResource(R.string.editor_checklist_move_up)
    val moveDownLabel = stringResource(R.string.editor_checklist_move_down)
    val doneCount = state.items.count { it.done }
    val totalCount = state.items.size

    Column(modifier = Modifier.fillMaxWidth()) {
        if (totalCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LinearProgressIndicator(
                    progress = { doneCount.toFloat() / totalCount.toFloat() },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    strokeCap = StrokeCap.Round,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.editor_checklist_done, doneCount, totalCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (doneCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (doneCount < totalCount) {
                        AssistChip(
                            onClick = vm::moveDoneItemsToBottom,
                            leadingIcon = { Icon(Icons.Default.LowPriority, null, Modifier.size(16.dp)) },
                            label = { Text(stringResource(R.string.editor_checklist_move_done)) },
                            modifier = Modifier.testTag("checklist_move_done_chip"),
                        )
                    }
                    AssistChip(
                        onClick = vm::clearDoneItems,
                        leadingIcon = { Icon(Icons.Default.CleaningServices, null, Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.editor_checklist_clear_done)) },
                        modifier = Modifier.testTag("checklist_clear_done_chip"),
                    )
                }
            }
        }

        state.items.forEachIndexed { idx, item ->
            key(item.id) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(
                        alpha = if (item.done) 0.03f else 0.06f,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = item.done,
                            onCheckedChange = { vm.toggleItem(item.id) },
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (item.text.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.editor_checklist_item_hint),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = fontFamily,
                                        fontSize = (15.5f * fontScale).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                )
                            }
                            BasicTextField(
                                value = item.text,
                                onValueChange = { vm.setItemText(item.id, it) },
                                visualTransformation = linkVisual,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = fontFamily,
                                    fontSize = (15.5f * fontScale).sp,
                                    color = if (item.done) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        val itemLinks = remember(item.text) { WebLinksHelper.findLinks(item.text) }
                        var showLinkMenu by remember { mutableStateOf(false) }
                        if (itemLinks.isNotEmpty()) {
                            Box {
                                IconButton(
                                    onClick = {
                                        if (itemLinks.size == 1) {
                                            openWebLinkSafely(context, itemLinks[0].url)
                                        } else {
                                            showLinkMenu = true
                                        }
                                    },
                                    modifier = Modifier.testTag("checklist_open_link_${item.id}"),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = openLinkLabel,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                DropdownMenu(
                                    expanded = showLinkMenu,
                                    onDismissRequest = { showLinkMenu = false },
                                ) {
                                    ProvideAppLocale(language = appLanguage) {
                                        itemLinks.forEach { link ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = link.displayText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Default.Language,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                },
                                                onClick = {
                                                    showLinkMenu = false
                                                    openWebLinkSafely(context, link.url)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (totalCount > 1) {
                            IconButton(
                                onClick = { vm.moveChecklistItem(item.id, -1) },
                                enabled = idx > 0,
                            ) {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = moveUpLabel,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = { vm.moveChecklistItem(item.id, 1) },
                                enabled = idx < totalCount - 1,
                            ) {
                                Icon(
                                    Icons.Default.ArrowDownward,
                                    contentDescription = moveDownLabel,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        IconButton(onClick = { vm.removeItem(item.id) }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = removeLabel,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        TextButton(
            onClick = { vm.addItem() },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(stringResource(R.string.editor_checklist_add))
            }
        }
    }
}
