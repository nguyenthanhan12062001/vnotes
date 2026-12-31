package com.an.notes.feature.editor

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.an.notes.core.common.model.DrawingPoint
import com.an.notes.core.common.model.DrawingStrokeData
import com.an.notes.core.common.model.DrawingTool
import com.an.notes.core.common.model.SavedDrawingData
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private data class DrawStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float,
    val tool: DrawingTool = DrawingTool.PEN,
)

private val BrushPalette = listOf(
    Color(0xFF1F2328), // Đen mực
    Color(0xFF8C3B2B), // Đỏ da thuộc
    Color(0xFF1E56A0), // Xanh bút bi
    Color(0xFF1B7F5C), // Xanh lá
    Color(0xFFC27803), // Cam đất
    Color(0xFFEAB308), // Vàng bút dạ quang
    Color(0xFF6D28D9), // Tím
    Color(0xFFBE185D), // Hồng đậm
    Color(0xFF64748B), // Xám bút chì
)

/**
 * Bảng vẽ phác thảo vector 100% offline:
 * - Bút thường, Bút dạ quang (bán trong suốt), Tẩy.
 * - Hình khối: Đường thẳng, Hình chữ nhật, Hình tròn, Mũi tên.
 * - Phóng to / kéo canvas (Zoom & Pan).
 * - Hoàn tác / Làm lại và lưu kèm dữ liệu vector để mở lại chỉnh sửa.
 */
@Composable
fun DrawingDialog(
    paperBackground: Color = Color(0xFFFAF6EC),
    initialDrawing: SavedDrawingData? = null,
    onDismiss: () -> Unit,
    onSave: (Bitmap, SavedDrawingData) -> Unit,
) {
    val strokes = remember(initialDrawing) {
        mutableStateListOf<DrawStroke>().apply {
            initialDrawing?.strokes?.forEach { s ->
                add(
                    DrawStroke(
                        points = s.points.map { Offset(it.x, it.y) },
                        color = Color(s.colorArgb),
                        widthPx = s.widthPx,
                        tool = s.tool,
                    ),
                )
            }
        }
    }
    val redoStack = remember { mutableStateListOf<DrawStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(BrushPalette.first()) }
    var brushWidth by remember { mutableFloatStateOf(7f) }
    var selectedTool by remember { mutableStateOf(DrawingTool.PEN) }
    var panZoomMode by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember {
        mutableStateOf(
            if (initialDrawing != null) IntSize(initialDrawing.canvasWidth, initialDrawing.canvasHeight)
            else IntSize(1080, 1280),
        )
    }
    val effectiveBg = remember(initialDrawing, paperBackground) {
        if (initialDrawing != null) Color(initialDrawing.backgroundColorArgb) else paperBackground
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.editor_drawing_cancel),
                        )
                    }
                    Text(
                        text = stringResource(R.string.editor_drawing_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            if (strokes.isNotEmpty()) {
                                redoStack.add(strokes.removeAt(strokes.lastIndex))
                            }
                        },
                        enabled = strokes.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.editor_cd_undo),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                strokes.add(redoStack.removeAt(redoStack.lastIndex))
                            }
                        },
                        enabled = redoStack.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = stringResource(R.string.editor_cd_redo),
                        )
                    }
                    IconButton(
                        onClick = {
                            strokes.clear()
                            redoStack.clear()
                        },
                        enabled = strokes.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = stringResource(R.string.editor_drawing_clear),
                        )
                    }
                    Button(
                        onClick = {
                            val w = canvasSize.width.coerceAtLeast(320)
                            val h = canvasSize.height.coerceAtLeast(320)
                            val snapshot = strokes.toList()
                            val bmp = renderDrawingBitmap(
                                width = w,
                                height = h,
                                bgColor = effectiveBg,
                                strokes = snapshot,
                            )
                            val data = SavedDrawingData(
                                canvasWidth = w,
                                canvasHeight = h,
                                backgroundColorArgb = effectiveBg.toArgb(),
                                strokes = snapshot.map { st ->
                                    DrawingStrokeData(
                                        points = st.points.map { DrawingPoint(it.x, it.y) },
                                        colorArgb = st.color.toArgb(),
                                        widthPx = st.widthPx,
                                        tool = st.tool,
                                    )
                                },
                            )
                            onSave(bmp, data)
                        },
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .testTag("drawing_save_button"),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.editor_drawing_save))
                    }
                }

                // Khung vẽ giấy hỗ trợ Zoom/Pan
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .onSizeChanged { canvasSize = it },
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            }
                            .background(effectiveBg)
                            .pointerInput(panZoomMode, selectedColor, brushWidth, selectedTool, effectiveBg) {
                                if (panZoomMode) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        scale = (scale * zoom).coerceIn(0.8f, 3.5f)
                                        panOffset = Offset(
                                            x = (panOffset.x + pan.x).coerceIn(-600f, 600f),
                                            y = (panOffset.y + pan.y).coerceIn(-700f, 700f),
                                        )
                                    }
                                } else {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            activePoints = listOf(start)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            activePoints = if (selectedTool.isShape()) {
                                                listOf(activePoints.firstOrNull() ?: change.position, change.position)
                                            } else {
                                                activePoints + change.position
                                            }
                                        },
                                        onDragEnd = {
                                            if (activePoints.isNotEmpty()) {
                                                val strokeColor = resolveToolColor(selectedTool, selectedColor, effectiveBg)
                                                val strokeWidth = resolveToolWidth(selectedTool, brushWidth)
                                                strokes.add(
                                                    DrawStroke(
                                                        points = activePoints,
                                                        color = strokeColor,
                                                        widthPx = strokeWidth,
                                                        tool = selectedTool,
                                                    ),
                                                )
                                                redoStack.clear()
                                                activePoints = emptyList()
                                            }
                                        },
                                        onDragCancel = { activePoints = emptyList() },
                                    )
                                }
                            },
                    ) {
                        val gridStep = 28.dp.toPx()
                        var gy = gridStep
                        while (gy < size.height) {
                            var gx = gridStep
                            while (gx < size.width) {
                                drawCircle(
                                    color = Color(0x185C4A32),
                                    radius = 1.2.dp.toPx(),
                                    center = Offset(gx, gy),
                                )
                                gx += gridStep
                            }
                            gy += gridStep
                        }

                        strokes.forEach { stroke -> drawStrokeItem(stroke) }
                        if (activePoints.isNotEmpty()) {
                            drawStrokeItem(
                                DrawStroke(
                                    points = activePoints,
                                    color = resolveToolColor(selectedTool, selectedColor, effectiveBg),
                                    widthPx = resolveToolWidth(selectedTool, brushWidth),
                                    tool = selectedTool,
                                ),
                            )
                        }
                    }

                    // Cụm điều khiển Zoom nổi góc phải dưới
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        shadowElevation = 2.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { scale = (scale - 0.25f).coerceAtLeast(0.8f) },
                            ) {
                                Icon(Icons.Default.ZoomOut, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = "${(scale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        scale = 1f
                                        panOffset = Offset.Zero
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                            IconButton(
                                onClick = { scale = (scale + 0.25f).coerceAtMost(3.5f) },
                            ) {
                                Icon(Icons.Default.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Thanh công cụ màu, cọ, hình khối và cỡ nét
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Dải màu + cỡ nét
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BrushPalette.forEach { color ->
                            val isSelected = selectedTool != DrawingTool.ERASER && !panZoomMode && selectedColor == color
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.2f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        selectedColor = color
                                        panZoomMode = false
                                        if (selectedTool == DrawingTool.ERASER) selectedTool = DrawingTool.PEN
                                    },
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        listOf(4f, 8f, 15f).forEach { w ->
                            val selected = brushWidth == w
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    )
                                    .clickable { brushWidth = w },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size((w * 0.85f + 4f).dp.coerceAtMost(17.dp))
                                        .clip(CircleShape)
                                        .background(
                                            if (selectedTool == DrawingTool.ERASER) MaterialTheme.colorScheme.onSurfaceVariant else selectedColor,
                                        ),
                                )
                            }
                        }
                    }

                    // Dải công cụ (Bút, Dạ quang, Tẩy, Hình khối, Di chuyển)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = !panZoomMode && selectedTool == DrawingTool.PEN,
                            onClick = { panZoomMode = false; selectedTool = DrawingTool.PEN },
                            label = { Text(stringResource(R.string.editor_drawing_pen)) },
                            leadingIcon = { Icon(Icons.Default.Brush, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = !panZoomMode && selectedTool == DrawingTool.HIGHLIGHTER,
                            onClick = { panZoomMode = false; selectedTool = DrawingTool.HIGHLIGHTER },
                            label = { Text(stringResource(R.string.editor_drawing_highlighter)) },
                            leadingIcon = { Icon(Icons.Default.FormatColorFill, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = !panZoomMode && selectedTool == DrawingTool.ERASER,
                            onClick = { panZoomMode = false; selectedTool = DrawingTool.ERASER },
                            label = { Text(stringResource(R.string.editor_drawing_eraser)) },
                            leadingIcon = { Icon(Icons.Default.LayersClear, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = !panZoomMode && selectedTool == DrawingTool.LINE,
                            onClick = { panZoomMode = false; selectedTool = DrawingTool.LINE },
                            label = { Text(stringResource(R.string.editor_drawing_line)) },
                            leadingIcon = { Icon(Icons.Default.HorizontalRule, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = !panZoomMode && selectedTool == DrawingTool.RECT,
                            onClick = { panZoomMode = false; selectedTool = DrawingTool.RECT },
                            label = { Text(stringResource(R.string.editor_drawing_rect)) },
                            leadingIcon = { Icon(Icons.Default.CropSquare, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = !panZoomMode && selectedTool == DrawingTool.CIRCLE,
                            onClick = { panZoomMode = false; selectedTool = DrawingTool.CIRCLE },
                            label = { Text(stringResource(R.string.editor_drawing_circle)) },
                            leadingIcon = { Icon(Icons.Default.Circle, null, Modifier.size(14.dp)) },
                        )
                        FilterChip(
                            selected = !panZoomMode && selectedTool == DrawingTool.ARROW,
                            onClick = { panZoomMode = false; selectedTool = DrawingTool.ARROW },
                            label = { Text(stringResource(R.string.editor_drawing_arrow)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingFlat, null, Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = panZoomMode,
                            onClick = { panZoomMode = !panZoomMode },
                            label = { Text(stringResource(R.string.editor_drawing_pan)) },
                            leadingIcon = { Icon(Icons.Default.PanTool, null, Modifier.size(16.dp)) },
                        )
                    }
                }
            }
        }
    }
}

private fun DrawingTool.isShape(): Boolean =
    this == DrawingTool.LINE || this == DrawingTool.RECT || this == DrawingTool.CIRCLE || this == DrawingTool.ARROW

private fun resolveToolColor(tool: DrawingTool, selected: Color, bg: Color): Color = when (tool) {
    DrawingTool.ERASER -> bg
    DrawingTool.HIGHLIGHTER -> selected.copy(alpha = 0.36f)
    else -> selected
}

private fun resolveToolWidth(tool: DrawingTool, baseWidth: Float): Float = when (tool) {
    DrawingTool.ERASER -> baseWidth * 3.2f
    DrawingTool.HIGHLIGHTER -> baseWidth * 3.0f
    else -> baseWidth
}

private fun DrawScope.drawStrokeItem(stroke: DrawStroke) {
    if (stroke.points.isEmpty()) return
    val style = Stroke(
        width = stroke.widthPx,
        cap = if (stroke.tool == DrawingTool.HIGHLIGHTER) StrokeCap.Square else StrokeCap.Round,
        join = StrokeJoin.Round,
    )
    if (stroke.tool.isShape() && stroke.points.size >= 2) {
        val a = stroke.points.first()
        val b = stroke.points.last()
        when (stroke.tool) {
            DrawingTool.LINE -> drawLine(stroke.color, a, b, strokeWidth = stroke.widthPx, cap = StrokeCap.Round)
            DrawingTool.RECT -> {
                val tl = Offset(min(a.x, b.x), min(a.y, b.y))
                val sz = Size(max(a.x, b.x) - tl.x, max(a.y, b.y) - tl.y)
                drawRect(stroke.color, topLeft = tl, size = sz, style = style)
            }
            DrawingTool.CIRCLE -> {
                val tl = Offset(min(a.x, b.x), min(a.y, b.y))
                val sz = Size(max(a.x, b.x) - tl.x, max(a.y, b.y) - tl.y)
                drawOval(stroke.color, topLeft = tl, size = sz, style = style)
            }
            DrawingTool.ARROW -> {
                drawLine(stroke.color, a, b, strokeWidth = stroke.widthPx, cap = StrokeCap.Round)
                val angle = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())
                val len = max(18f, stroke.widthPx * 3.2f).coerceAtMost(hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()).toFloat() * 0.6f)
                val p1 = Offset((b.x - len * cos(angle - 0.5)).toFloat(), (b.y - len * sin(angle - 0.5)).toFloat())
                val p2 = Offset((b.x - len * cos(angle + 0.5)).toFloat(), (b.y - len * sin(angle + 0.5)).toFloat())
                drawLine(stroke.color, b, p1, strokeWidth = stroke.widthPx, cap = StrokeCap.Round)
                drawLine(stroke.color, b, p2, strokeWidth = stroke.widthPx, cap = StrokeCap.Round)
            }
            else -> Unit
        }
        return
    }
    if (stroke.points.size == 1) {
        drawCircle(
            color = stroke.color,
            radius = stroke.widthPx / 2f,
            center = stroke.points.first(),
        )
        return
    }
    val path = Path().apply {
        moveTo(stroke.points.first().x, stroke.points.first().y)
        for (i in 1 until stroke.points.size) {
            val prev = stroke.points[i - 1]
            val curr = stroke.points[i]
            quadraticTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
        }
        lineTo(stroke.points.last().x, stroke.points.last().y)
    }
    drawPath(path = path, color = stroke.color, style = style)
}

private fun renderDrawingBitmap(
    width: Int,
    height: Int,
    bgColor: Color,
    strokes: List<DrawStroke>,
): Bitmap {
    val scale = if (maxOf(width, height) > 1440) 1440f / maxOf(width, height) else 1f
    val outW = (width * scale).toInt().coerceAtLeast(1)
    val outH = (height * scale).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(bgColor.toArgb())
    canvas.scale(scale, scale)

    strokes.forEach { s ->
        if (s.points.isEmpty()) return@forEach
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = s.color.toArgb()
            style = AndroidPaint.Style.STROKE
            strokeWidth = s.widthPx
            strokeCap = if (s.tool == DrawingTool.HIGHLIGHTER) AndroidPaint.Cap.SQUARE else AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        if (s.tool.isShape() && s.points.size >= 2) {
            val a = s.points.first()
            val b = s.points.last()
            when (s.tool) {
                DrawingTool.LINE -> canvas.drawLine(a.x, a.y, b.x, b.y, paint)
                DrawingTool.RECT -> canvas.drawRect(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y), paint)
                DrawingTool.CIRCLE -> canvas.drawOval(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y), paint)
                DrawingTool.ARROW -> {
                    canvas.drawLine(a.x, a.y, b.x, b.y, paint)
                    val angle = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())
                    val len = max(18f, s.widthPx * 3.2f)
                    val p1x = (b.x - len * cos(angle - 0.5)).toFloat()
                    val p1y = (b.y - len * sin(angle - 0.5)).toFloat()
                    val p2x = (b.x - len * cos(angle + 0.5)).toFloat()
                    val p2y = (b.y - len * sin(angle + 0.5)).toFloat()
                    canvas.drawLine(b.x, b.y, p1x, p1y, paint)
                    canvas.drawLine(b.x, b.y, p2x, p2y, paint)
                }
                else -> Unit
            }
        } else if (s.points.size == 1) {
            paint.style = AndroidPaint.Style.FILL
            canvas.drawCircle(s.points.first().x, s.points.first().y, s.widthPx / 2f, paint)
        } else {
            val p = AndroidPath().apply {
                moveTo(s.points.first().x, s.points.first().y)
                for (i in 1 until s.points.size) {
                    val prev = s.points[i - 1]
                    val curr = s.points[i]
                    quadTo(prev.x, prev.y, (prev.x + curr.x) / 2f, (prev.y + curr.y) / 2f)
                }
                lineTo(s.points.last().x, s.points.last().y)
            }
            canvas.drawPath(p, paint)
        }
    }
    return bitmap
}
