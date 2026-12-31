package com.an.notes.feature.settings

import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.common.settings.ThemeMode

/** Trang con: Giao diện, chế độ màu (Sáng/Tối/AMOLED/Sepia) & màu nhấn chủ đạo. */
@Composable
fun SettingsAppearancePage(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    accentTheme: AccentTheme,
    isDark: Boolean,
    appStyle: AppStyle,
    paperPattern: PaperPattern,
    bottomDockStyle: BottomDockStyle,
    defaultFont: NoteFont,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectAccentTheme: (AccentTheme) -> Unit,
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicActive = dynamicColor && supportsDynamicColor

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
                icon = Icons.Default.Palette,
                text = stringResource(R.string.settings_page_theme_mode),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeModeTile(
                    label = stringResource(R.string.settings_theme_short_system),
                    icon = Icons.Default.BrightnessAuto,
                    selected = themeMode == ThemeMode.SYSTEM,
                    swatchBrush = Brush.linearGradient(
                        listOf(Color(0xFFF7F7FA), Color(0xFF1F222A)),
                    ),
                    onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                    testTag = "settings_theme_system",
                )
                ThemeModeTile(
                    label = stringResource(R.string.settings_theme_short_light),
                    icon = Icons.Default.LightMode,
                    selected = themeMode == ThemeMode.LIGHT,
                    swatchBrush = Brush.linearGradient(
                        listOf(Color(0xFFFFFFFF), Color(0xFFEAEFF8)),
                    ),
                    onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                    testTag = "settings_theme_light",
                )
                ThemeModeTile(
                    label = stringResource(R.string.settings_theme_short_dark),
                    icon = Icons.Default.DarkMode,
                    selected = themeMode == ThemeMode.DARK,
                    swatchBrush = Brush.linearGradient(
                        listOf(Color(0xFF232732), Color(0xFF16181F)),
                    ),
                    onClick = { onSelectThemeMode(ThemeMode.DARK) },
                    testTag = "settings_theme_dark",
                )
                ThemeModeTile(
                    label = stringResource(R.string.settings_theme_short_amoled),
                    icon = Icons.Default.Contrast,
                    selected = themeMode == ThemeMode.AMOLED,
                    swatchBrush = Brush.linearGradient(
                        listOf(Color(0xFF0A0A0C), Color(0xFF000000)),
                    ),
                    onClick = { onSelectThemeMode(ThemeMode.AMOLED) },
                    testTag = "settings_theme_amoled",
                )
                ThemeModeTile(
                    label = stringResource(R.string.settings_theme_short_sepia),
                    icon = Icons.Default.MenuBook,
                    selected = themeMode == ThemeMode.SEPIA,
                    swatchBrush = Brush.linearGradient(
                        listOf(Color(0xFFF7EFE0), Color(0xFFE9DBC0)),
                    ),
                    onClick = { onSelectThemeMode(ThemeMode.SEPIA) },
                    testTag = "settings_theme_sepia",
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(Modifier.height(8.dp))

            SwitchRow(
                title = stringResource(R.string.settings_dynamic_color),
                description = stringResource(
                    if (supportsDynamicColor) {
                        R.string.settings_dynamic_color_desc
                    } else {
                        R.string.settings_dynamic_color_unsupported
                    },
                ),
                checked = dynamicActive,
                enabled = supportsDynamicColor,
                onCheckedChange = onToggleDynamicColor,
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Spacer(Modifier.height(12.dp))

            AccentThemeSelector(
                selected = accentTheme,
                dynamicColorActive = dynamicActive,
                darkTheme = isDark,
                onSelect = onSelectAccentTheme,
            )
        }
    }
}

@Composable
private fun ThemeModeTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    swatchBrush: Brush,
    onClick: () -> Unit,
    testTag: String,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) scheme.primaryContainer.copy(alpha = 0.5f) else scheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(swatchBrush)
                    .border(1.dp, scheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = scheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) scheme.primary else scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
