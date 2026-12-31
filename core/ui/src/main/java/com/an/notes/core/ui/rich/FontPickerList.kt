package com.an.notes.core.ui.rich

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.settings.FontCategory
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.ui.R
import com.an.notes.core.ui.theme.AppFonts

/**
 * Danh sách chọn phông chữ tiếng Việt có xem trước trực tiếp (phân nhóm Sans / Serif / Viết tay / Mono).
 * Dùng chung cho cả Cài đặt và Editor.
 */
@Composable
fun FontPickerList(
    selected: NoteFont?,
    onSelect: (NoteFont) -> Unit,
    modifier: Modifier = Modifier,
    showSystemDefaultOption: Boolean = false,
    onSelectDefault: (() -> Unit)? = null,
) {
    val sample = stringResource(R.string.font_preview_sample)
    val categories = FontCategory.entries

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showSystemDefaultOption && onSelectDefault != null) {
            val isDefault = selected == null
            FontOptionCard(
                title = stringResource(R.string.font_use_app_default),
                sample = sample,
                font = NoteFont.BE_VIETNAM_PRO,
                selected = isDefault,
                badgeText = null,
                onClick = onSelectDefault,
            )
        }

        categories.forEach { category ->
            val fonts = NoteFont.entries.filter { it.category == category }
            if (fonts.isEmpty()) return@forEach

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(AppFonts.categoryLabelRes(category)).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            fonts.forEach { font ->
                FontOptionCard(
                    title = font.displayName,
                    sample = sample,
                    font = font,
                    selected = selected == font,
                    badgeText = if (font.supportsHandwritingStyle) {
                        stringResource(R.string.font_badge_handwriting)
                    } else {
                        null
                    },
                    onClick = { onSelect(font) },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FontOptionCard(
    title: String,
    sample: String,
    font: NoteFont,
    selected: Boolean,
    badgeText: String?,
    onClick: () -> Unit,
) {
    val family = AppFonts.fontFamily(font)
    val scale = AppFonts.sizeMultiplier(font)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    if (badgeText != null) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = sample,
                    fontFamily = family,
                    fontSize = (16f * scale).sp,
                    lineHeight = (22f * scale).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
