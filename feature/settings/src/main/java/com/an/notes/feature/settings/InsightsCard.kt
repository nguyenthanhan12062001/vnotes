package com.an.notes.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

@Immutable
data class InsightsSnapshot(
    val totalNotes: Int = 0,
    val totalWords: Int = 0,
    val checklistDone: Int = 0,
    val checklistTotal: Int = 0,
    val writingStreakDays: Int = 0,
    val attachmentSizeBytes: Long = 0L,
    val orphanCount: Int = 0,
    val orphanSizeBytes: Long = 0L,
) {
    val checklistPercent: Int
        get() = if (checklistTotal <= 0) 0 else ((checklistDone * 100f) / checklistTotal).toInt().coerceIn(0, 100)
}

/** Thẻ thống kê viết lách & dọn rác đính kèm mồ côi (100% offline). */
@Composable
fun InsightsCardContent(
    insights: InsightsSnapshot,
    busy: Boolean,
    onCleanOrphans: () -> Unit,
) {
    SectionTitle(
        icon = Icons.Default.Insights,
        text = stringResource(R.string.settings_insights_title),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatBox(
            label = stringResource(R.string.settings_insights_notes),
            value = insights.totalNotes.toString(),
            modifier = Modifier.weight(1f),
        )
        StatBox(
            label = stringResource(R.string.settings_insights_words),
            value = insights.totalWords.toString(),
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatBox(
            label = stringResource(R.string.settings_insights_checklist),
            value = if (insights.checklistTotal > 0) "${insights.checklistPercent}%" else "—",
            modifier = Modifier.weight(1f),
        )
        StatBox(
            label = stringResource(R.string.settings_insights_streak),
            value = stringResource(R.string.settings_insights_streak_days, insights.writingStreakDays),
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(12.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    R.string.settings_storage_used,
                    formatBytes(insights.attachmentSizeBytes),
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = if (insights.orphanCount > 0) {
                    stringResource(
                        R.string.settings_storage_orphans,
                        insights.orphanCount,
                        formatBytes(insights.orphanSizeBytes),
                    )
                } else {
                    stringResource(R.string.settings_storage_clean)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FilledTonalButton(
            onClick = onCleanOrphans,
            enabled = !busy && insights.orphanCount > 0,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("clean_orphans_button"),
        ) {
            Icon(
                Icons.Default.CleaningServices,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_storage_clean_btn))
        }
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}
