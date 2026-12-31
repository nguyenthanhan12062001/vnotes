package com.an.notes.feature.settings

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.ui.theme.AppFonts
import com.an.notes.core.ui.theme.NotebookPinBadge
import com.an.notes.core.ui.theme.accentSwatchColor
import com.an.notes.core.ui.theme.notebookPaper

/**
 * Thẻ xem trước trực tiếp trong Cài đặt: phản ánh ngay màu nhấn, chế độ Sáng/Tối,
 * phong cách Sổ tay / Hiện đại, kiểu giấy, phông chữ và thanh công cụ dưới đáy.
 */
@Composable
fun ThemeLivePreviewCard(
    darkTheme: Boolean,
    appStyle: AppStyle,
    paperPattern: PaperPattern,
    bottomDockStyle: BottomDockStyle,
    defaultFont: NoteFont,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val fontFamily = AppFonts.fontFamily(defaultFont)

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_preview_title),
            style = MaterialTheme.typography.labelLarge,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = scheme.background,
            border = BorderStroke(1.dp, scheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (appStyle == AppStyle.NOTEBOOK) {
                            Modifier.notebookPaper(
                                pattern = paperPattern,
                                darkTheme = darkTheme,
                                showMarginLine = true,
                                showBindingHoles = false,
                                lineSpacingDp = 18.dp,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Header thu nhỏ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "VNotes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 10.dp)
                                .clip(CircleShape)
                                .background(scheme.primaryContainer),
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(scheme.secondaryContainer),
                        )
                    }
                }

                // Hai thẻ ghi chú thu nhỏ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1.25f),
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.7f)),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_preview_note_title),
                                    fontFamily = fontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (appStyle == AppStyle.NOTEBOOK) {
                                    NotebookPinBadge(accentColor = scheme.primary)
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = stringResource(R.string.settings_preview_note_body),
                                fontFamily = fontFamily,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(0.9f),
                        shape = RoundedCornerShape(14.dp),
                        color = scheme.primaryContainer.copy(alpha = 0.7f),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onPrimaryContainer.copy(alpha = 0.55f)),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onPrimaryContainer.copy(alpha = 0.30f)),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.60f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(scheme.onPrimaryContainer.copy(alpha = 0.30f)),
                            )
                        }
                    }
                }

                // Thanh công cụ đáy thu nhỏ theo lựa chọn CLASSIC vs FLOATING_DOCK
                if (bottomDockStyle == BottomDockStyle.FLOATING_DOCK) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.6f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.CheckBox, null, Modifier.size(14.dp), tint = scheme.onSurfaceVariant)
                                Icon(Icons.Default.TextFields, null, Modifier.size(14.dp), tint = scheme.onSurfaceVariant)
                                Icon(Icons.Default.CollectionsBookmark, null, Modifier.size(14.dp), tint = scheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = scheme.primary,
                            shadowElevation = 4.dp,
                        ) {
                            Box(
                                modifier = Modifier.size(30.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Add, null, Modifier.size(16.dp), tint = scheme.onPrimary)
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = scheme.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.CheckBox, null, Modifier.size(14.dp), tint = scheme.onSurfaceVariant)
                                Icon(Icons.Default.TextFields, null, Modifier.size(14.dp), tint = scheme.onSurfaceVariant)
                                Icon(Icons.Default.CollectionsBookmark, null, Modifier.size(14.dp), tint = scheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = scheme.primary,
                            ) {
                                Box(
                                    modifier = Modifier.size(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.Add, null, Modifier.size(14.dp), tint = scheme.onPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Bộ chọn nhanh 6 màu nhấn chủ đạo ngay trong thẻ Giao diện. */
@Composable
fun AccentThemeSelector(
    selected: AccentTheme,
    dynamicColorActive: Boolean,
    darkTheme: Boolean,
    onSelect: (AccentTheme) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_accent_color_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (dynamicColorActive) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_accent_overridden_by_system),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AccentTheme.entries.forEach { preset ->
                val swatchColor = accentSwatchColor(preset, darkTheme)
                val isSelected = selected == preset && !dynamicColorActive
                val label = stringResource(
                    when (preset) {
                        AccentTheme.DEFAULT -> R.string.settings_accent_default
                        AccentTheme.OCEAN -> R.string.settings_accent_ocean
                        AccentTheme.FOREST -> R.string.settings_accent_forest
                        AccentTheme.CHERRY -> R.string.settings_accent_cherry
                        AccentTheme.AMBER -> R.string.settings_accent_amber
                        AccentTheme.LAVENDER -> R.string.settings_accent_lavender
                    },
                )
                Column(
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(preset) }
                        .padding(vertical = 4.dp)
                        .semantics { contentDescription = label }
                        .testTag("settings_accent_${preset.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
