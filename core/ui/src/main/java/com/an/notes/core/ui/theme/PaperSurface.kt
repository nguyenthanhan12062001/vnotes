package com.an.notes.core.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.PaperPattern

/**
 * Vẽ bề mặt giấy sổ tay thật (kẻ ngang, ô ly/caro, chấm bi bullet journal hoặc giấy trơn)
 * cùng lề đỏ và gáy lò xo/khâu chỉ ở cạnh trái.
 */
fun Modifier.notebookPaper(
    pattern: PaperPattern,
    darkTheme: Boolean,
    showMarginLine: Boolean = true,
    showBindingHoles: Boolean = false,
    lineSpacingDp: Dp = 26.dp,
    topOffsetDp: Dp = 0.dp,
): Modifier = drawBehind {
    val lineColor = if (darkTheme) Color(0xFF3A342C) else Color(0xFFD9CFB9)
    val dotColor = if (darkTheme) Color(0xFF4A4236) else Color(0xFFC4B699)
    val marginColor = if (darkTheme) Color(0xFF7D3B3B) else Color(0xFFD97E7E)
    val spineShadow = if (darkTheme) Color(0x55000000) else Color(0x1F5C4A32)
    val holeColor = if (darkTheme) Color(0xFF14110E) else Color(0xFFE7DEC9)
    val holeBorder = if (darkTheme) Color(0xFF4F4639) else Color(0xFFC2B296)

    val stepPx = lineSpacingDp.toPx().coerceAtLeast(16f)
    val startY = topOffsetDp.toPx()

    // Bóng gáy sách nhẹ bên trái
    if (showBindingHoles) {
        drawRect(
            color = spineShadow,
            topLeft = Offset(0f, 0f),
            size = Size(16.dp.toPx(), size.height),
        )
        drawLine(
            color = if (darkTheme) Color(0xFF524739) else Color(0xFFC9BA9E),
            start = Offset(16.dp.toPx(), 0f),
            end = Offset(16.dp.toPx(), size.height),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
    }

    when (pattern) {
        PaperPattern.RULED -> {
            var y = startY + stepPx
            while (y < size.height) {
                drawLine(
                    color = lineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
                y += stepPx
            }
        }
        PaperPattern.GRID -> {
            val gridStep = 22.dp.toPx()
            var y = startY
            while (y < size.height) {
                drawLine(
                    color = lineColor.copy(alpha = 0.72f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.8.dp.toPx(),
                )
                y += gridStep
            }
            var x = gridStep
            while (x < size.width) {
                drawLine(
                    color = lineColor.copy(alpha = 0.72f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 0.8.dp.toPx(),
                )
                x += gridStep
            }
        }
        PaperPattern.DOTTED -> {
            val dotStep = 22.dp.toPx()
            var y = startY + dotStep
            while (y < size.height) {
                var x = dotStep
                while (x < size.width) {
                    drawCircle(
                        color = dotColor,
                        radius = 1.4.dp.toPx(),
                        center = Offset(x, y),
                    )
                    x += dotStep
                }
                y += dotStep
            }
        }
        PaperPattern.BLANK -> Unit
    }

    // Đường lề đỏ cổ điển của sổ tay giấy
    if (showMarginLine && pattern != PaperPattern.BLANK) {
        val marginX = if (showBindingHoles) 38.dp.toPx() else 28.dp.toPx()
        drawLine(
            color = marginColor.copy(alpha = 0.65f),
            start = Offset(marginX, 0f),
            end = Offset(marginX, size.height),
            strokeWidth = 1.1.dp.toPx(),
        )
    }

    // Lỗ đục gáy lò xo / khâu sổ
    if (showBindingHoles) {
        val holeSpacing = 44.dp.toPx()
        var y = 26.dp.toPx()
        while (y < size.height - 16.dp.toPx()) {
            drawCircle(
                color = holeColor,
                radius = 4.2.dp.toPx(),
                center = Offset(8.5.dp.toPx(), y),
            )
            drawCircle(
                color = holeBorder,
                radius = 4.2.dp.toPx(),
                center = Offset(8.5.dp.toPx(), y),
                style = Stroke(width = 1.dp.toPx()),
            )
            y += holeSpacing
        }
    }
}

/** Thẻ xem trước nhỏ cho kiểu giấy trong màn hình Cài đặt. */
@Composable
fun PaperPatternPreview(
    pattern: PaperPattern,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (darkTheme) Color(0xFF211D17) else Color(0xFFFAF3E0)
    Surface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = bg,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .notebookPaper(
                    pattern = pattern,
                    darkTheme = darkTheme,
                    showMarginLine = pattern == PaperPattern.RULED,
                    showBindingHoles = false,
                    lineSpacingDp = 13.dp,
                ),
        )
    }
}

/** Băng ruy băng đánh dấu trang (bookmark) cho ghi chú đã ghim ở chế độ Sổ tay. */
@Composable
fun NotebookRibbonTab(
    color: Color = Color(0xFFB33939),
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.width(12.dp).height(20.dp)) {
        val w = size.width
        val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            lineTo(w / 2f, h - 5.dp.toPx())
            lineTo(0f, h)
            close()
        }
        drawPath(path, color = color)
    }
}
