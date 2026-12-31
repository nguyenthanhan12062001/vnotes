package com.an.notes.feature.editor

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.LayersClear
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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

private data class DrawStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float,
    val isEraser: Boolean = false,
)

private val BrushPalette = listOf(
    Color(0xFF1F2328), // Đen mực
    Color(0xFF8C3B2B), // Đỏ da thuộc
    Color(0xFF1E56A0), // Xanh bút bi
    Color(0xFF1B7F5C), // Xanh lá
    Color(0xFFC27803), // Cam đất
    Color(0xFF6D28D9), // Tím
    Color(0xFFBE185D), // Hồng đậm
    Color(0xFF64748B), // Xám bút chì
)

/** Bảng vẽ phác thảo tay 100% offline, xuất thành PNG lưu vào thư mục nội bộ. */
@Composable
fun DrawingDialog(
    paperBackground: Color = Color(0xFFFAF6EC),
    onDismiss: () -> Unit,
    onSave: (Bitmap) -> Unit,
) {
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(BrushPalette.first()) }
    var brushWidth by remember { mutableFloatStateOf(7f) }
    var eraserMode by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(1080, 1280)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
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
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                        enabled = strokes.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.editor_cd_undo),
                        )
                    }
                    IconButton(
                        onClick = { strokes.clear() },
                        enabled = strokes.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = stringResource(R.string.editor_drawing_clear),
                        )
                    }
                    Button(
                        onClick = {
                            val bmp = renderDrawingBitmap(
                                width = canvasSize.width.coerceAtLeast(320),
                                height = canvasSize.height.coerceAtLeast(320),
                                bgColor = paperBackground,
                                strokes = strokes.toList(),
                            )
                            onSave(bmp)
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

                // Khung vẽ giấy
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(paperBackground)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .onSizeChanged { canvasSize = it },
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(selectedColor, brushWidth, eraserMode) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        activePoints = listOf(start)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activePoints = activePoints + change.position
                                    },
                                    onDragEnd = {
                                        if (activePoints.isNotEmpty()) {
                                            strokes.add(
                                                DrawStroke(
                                                    points = activePoints,
                                                    color = if (eraserMode) paperBackground else selectedColor,
                                                    widthPx = if (eraserMode) brushWidth * 3.2f else brushWidth,
                                                    isEraser = eraserMode,
                                                ),
                                            )
                                            activePoints = emptyList()
                                        }
                                    },
                                    onDragCancel = { activePoints = emptyList() },
                                )
                            },
                    ) {
                        // Lưới chấm nhẹ hỗ trợ vẽ thẳng hàng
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

                        strokes.forEach { stroke ->
                            drawStrokePath(stroke)
                        }
                        if (activePoints.isNotEmpty()) {
                            drawStrokePath(
                                DrawStroke(
                                    points = activePoints,
                                    color = if (eraserMode) paperBackground else selectedColor,
                                    widthPx = if (eraserMode) brushWidth * 3.2f else brushWidth,
                                    isEraser = eraserMode,
                                ),
                            )
                        }
                    }
                }

                // Thanh công cụ màu, nét và tẩy
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BrushPalette.forEach { color ->
                            val isSelected = !eraserMode && selectedColor == color
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.2f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        selectedColor = color
                                        eraserMode = false
                                    },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = !eraserMode,
                            onClick = { eraserMode = false },
                            label = { Text(stringResource(R.string.editor_drawing_pen)) },
                            leadingIcon = { Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        )
                        FilterChip(
                            selected = eraserMode,
                            onClick = { eraserMode = true },
                            label = { Text(stringResource(R.string.editor_drawing_eraser)) },
                            leadingIcon = { Icon(Icons.Default.LayersClear, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        )
                        Spacer(Modifier.weight(1f))
                        listOf(4f, 8f, 15f).forEach { w ->
                            val selected = brushWidth == w
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    )
                                    .clickable { brushWidth = w },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size((w * 0.9f + 4f).dp.coerceAtMost(18.dp))
                                        .clip(CircleShape)
                                        .background(if (eraserMode) MaterialTheme.colorScheme.onSurfaceVariant else selectedColor),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStrokePath(stroke: DrawStroke) {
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
    drawPath(
        path = path,
        color = stroke.color,
        style = Stroke(
            width = stroke.widthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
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
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = s.color.toArgb()
            style = AndroidPaint.Style.STROKE
            strokeWidth = s.widthPx
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        if (s.points.size == 1) {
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
