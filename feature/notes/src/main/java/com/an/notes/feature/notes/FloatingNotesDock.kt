package com.an.notes.feature.notes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Thanh công cụ nổi hình viên thuốc kết hợp nút Speed Dial (+) bung 4 lựa chọn tạo nhanh:
 * Ghi chú chữ, Danh sách việc, Vẽ tay và Ghi âm.
 */
@Composable
fun BoxScope.FloatingNotesDockOverlay(
    speedDialOpen: Boolean,
    isNotebookMode: Boolean,
    onToggleSpeedDial: (Boolean) -> Unit,
    onNewText: () -> Unit,
    onNewChecklist: () -> Unit,
    onNewDrawing: () -> Unit,
    onNewAudio: () -> Unit,
    onOpenTemplates: () -> Unit,
    onEmptyTrash: (() -> Unit)?,
) {
    BackHandler(enabled = speedDialOpen) {
        onToggleSpeedDial(false)
    }

    AnimatedVisibility(
        visible = speedDialOpen,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { onToggleSpeedDial(false) },
                ),
        )
    }

    val fabRotation by animateFloatAsState(
        targetValue = if (speedDialOpen) 45f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "speed_dial_fab_rotation",
    )

    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = speedDialOpen,
            enter = fadeIn(tween(180)) +
                slideInVertically(tween(220)) { it / 3 } +
                scaleIn(initialScale = 0.9f),
            exit = fadeOut(tween(130)) +
                slideOutVertically(tween(150)) { it / 4 } +
                scaleOut(targetScale = 0.9f),
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(end = 2.dp),
            ) {
                SpeedDialItem(
                    label = stringResource(R.string.notes_dial_audio),
                    icon = Icons.Default.Mic,
                    testTag = "speed_dial_audio",
                    onClick = {
                        onToggleSpeedDial(false)
                        onNewAudio()
                    },
                )
                SpeedDialItem(
                    label = stringResource(R.string.notes_dial_drawing),
                    icon = Icons.Default.Brush,
                    testTag = "speed_dial_drawing",
                    onClick = {
                        onToggleSpeedDial(false)
                        onNewDrawing()
                    },
                )
                SpeedDialItem(
                    label = stringResource(R.string.notes_dial_checklist),
                    icon = Icons.Default.CheckBox,
                    testTag = "speed_dial_checklist",
                    onClick = {
                        onToggleSpeedDial(false)
                        onNewChecklist()
                    },
                )
                SpeedDialItem(
                    label = stringResource(R.string.notes_dial_text),
                    icon = Icons.Default.TextFields,
                    testTag = "speed_dial_text",
                    onClick = {
                        onToggleSpeedDial(false)
                        onNewText()
                    },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                shadowElevation = 8.dp,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onNewChecklist,
                        modifier = Modifier.testTag("quick_checklist_button"),
                    ) {
                        Icon(
                            Icons.Default.CheckBox,
                            contentDescription = stringResource(R.string.notes_new_checklist),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onNewText,
                        modifier = Modifier.testTag("quick_rich_note_button"),
                    ) {
                        Icon(
                            Icons.Default.TextFields,
                            contentDescription = stringResource(R.string.notes_new_formatted),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onNewDrawing,
                        modifier = Modifier.testTag("quick_drawing_button"),
                    ) {
                        Icon(
                            Icons.Default.Brush,
                            contentDescription = stringResource(R.string.notes_dial_drawing),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onOpenTemplates,
                        modifier = Modifier.testTag("open_templates_button"),
                    ) {
                        Icon(
                            Icons.Default.Bookmarks,
                            contentDescription = stringResource(R.string.notes_templates_title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (onEmptyTrash != null) {
                        IconButton(
                            onClick = onEmptyTrash,
                            modifier = Modifier.testTag("empty_trash_button"),
                        ) {
                            Icon(
                                Icons.Default.DeleteForever,
                                contentDescription = stringResource(R.string.notes_cd_empty_trash),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            FloatingActionButton(
                onClick = { onToggleSpeedDial(!speedDialOpen) },
                shape = if (isNotebookMode) RoundedCornerShape(16.dp) else CircleShape,
                containerColor = if (speedDialOpen) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                contentColor = if (speedDialOpen) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                modifier = Modifier.testTag("new_note_fab"),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(
                        if (speedDialOpen) R.string.notes_cd_close_fab else R.string.notes_new,
                    ),
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { rotationZ = fabRotation },
                )
            }
        }
    }
}

@Composable
private fun SpeedDialItem(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 5.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.testTag("${testTag}_label"),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
