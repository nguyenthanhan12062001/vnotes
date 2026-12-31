package com.an.notes.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.CardCornerStyle
import com.an.notes.core.common.settings.CardDensity

/** Thẻ tuỳ chỉnh bố cục màn hình chính: mật độ thẻ, độ bo góc & bật/tắt Bento Dashboard. */
@Composable
fun AppearanceExtrasSection(
    cardDensity: CardDensity,
    cardCornerStyle: CardCornerStyle,
    showDashboard: Boolean,
    onSelectDensity: (CardDensity) -> Unit,
    onSelectCorner: (CardCornerStyle) -> Unit,
    onToggleDashboard: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsGroupCard(modifier = modifier.testTag("appearance_extras_section")) {
        SectionTitle(
            icon = Icons.Default.DashboardCustomize,
            text = stringResource(R.string.settings_section_layout_extras),
        )
        Text(
            text = stringResource(R.string.settings_card_density_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CardDensity.entries.forEach { d ->
                FilterChip(
                    selected = cardDensity == d,
                    onClick = { onSelectDensity(d) },
                    label = {
                        Text(
                            text = when (d) {
                                CardDensity.COMPACT -> stringResource(R.string.settings_density_compact)
                                CardDensity.COMFORTABLE -> stringResource(R.string.settings_density_comfortable)
                                CardDensity.SPACIOUS -> stringResource(R.string.settings_density_spacious)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("density_${d.name}"),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.settings_card_corner_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CardCornerStyle.entries.forEach { c ->
                FilterChip(
                    selected = cardCornerStyle == c,
                    onClick = { onSelectCorner(c) },
                    label = {
                        Text(
                            text = when (c) {
                                CardCornerStyle.SUBTLE -> stringResource(R.string.settings_corner_subtle)
                                CardCornerStyle.ROUNDED -> stringResource(R.string.settings_corner_rounded)
                                CardCornerStyle.SOFT -> stringResource(R.string.settings_corner_soft)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("corner_${c.name}"),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Spacer(Modifier.height(6.dp))

        SwitchRow(
            title = stringResource(R.string.settings_show_dashboard_title),
            description = stringResource(R.string.settings_show_dashboard_desc),
            checked = showDashboard,
            onCheckedChange = onToggleDashboard,
            switchTestTag = "toggle_dashboard_switch",
        )
    }
}
