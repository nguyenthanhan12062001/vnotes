package com.an.notes.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.CardCornerStyle
import com.an.notes.core.common.settings.CardDensity
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.ui.theme.PaperPatternPreview

/** Trang con: Phong cách (Hiện đại / Sổ tay), kiểu giấy, bố cục thẻ & thanh công cụ dưới đáy. */
@Composable
fun SettingsLayoutPage(
    appStyle: AppStyle,
    paperPattern: PaperPattern,
    pageFlipSound: Boolean,
    cardDensity: CardDensity,
    cardCornerStyle: CardCornerStyle,
    showDashboard: Boolean,
    bottomDockStyle: BottomDockStyle,
    defaultFont: NoteFont,
    isDark: Boolean,
    onSelectAppStyle: (AppStyle) -> Unit,
    onSelectPaperPattern: (PaperPattern) -> Unit,
    onTogglePageFlipSound: (Boolean) -> Unit,
    onSelectDensity: (CardDensity) -> Unit,
    onSelectCorner: (CardCornerStyle) -> Unit,
    onToggleDashboard: (Boolean) -> Unit,
    onSelectBottomDockStyle: (BottomDockStyle) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ThemeLivePreviewCard(
            darkTheme = isDark,
            appStyle = appStyle,
            paperPattern = paperPattern,
            bottomDockStyle = bottomDockStyle,
            defaultFont = defaultFont,
        )

        SettingsGroupCard {
            SectionTitle(
                icon = Icons.Default.MenuBook,
                text = stringResource(R.string.settings_section_app_style),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsSelectableTile(
                    icon = Icons.Default.GridView,
                    title = stringResource(R.string.settings_style_short_modern),
                    subtitle = stringResource(R.string.settings_style_short_modern_sub),
                    selected = appStyle == AppStyle.MODERN,
                    onClick = { onSelectAppStyle(AppStyle.MODERN) },
                    modifier = Modifier.weight(1f),
                )
                SettingsSelectableTile(
                    icon = Icons.Default.MenuBook,
                    title = stringResource(R.string.settings_style_short_notebook),
                    subtitle = stringResource(R.string.settings_style_short_notebook_sub),
                    selected = appStyle == AppStyle.NOTEBOOK,
                    onClick = { onSelectAppStyle(AppStyle.NOTEBOOK) },
                    modifier = Modifier.weight(1f),
                )
            }

            AnimatedVisibility(visible = appStyle == AppStyle.NOTEBOOK) {
                Column {
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.settings_paper_pattern_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PaperPattern.entries.forEach { pattern ->
                            val selected = paperPattern == pattern
                            Column(
                                modifier = Modifier
                                    .width(78.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable { onSelectPaperPattern(pattern) }
                                    .padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                PaperPatternPreview(
                                    pattern = pattern,
                                    darkTheme = isDark,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = paperPatternLabel(pattern),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SwitchRow(
                        title = stringResource(R.string.settings_page_flip_sound),
                        description = stringResource(R.string.settings_page_flip_sound_desc),
                        checked = pageFlipSound,
                        onCheckedChange = onTogglePageFlipSound,
                    )
                }
            }
        }

        AppearanceExtrasSection(
            cardDensity = cardDensity,
            cardCornerStyle = cardCornerStyle,
            showDashboard = showDashboard,
            onSelectDensity = onSelectDensity,
            onSelectCorner = onSelectCorner,
            onToggleDashboard = onToggleDashboard,
        )

        SettingsGroupCard {
            SectionTitle(
                icon = Icons.Default.ViewAgenda,
                text = stringResource(R.string.settings_section_bottom_dock),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsSelectableTile(
                    icon = Icons.Default.ViewStream,
                    title = stringResource(R.string.settings_dock_short_classic),
                    subtitle = stringResource(R.string.settings_dock_short_classic_sub),
                    selected = bottomDockStyle == BottomDockStyle.CLASSIC,
                    onClick = { onSelectBottomDockStyle(BottomDockStyle.CLASSIC) },
                    modifier = Modifier.weight(1f),
                )
                SettingsSelectableTile(
                    icon = Icons.Default.SpaceDashboard,
                    title = stringResource(R.string.settings_dock_short_floating),
                    subtitle = stringResource(R.string.settings_dock_short_floating_sub),
                    selected = bottomDockStyle == BottomDockStyle.FLOATING_DOCK,
                    onClick = { onSelectBottomDockStyle(BottomDockStyle.FLOATING_DOCK) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun paperPatternLabel(pattern: PaperPattern): String = when (pattern) {
    PaperPattern.RULED -> stringResource(R.string.settings_paper_ruled)
    PaperPattern.GRID -> stringResource(R.string.settings_paper_grid)
    PaperPattern.DOTTED -> stringResource(R.string.settings_paper_dotted)
    PaperPattern.BLANK -> stringResource(R.string.settings_paper_blank)
    PaperPattern.KRAFT -> stringResource(R.string.settings_paper_kraft)
    PaperPattern.VINTAGE -> stringResource(R.string.settings_paper_vintage)
    PaperPattern.BLUEPRINT -> stringResource(R.string.settings_paper_blueprint)
}
