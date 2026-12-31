package com.an.notes.feature.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.an.notes.core.common.cache.NoteParseCache
import com.an.notes.core.common.rich.NoteLinksHelper
import com.an.notes.core.common.text.SearchKey
import com.an.notes.core.data.db.NoteWithTags
import com.an.notes.core.ui.R as CoreR
import com.an.notes.core.ui.theme.noteContainerColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

private data class GraphNode(
    val noteId: Long,
    val title: String,
    val colorIndex: Int,
    val x: Float,
    val y: Float,
    val degree: Int,
)

private data class GraphEdge(
    val fromIndex: Int,
    val toIndex: Int,
)

private data class NoteGraphModel(
    val nodes: List<GraphNode>,
    val edges: List<GraphEdge>,
)

/**
 * Biểu đồ tri thức (Knowledge Graph) 100% offline vẽ bằng Compose Canvas:
 * kết nối các ghi chú liên kết qua cú pháp `[[Tên ghi chú]]`, hỗ trợ kéo/phóng to và chạm để mở.
 */
@Composable
fun NoteGraphDialog(
    notes: List<NoteWithTags>,
    onDismiss: () -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val graph by produceState(initialValue = NoteGraphModel(emptyList(), emptyList()), notes) {
        value = withContext(Dispatchers.Default) { buildNoteGraph(notes) }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var selectedNodeIndex by remember { mutableStateOf<Int?>(null) }

    val primary = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val nodeColors = List(12) { idx ->
        if (idx == 0) primary else noteContainerColor(idx)
    }
    val textMeasurer = rememberTextMeasurer()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("graph_close_button"),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(CoreR.string.action_close),
                        )
                    }
                    Icon(
                        Icons.Default.Hub,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.notes_graph_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(
                                R.string.notes_graph_stats,
                                graph.nodes.size,
                                graph.edges.size,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            scale = 1f
                            panOffset = Offset.Zero
                            selectedNodeIndex = null
                        },
                        modifier = Modifier.testTag("graph_reset_view_button"),
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.notes_graph_reset),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                ) {
                    if (graph.nodes.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Default.Hub,
                                contentDescription = null,
                                tint = onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = stringResource(R.string.notes_graph_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { canvasSize = it }
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        scale = (scale * zoom).coerceIn(0.45f, 3.0f)
                                        panOffset += pan
                                    }
                                }
                                .pointerInput(graph, canvasSize, scale, panOffset) {
                                    detectTapGestures { tap ->
                                        val cx = canvasSize.width / 2f
                                        val cy = canvasSize.height / 2f
                                        val baseRadius = (minOf(canvasSize.width, canvasSize.height) * 0.36f)
                                            .coerceAtLeast(100f)
                                        var bestIdx: Int? = null
                                        var bestDist = 42.dp.toPx()
                                        graph.nodes.forEachIndexed { idx, node ->
                                            val sx = cx + panOffset.x + node.x * baseRadius * scale
                                            val sy = cy + panOffset.y + node.y * baseRadius * scale
                                            val d = hypot(tap.x - sx, tap.y - sy)
                                            if (d < bestDist) {
                                                bestDist = d
                                                bestIdx = idx
                                            }
                                        }
                                        selectedNodeIndex = bestIdx
                                    }
                                },
                        ) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val baseRadius = (minOf(size.width, size.height) * 0.36f)
                                .coerceAtLeast(100f)

                            fun toScreen(node: GraphNode): Offset = Offset(
                                x = cx + panOffset.x + node.x * baseRadius * scale,
                                y = cy + panOffset.y + node.y * baseRadius * scale,
                            )

                            val connectedSet = HashSet<Int>()
                            val activeSel = selectedNodeIndex
                            if (activeSel != null) {
                                connectedSet.add(activeSel)
                                graph.edges.forEach { edge ->
                                    if (edge.fromIndex == activeSel) connectedSet.add(edge.toIndex)
                                    if (edge.toIndex == activeSel) connectedSet.add(edge.fromIndex)
                                }
                            }

                            // 1. Vẽ các cạnh liên kết
                            graph.edges.forEach { edge ->
                                val from = toScreen(graph.nodes[edge.fromIndex])
                                val to = toScreen(graph.nodes[edge.toIndex])
                                val isHighlighted = activeSel != null &&
                                    (edge.fromIndex == activeSel || edge.toIndex == activeSel)
                                val edgeColor = when {
                                    isHighlighted -> primary.copy(alpha = 0.9f)
                                    activeSel != null -> outlineColor.copy(alpha = 0.25f)
                                    else -> primary.copy(alpha = 0.38f)
                                }
                                drawLine(
                                    color = edgeColor,
                                    start = from,
                                    end = to,
                                    strokeWidth = (if (isHighlighted) 2.6.dp else 1.4.dp).toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }

                            // 2. Vẽ các nút ghi chú & nhãn
                            graph.nodes.forEachIndexed { idx, node ->
                                val pos = toScreen(node)
                                val isSelected = idx == activeSel
                                val isDimmed = activeSel != null && idx !in connectedSet
                                val radiusDp = (10f + (node.degree * 2.2f).coerceAtMost(12f)).dp
                                val radiusPx = radiusDp.toPx() * scale.coerceIn(0.75f, 1.35f)
                                val fill = nodeColors.getOrElse(node.colorIndex) { primary }

                                if (isSelected) {
                                    drawCircle(
                                        color = primary.copy(alpha = 0.22f),
                                        radius = radiusPx + 8.dp.toPx(),
                                        center = pos,
                                    )
                                }
                                drawCircle(
                                    color = fill.copy(alpha = if (isDimmed) 0.28f else 1f),
                                    radius = radiusPx,
                                    center = pos,
                                )
                                drawCircle(
                                    color = if (isSelected) primary else surfaceColor.copy(alpha = 0.9f),
                                    radius = radiusPx,
                                    center = pos,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                                        width = (if (isSelected) 2.5.dp else 1.5.dp).toPx(),
                                    ),
                                )

                                val label = node.title.ifBlank { "—" }.take(18)
                                val measured = textMeasurer.measure(
                                    text = label,
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected || node.degree > 0) FontWeight.SemiBold else FontWeight.Normal,
                                        color = onSurface.copy(alpha = if (isDimmed) 0.25f else 0.88f),
                                    ),
                                )
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(
                                        x = pos.x - measured.size.width / 2f,
                                        y = pos.y + radiusPx + 4.dp.toPx(),
                                    ),
                                )
                            }
                        }

                        if (graph.edges.isEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(16.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                            ) {
                                Text(
                                    text = stringResource(R.string.notes_graph_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }

                        val sel = selectedNodeIndex?.let { graph.nodes.getOrNull(it) }
                        if (sel != null) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.6f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(nodeColors.getOrElse(sel.colorIndex) { primary }),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sel.title.ifBlank { stringResource(R.string.notes_graph_untitled) },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = stringResource(R.string.notes_graph_connections, sel.degree),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = onSurfaceVariant,
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onOpenNote(sel.noteId)
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("graph_open_note_button"),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.notes_graph_open))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildNoteGraph(rows: List<NoteWithTags>): NoteGraphModel {
    val eligible = rows
        .filter { !it.note.trashed && !it.note.locked }
        .take(60)
    if (eligible.isEmpty()) return NoteGraphModel(emptyList(), emptyList())

    val n = eligible.size
    val titleIndex = HashMap<String, Int>()
    eligible.forEachIndexed { idx, row ->
        val key = SearchKey.normalize(row.note.title)
        if (key.isNotEmpty() && key !in titleIndex) {
            titleIndex[key] = idx
        }
    }

    val edgeSet = LinkedHashSet<Pair<Int, Int>>()
    val degree = IntArray(n)
    eligible.forEachIndexed { fromIdx, row ->
        val body = row.note.body
        if (!body.contains("[[")) return@forEachIndexed
        val text = NoteParseCache.richPlainText(row.note.id, row.note.updatedAt, body)
        val links = NoteLinksHelper.extractWikiLinks(text)
        links.forEach { linkTitle ->
            val targetIdx = titleIndex[SearchKey.normalize(linkTitle)]
            if (targetIdx != null && targetIdx != fromIdx) {
                val pair = fromIdx to targetIdx
                if (edgeSet.add(pair)) {
                    degree[fromIdx]++
                    degree[targetIdx]++
                }
            }
        }
    }

    // Khởi tạo trên vòng tròn đều, sau đó tinh chỉnh bằng mô phỏng lực nhẹ (Fruchterman-Reingold).
    val x = FloatArray(n)
    val y = FloatArray(n)
    for (i in 0 until n) {
        val angle = (2.0 * PI * i / n.coerceAtLeast(1)) - PI / 2.0
        val ring = if (degree[i] > 0) 0.55f else 0.92f
        x[i] = (cos(angle) * ring).toFloat()
        y[i] = (sin(angle) * ring).toFloat()
    }

    val dx = FloatArray(n)
    val dy = FloatArray(n)
    val edges = edgeSet.map { GraphEdge(it.first, it.second) }
    val iterations = if (n <= 40) 55 else 30
    val k = sqrt(2.4f / n.coerceAtLeast(1)).coerceAtLeast(0.28f)

    for (iter in 0 until iterations) {
        dx.fill(0f)
        dy.fill(0f)
        val temp = 0.08f * (1f - iter.toFloat() / iterations)

        // Lực đẩy giữa mọi cặp nút
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                val vx = x[i] - x[j]
                val vy = y[i] - y[j]
                val dist = hypot(vx, vy).coerceAtLeast(0.05f)
                val force = (k * k) / dist * 0.12f
                val fx = (vx / dist) * force
                val fy = (vy / dist) * force
                dx[i] += fx
                dy[i] += fy
                dx[j] -= fx
                dy[j] -= fy
            }
        }

        // Lực hút dọc theo cạnh liên kết
        edges.forEach { edge ->
            val vx = x[edge.toIndex] - x[edge.fromIndex]
            val vy = y[edge.toIndex] - y[edge.fromIndex]
            val dist = hypot(vx, vy).coerceAtLeast(0.05f)
            val force = (dist * dist) / k * 0.35f
            val fx = (vx / dist) * force
            val fy = (vy / dist) * force
            dx[edge.fromIndex] += fx
            dy[edge.fromIndex] += fy
            dx[edge.toIndex] -= fx
            dy[edge.toIndex] -= fy
        }

        // Kéo nhẹ về tâm để không văng khỏi màn hình
        for (i in 0 until n) {
            dx[i] -= x[i] * 0.08f
            dy[i] -= y[i] * 0.08f
            val disp = hypot(dx[i], dy[i]).coerceAtLeast(0.001f)
            val step = disp.coerceAtMost(temp)
            x[i] = (x[i] + (dx[i] / disp) * step).coerceIn(-1.25f, 1.25f)
            y[i] = (y[i] + (dy[i] / disp) * step).coerceIn(-1.25f, 1.25f)
        }
    }

    val nodes = eligible.mapIndexed { idx, row ->
        GraphNode(
            noteId = row.note.id,
            title = row.note.title,
            colorIndex = row.note.color,
            x = x[idx],
            y = y[idx],
            degree = degree[idx],
        )
    }
    return NoteGraphModel(nodes, edges)
}
