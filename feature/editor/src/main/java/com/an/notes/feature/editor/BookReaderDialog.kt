package com.an.notes.feature.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private enum class ReaderPaperTheme(val bg: Color, val fg: Color, val labelRes: Int) {
    CREAM(Color(0xFFFAF6EE), Color(0xFF2B241B), R.string.reader_theme_cream),
    SEPIA(Color(0xFFF0E3C6), Color(0xFF3A2B1A), R.string.reader_theme_sepia),
    DARK(Color(0xFF1A1D22), Color(0xFFE5E7EB), R.string.reader_theme_dark),
    AMOLED(Color(0xFF000000), Color(0xFFF3F4F6), R.string.reader_theme_amoled),
}

/** Chia văn bản dài thành các trang đọc sách dựa theo độ dài đoạn & cỡ chữ. */
private fun paginateText(text: String, charsPerPage: Int): List<String> {
    val clean = text.trim()
    if (clean.isEmpty()) return listOf("")
    val pages = mutableListOf<String>()
    val buf = StringBuilder()
    clean.split("\n\n", "\n").forEach { para ->
        val p = para.trim()
        if (p.isEmpty()) return@forEach
        if (buf.isNotEmpty() && buf.length + p.length + 2 > charsPerPage) {
            pages += buf.toString().trim()
            buf.clear()
        }
        if (p.length > charsPerPage) {
            val words = p.split(Regex("\\s+"))
            words.forEach { w ->
                if (buf.isNotEmpty() && buf.length + w.length + 1 > charsPerPage) {
                    pages += buf.toString().trim()
                    buf.clear()
                }
                if (buf.isNotEmpty()) buf.append(' ')
                buf.append(w)
            }
            buf.append("\n\n")
        } else {
            if (buf.isNotEmpty()) buf.append("\n\n")
            buf.append(p)
        }
    }
    if (buf.isNotBlank()) pages += buf.toString().trim()
    return pages.ifEmpty { listOf("") }
}

/** Chế độ Đọc sách lật trang toàn màn hình (HorizontalPager) với theme giấy & thanh cỡ chữ. */
@Composable
fun BookReaderDialog(
    title: String,
    bodyText: String,
    onDismiss: () -> Unit,
) {
    var fontSizeSp by remember { mutableFloatStateOf(17f) }
    var paperTheme by remember { mutableStateOf(ReaderPaperTheme.SEPIA) }
    val charsPerPage = remember(fontSizeSp) {
        (980f * (17f / fontSizeSp) * (17f / fontSizeSp)).toInt().coerceIn(320, 1400)
    }
    val pages = remember(bodyText, charsPerPage) { paginateText(bodyText, charsPerPage) }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val progress = if (pages.isNotEmpty()) (pagerState.currentPage + 1).toFloat() / pages.size else 1f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(paperTheme.bg)
                .safeDrawingPadding()
                .testTag("book_reader_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("reader_close_button")) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.editor_drawing_cancel),
                            tint = paperTheme.fg,
                        )
                    }
                    Text(
                        text = title.ifBlank { stringResource(R.string.reader_title) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = paperTheme.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    )
                    Text(
                        text = stringResource(R.string.reader_page_counter, pagerState.currentPage + 1, pages.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = paperTheme.fg.copy(alpha = 0.72f),
                        modifier = Modifier.padding(end = 12.dp),
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(2.5.dp),
                    color = paperTheme.fg.copy(alpha = 0.7f),
                    trackColor = paperTheme.fg.copy(alpha = 0.14f),
                )

                // Trang lật ngang
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { pageIndex ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                    ) {
                        if (pageIndex == 0 && title.isNotBlank()) {
                            Text(
                                text = title,
                                fontSize = (fontSizeSp + 6f).sp,
                                lineHeight = (fontSizeSp + 12f).sp,
                                fontWeight = FontWeight.Bold,
                                color = paperTheme.fg,
                                modifier = Modifier.padding(bottom = 14.dp),
                            )
                        }
                        Text(
                            text = pages[pageIndex],
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.62f).sp,
                            color = paperTheme.fg,
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                }

                // Thanh điều khiển cỡ chữ & màu giấy
                Surface(
                    color = paperTheme.fg.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.TextDecrease, contentDescription = null, tint = paperTheme.fg, modifier = Modifier.size(18.dp))
                            Slider(
                                value = fontSizeSp,
                                onValueChange = { fontSizeSp = it },
                                valueRange = 14f..24f,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Rounded.TextIncrease, contentDescription = null, tint = paperTheme.fg, modifier = Modifier.size(20.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ReaderPaperTheme.entries.forEach { option ->
                                val selected = paperTheme == option
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { paperTheme = option }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("reader_theme_${option.name}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(option.bg),
                                    )
                                    Text(
                                        text = stringResource(option.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = paperTheme.fg.copy(alpha = if (selected) 1f else 0.65f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
