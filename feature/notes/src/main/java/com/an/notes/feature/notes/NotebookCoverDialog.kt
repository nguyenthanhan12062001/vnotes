package com.an.notes.feature.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.NotebookCoverStyle
import com.an.notes.core.data.db.NotebookEntity
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.theme.NotebookCoverCard
import com.an.notes.core.ui.theme.notebookCoverBaseColor

/** Hộp thoại tuỳ chỉnh bìa sổ tay thật: màu bìa, chất liệu & nhãn dán gáy sách. */
@Composable
fun NotebookCoverDialog(
    notebookName: String,
    noteCount: Int,
    existing: NotebookEntity?,
    onDismiss: () -> Unit,
    onSave: (NotebookEntity) -> Unit,
) {
    var coverColor by remember(existing) { mutableIntStateOf(existing?.coverColor ?: 1) }
    var coverStyle by remember(existing) {
        mutableStateOf(NotebookCoverStyle.fromName(existing?.coverStyle))
    }
    var spineLabel by remember(existing) { mutableStateOf(existing?.spineLabel ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notebook_cover_dialog_title, notebookName)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    NotebookCoverCard(
                        name = notebookName,
                        noteCount = noteCount,
                        coverColorIndex = coverColor,
                        coverStyle = coverStyle,
                        spineLabel = spineLabel,
                        selected = false,
                        onClick = {},
                    )
                }

                OutlinedTextField(
                    value = spineLabel,
                    onValueChange = { spineLabel = it.take(24) },
                    label = { Text(stringResource(R.string.notebook_cover_spine_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = stringResource(R.string.notebook_cover_style_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NotebookCoverStyle.entries.forEach { st ->
                        FilterChip(
                            selected = coverStyle == st,
                            onClick = { coverStyle = st },
                            label = {
                                Text(
                                    when (st) {
                                        NotebookCoverStyle.LEATHER -> stringResource(R.string.notebook_style_leather)
                                        NotebookCoverStyle.LINEN -> stringResource(R.string.notebook_style_linen)
                                        NotebookCoverStyle.KRAFT -> stringResource(R.string.notebook_style_kraft)
                                        NotebookCoverStyle.MARBLE -> stringResource(R.string.notebook_style_marble)
                                    },
                                )
                            },
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.notebook_cover_color_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (idx in 0..11) {
                        val selected = coverColor == idx
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(notebookCoverBaseColor(idx))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.25f),
                                    shape = CircleShape,
                                )
                                .clickable { coverColor = idx },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (idx == 11) Color.Black else Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        NotebookEntity(
                            name = notebookName,
                            coverColor = coverColor,
                            coverStyle = coverStyle.name,
                            spineLabel = spineLabel.trim(),
                        ),
                    )
                },
            ) { Text(stringResource(CoreR.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(CoreR.string.action_cancel)) }
        },
    )
}
