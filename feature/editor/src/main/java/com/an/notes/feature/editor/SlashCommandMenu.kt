package com.an.notes.feature.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.text.SearchKey

enum class SlashCommand {
    H1, H2, QUOTE, CALLOUT_NOTE, CALLOUT_TIP,
    BULLET, NUMBERED, CHECKLIST, DIVIDER,
    TABLE, DRAWING, VOICE_MEMO, WIKI_LINK,
}

data class SlashTrigger(
    val startIndex: Int,
    val endIndex: Int,
    val query: String,
)

/** Tìm lệnh `/` đang gõ ngay trước con trỏ (chỉ kích hoạt ở đầu dòng hoặc sau khoảng trắng). */
fun detectSlashTrigger(text: String, cursor: Int): SlashTrigger? {
    val safeCursor = cursor.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', safeCursor - 1).let { if (it < 0) 0 else it + 1 }
    val segment = text.substring(lineStart, safeCursor)
    val slashOffset = segment.lastIndexOf('/')
    if (slashOffset < 0) return null
    val absSlash = lineStart + slashOffset
    if (absSlash > 0) {
        val prev = text[absSlash - 1]
        if (!prev.isWhitespace()) return null
    }
    val q = text.substring(absSlash + 1, safeCursor)
    if (q.length > 18 || q.any { it.isWhitespace() || it == '/' }) return null
    return SlashTrigger(startIndex = absSlash, endIndex = safeCursor, query = q)
}

private data class SlashOption(
    val command: SlashCommand,
    val labelRes: Int,
    val keywords: String,
    val icon: ImageVector,
)

private val slashOptions = listOf(
    SlashOption(SlashCommand.H1, R.string.slash_h1, "h1 heading tieu de 1", Icons.Rounded.Title),
    SlashOption(SlashCommand.H2, R.string.slash_h2, "h2 heading tieu de 2", Icons.Rounded.Title),
    SlashOption(SlashCommand.QUOTE, R.string.slash_quote, "quote trich dan", Icons.Rounded.FormatQuote),
    SlashOption(SlashCommand.CALLOUT_NOTE, R.string.slash_callout_note, "note callout ghi chu", Icons.Rounded.Info),
    SlashOption(SlashCommand.CALLOUT_TIP, R.string.slash_callout_tip, "tip meo callout", Icons.Rounded.Lightbulb),
    SlashOption(SlashCommand.BULLET, R.string.slash_bullet, "bullet list danh sach", Icons.AutoMirrored.Rounded.FormatListBulleted),
    SlashOption(SlashCommand.NUMBERED, R.string.slash_numbered, "numbered list so", Icons.Rounded.FormatListNumbered),
    SlashOption(SlashCommand.CHECKLIST, R.string.slash_checklist, "todo check viec", Icons.Rounded.CheckBox),
    SlashOption(SlashCommand.DIVIDER, R.string.slash_divider, "hr divider ke ngang", Icons.Rounded.HorizontalRule),
    SlashOption(SlashCommand.TABLE, R.string.slash_table, "table bang", Icons.Rounded.TableChart),
    SlashOption(SlashCommand.DRAWING, R.string.slash_drawing, "draw sketch ve", Icons.Rounded.Draw),
    SlashOption(SlashCommand.VOICE_MEMO, R.string.slash_voice, "audio voice mic ghi am", Icons.Rounded.Mic),
    SlashOption(SlashCommand.WIKI_LINK, R.string.slash_link, "link wiki lien ket", Icons.Rounded.Link),
)

/** Menu nổi gợi ý chèn khối nhanh khi người dùng gõ `/` trong trình soạn thảo. */
@Composable
fun SlashCommandMenu(
    trigger: SlashTrigger,
    onSelect: (SlashCommand) -> Unit,
    modifier: Modifier = Modifier,
) {
    val needle = remember(trigger.query) { SearchKey.normalize(trigger.query) }
    val filtered = remember(needle) {
        if (needle.isEmpty()) slashOptions
        else slashOptions.filter { SearchKey.matches(it.keywords, needle) }
    }
    if (filtered.isEmpty()) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("slash_command_menu"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 6.dp,
    ) {
        Column {
            Text(
                text = stringResource(R.string.slash_menu_title),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
            LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                items(filtered, key = { it.command.name }) { opt ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(opt.command) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("slash_cmd_${opt.command.name}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = opt.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = stringResource(opt.labelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}
