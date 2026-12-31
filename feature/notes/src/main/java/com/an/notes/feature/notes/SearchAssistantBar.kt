package com.an.notes.feature.notes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.text.SmartTextAnalyzer

private data class SmartChipSpec(
    val token: String,
    val labelRes: Int,
    val icon: ImageVector,
    val isActive: (String) -> Boolean,
)

/**
 * Thanh gợi ý tìm kiếm thông minh & lịch sử truy vấn gần đây:
 * - Bật/tắt nhanh `has:ảnh`, `has:việc`, `has:âm`, `has:bảng`, `chưa xong`.
 * - Hiện các từ khoá tìm gần đây khi ô tìm kiếm đang mở.
 */
@Composable
fun SearchAssistantBar(
    query: String,
    recentQueries: List<String>,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val parsed = remember(query) { SmartTextAnalyzer.parseSmartSearchQuery(query) }
    val specs = remember {
        listOf(
            SmartChipSpec("has:ảnh", R.string.search_chip_image, Icons.Rounded.Image) { q ->
                SmartTextAnalyzer.parseSmartSearchQuery(q).requireImage
            },
            SmartChipSpec("has:việc", R.string.search_chip_checklist, Icons.Rounded.Checklist) { q ->
                SmartTextAnalyzer.parseSmartSearchQuery(q).requireChecklist
            },
            SmartChipSpec("has:âm", R.string.search_chip_audio, Icons.Rounded.Mic) { q ->
                SmartTextAnalyzer.parseSmartSearchQuery(q).requireAudio
            },
            SmartChipSpec("has:bảng", R.string.search_chip_table, Icons.Rounded.TableChart) { q ->
                SmartTextAnalyzer.parseSmartSearchQuery(q).requireTable
            },
            SmartChipSpec("undone", R.string.search_chip_undone, Icons.Rounded.PendingActions) { q ->
                SmartTextAnalyzer.parseSmartSearchQuery(q).requireUndone
            },
        )
    }

    fun toggleToken(token: String) {
        val active = specs.firstOrNull { it.token == token }?.isActive?.invoke(query) == true
        val tokens = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.toMutableList()
        if (active) {
            val cleaned = tokens.filterNot { tok ->
                val p = SmartTextAnalyzer.parseSmartSearchQuery(tok)
                when (token) {
                    "has:ảnh" -> p.requireImage
                    "has:việc" -> p.requireChecklist && !p.requireUndone
                    "has:âm" -> p.requireAudio
                    "has:bảng" -> p.requireTable
                    "undone" -> p.requireUndone
                    else -> tok.equals(token, ignoreCase = true)
                }
            }.joinToString(" ")
            onQueryChange(
                if (token == "undone") {
                    cleaned.replace("chưa xong", "", ignoreCase = true)
                        .replace("chua xong", "", ignoreCase = true)
                        .trim()
                } else cleaned,
            )
        } else {
            val joined = (tokens + token).joinToString(" ")
            onQueryChange(joined)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            specs.forEach { spec ->
                val selected = spec.isActive(query)
                FilterChip(
                    selected = selected,
                    onClick = { toggleToken(spec.token) },
                    leadingIcon = {
                        Icon(
                            imageVector = spec.icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(stringResource(spec.labelRes)) },
                    modifier = Modifier.testTag("search_chip_${spec.token}"),
                )
            }
        }

        if (query.isBlank() && recentQueries.isNotEmpty() && !parsed.hasStructuredFilters) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.search_recent_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                recentQueries.forEach { recent ->
                    AssistChip(
                        onClick = { onQueryChange(recent) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        label = { Text(recent) },
                    )
                }
            }
        }
    }
}
