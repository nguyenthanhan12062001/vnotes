package com.an.notes.feature.notes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.ui.R as CoreR

/** Navigation Drawer chuyên nghiệp cho màn hình chính (Filters, Notebooks, Tags, Shortcuts). */
@Composable
fun NotesDrawerSheet(
    state: NotesUiState,
    summary: DashboardSummary,
    notebooks: List<String>,
    tags: List<String>,
    onSelectAll: () -> Unit,
    onSelectFavorites: () -> Unit,
    onSelectReminders: () -> Unit,
    onSelectLocked: () -> Unit,
    onSelectArchived: () -> Unit,
    onSelectTrash: () -> Unit,
    onSelectNotebook: (String) -> Unit,
    onSelectTag: (String) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGraph: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    isOpen: Boolean = true,
) {
    val isAllSelected = state.filter == NoteFilter.ACTIVE &&
        !state.favoritesOnly && !state.remindersOnly && !state.lockedOnly &&
        state.selectedNotebook == null && state.selectedTag == null

    ModalDrawerSheet(
        modifier = modifier.fillMaxHeight().testTag("notes_drawer_sheet"),
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
        ) {
            DrawerBrandHeader(
                activeCount = summary.activeCount,
                isOpen = isOpen,
            )

            Spacer(Modifier.height(8.dp))
            DrawerSectionLabel(stringResource(R.string.drawer_section_filters))

            DrawerRow(
                icon = Icons.Outlined.Description,
                label = stringResource(R.string.notes_filter_active),
                count = summary.activeCount,
                selected = isAllSelected,
                tag = "drawer_all",
                onClick = onSelectAll,
            )
            DrawerRow(
                icon = Icons.Outlined.StarOutline,
                label = stringResource(R.string.notes_filter_favorites),
                count = summary.favoritesCount,
                selected = state.favoritesOnly,
                tag = "drawer_favorites",
                onClick = onSelectFavorites,
            )
            DrawerRow(
                icon = Icons.Outlined.NotificationsActive,
                label = stringResource(R.string.notes_filter_reminders),
                count = summary.remindersCount,
                selected = state.remindersOnly,
                tag = "drawer_reminders",
                onClick = onSelectReminders,
            )
            DrawerRow(
                icon = Icons.Outlined.Lock,
                label = stringResource(R.string.notes_filter_locked),
                count = summary.lockedCount,
                selected = state.lockedOnly,
                tag = "drawer_locked",
                onClick = onSelectLocked,
            )
            DrawerRow(
                icon = Icons.Outlined.Archive,
                label = stringResource(R.string.notes_filter_archived),
                count = summary.archivedCount,
                selected = state.filter == NoteFilter.ARCHIVED,
                tag = "drawer_archived",
                onClick = onSelectArchived,
            )
            DrawerRow(
                icon = Icons.Outlined.DeleteOutline,
                label = stringResource(R.string.drawer_trash),
                count = summary.trashCount,
                selected = state.filter == NoteFilter.TRASH,
                tag = "drawer_trash",
                onClick = onSelectTrash,
            )

            if (notebooks.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
                DrawerSectionLabel(stringResource(R.string.notebook_covers_title))
                notebooks.forEach { notebook ->
                    DrawerRow(
                        icon = Icons.Outlined.Folder,
                        label = notebook,
                        count = summary.notebookCounts[notebook] ?: 0,
                        selected = state.selectedNotebook == notebook,
                        tag = "drawer_nb_$notebook",
                        onClick = { onSelectNotebook(notebook) },
                    )
                }
            }

            if (tags.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
                DrawerSectionLabel(stringResource(R.string.drawer_section_tags))
                tags.take(12).forEach { tag ->
                    DrawerRow(
                        icon = Icons.Outlined.Label,
                        label = "#$tag",
                        count = summary.tagCounts[tag] ?: 0,
                        selected = state.selectedTag == tag,
                        tag = "drawer_tag_$tag",
                        onClick = { onSelectTag(tag) },
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
            DrawerSectionLabel(stringResource(R.string.drawer_section_shortcuts))

            DrawerRow(
                icon = Icons.Outlined.Search,
                label = stringResource(R.string.cmd_palette_title),
                count = null,
                selected = false,
                tag = "drawer_command_palette",
                onClick = onOpenCommandPalette,
            )
            DrawerRow(
                icon = Icons.Rounded.AutoAwesome,
                label = stringResource(R.string.notes_templates_title),
                count = null,
                selected = false,
                tag = "drawer_templates",
                onClick = onOpenTemplates,
            )
            DrawerRow(
                icon = Icons.Outlined.Hub,
                label = stringResource(R.string.notes_graph_title),
                count = null,
                selected = false,
                tag = "drawer_graph",
                onClick = onOpenGraph,
            )
            DrawerRow(
                icon = Icons.Outlined.Settings,
                label = stringResource(R.string.drawer_settings),
                count = null,
                selected = false,
                tag = "drawer_settings",
                onClick = onOpenSettings,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Header thương hiệu VNotes trong menu trượt: dùng logo thật của app kèm hiệu ứng
 * **Text Reveal Animation chậm rãi** (1200ms) mỗi khi mở menu.
 */
@Composable
private fun DrawerBrandHeader(
    activeCount: Int,
    isOpen: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val displayFont = MaterialTheme.typography.headlineMedium.fontFamily
    val brandText = stringResource(R.string.drawer_brand_title)
    val reveal = remember { Animatable(0f) }

    LaunchedEffect(isOpen) {
        if (isOpen) {
            reveal.snapTo(0f)
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            )
        } else {
            reveal.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing),
            )
        }
    }

    val progress = reveal.value
    val animatedWordmark = remember(progress, scheme.primary, scheme.secondary, scheme.tertiary, displayFont, brandText) {
        buildAnnotatedString {
            brandText.forEachIndexed { index, ch ->
                val charAlpha = ((progress * 1.55f) - index * 0.11f).coerceIn(0f, 1f)
                val color = if (index == 0) {
                    scheme.secondary
                } else {
                    val denom = (brandText.length - 2).coerceAtLeast(1).toFloat()
                    lerp(scheme.primary, scheme.tertiary, ((index - 1) / denom).coerceIn(0f, 1f))
                }
                withStyle(
                    SpanStyle(
                        color = color.copy(alpha = charAlpha),
                        fontFamily = displayFont,
                        fontWeight = if (index == 0) FontWeight.Black else FontWeight.ExtraBold,
                        fontSize = if (index == 0) 27.sp else 24.5.sp,
                        letterSpacing = if (index == 0) (-0.2).sp else (-0.5).sp,
                    ),
                ) {
                    append(ch)
                }
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainer,
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            scheme.primaryContainer.copy(alpha = 0.35f),
                            scheme.surfaceContainer,
                        ),
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.graphicsLayer {
                    val scale = 0.85f + 0.15f * progress
                    scaleX = scale
                    scaleY = scale
                    alpha = progress.coerceIn(0.25f, 1f)
                },
            ) {
                Image(
                    painter = painterResource(CoreR.drawable.img_vnotes_logo),
                    contentDescription = stringResource(CoreR.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.clipToBounds()) {
                    Text(
                        text = animatedWordmark,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .graphicsLayer {
                                translationY = (1f - progress) * 8.dp.toPx()
                            }
                            .drawWithContent {
                                val fraction = (progress * 1.12f).coerceIn(0f, 1f)
                                clipRect(right = size.width * fraction) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                            .testTag("drawer_brand_wordmark"),
                    )
                }
                Text(
                    text = stringResource(R.string.drawer_brand_subtitle, activeCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer {
                        alpha = ((progress - 0.25f) * 1.4f).coerceIn(0f, 1f)
                    },
                )
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
    )
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    count: Int?,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    NavigationDrawerItem(
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
        label = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (count != null && count > 0) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding).testTag(tag),
    )
}
