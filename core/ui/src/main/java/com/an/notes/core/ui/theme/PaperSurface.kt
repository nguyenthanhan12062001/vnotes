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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.PaperPattern

private data class NotebookPaperPalette(
    val lineColor: Color,
    val dotColor: Color,
    val marginColor: Color,
    val spineShadow: Color,
    val spineDash: Color,
    val holeColor: Color,
    val holeBorder: Color,
)

private fun notebookPalette(darkTheme: Boolean) = NotebookPaperPalette(
    lineColor = if (darkTheme) Color(0xFF3A342C) else Color(0xFFD9CFB9),
    dotColor = if (darkTheme) Color(0xFF4A4236) else Color(0xFFC4B699),
    marginColor = if (darkTheme) Color(0xFF7D3B3B) else Color(0xFFD97E7E),
    spineShadow = if (darkTheme) Color(0x55000000) else Color(0x1F5C4A32),
    spineDash = if (darkTheme) Color(0xFF524739) else Color(0xFFC9BA9E),
    holeColor = if (darkTheme) Color(0xFF14110E) else Color(0xFFE7DEC9),
    holeBorder = if (darkTheme) Color(0xFF4F4639) else Color(0xFFC2B296),
)

private fun DrawScope.drawSpineAndMargin(
    palette: NotebookPaperPalette,
    pattern: PaperPattern,
    showMarginLine: Boolean,
    showBindingHoles: Boolean,
) {
    if (showBindingHoles) {
        drawRect(
            color = palette.spineShadow,
            topLeft = Offset(0f, 0f),
            size = Size(16.dp.toPx(), size.height),
        )
        drawLine(
            color = palette.spineDash,
            start = Offset(16.dp.toPx(), 0f),
            end = Offset(16.dp.toPx(), size.height),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
    }

    if (showMarginLine && pattern != PaperPattern.BLANK) {
        val marginX = if (showBindingHoles) 38.dp.toPx() else 28.dp.toPx()
        drawLine(
            color = palette.marginColor.copy(alpha = 0.65f),
            start = Offset(marginX, 0f),
            end = Offset(marginX, size.height),
            strokeWidth = 1.1.dp.toPx(),
        )
    }

    if (showBindingHoles) {
        val holeSpacing = 44.dp.toPx()
        var y = 26.dp.toPx()
        while (y < size.height - 16.dp.toPx()) {
            drawCircle(
                color = palette.holeColor,
                radius = 4.2.dp.toPx(),
                center = Offset(8.5.dp.toPx(), y),
            )
            drawCircle(
                color = palette.holeBorder,
                radius = 4.2.dp.toPx(),
                center = Offset(8.5.dp.toPx(), y),
                style = Stroke(width = 1.dp.toPx()),
            )
            y += holeSpacing
        }
    }
}

/**
 * Vẽ gáy sổ, lỗ đục lò xo và lề đỏ cố định dọc cạnh trái màn hình soạn thảo.
 */
fun Modifier.notebookSpineAndMargin(
    pattern: PaperPattern,
    darkTheme: Boolean,
    showMarginLine: Boolean = true,
    showBindingHoles: Boolean = true,
): Modifier = drawBehind {
    val palette = notebookPalette(darkTheme)
    drawSpineAndMargin(
        palette = palette,
        pattern = pattern,
        showMarginLine = showMarginLine,
        showBindingHoles = showBindingHoles,
    )
}

/** Đường gạch chân nhẹ ngay dưới dòng baseline của tiêu đề trong chế độ Sổ tay. */
fun DrawScope.drawNotebookTitleBaseline(
    darkTheme: Boolean,
    baselineY: Float,
    leftExtendPx: Float,
    rightExtendPx: Float,
) {
    val palette = notebookPalette(darkTheme)
    val y = baselineY + 4.dp.toPx()
    drawLine(
        color = palette.lineColor,
        start = Offset(-leftExtendPx, y),
        end = Offset(size.width + rightExtendPx, y),
        strokeWidth = 1.1.dp.toPx(),
    )
}

/**
 * Vẽ đường kẻ ngang / ô ly / chấm bi khớp 1:1 theo chính xác từng đường baseline
 * của [layout] trong trình soạn thảo, rồi nối tiếp đều xuống hết chiều cao trang giấy.
 */
fun DrawScope.drawNotebookAlignedLines(
    pattern: PaperPattern,
    darkTheme: Boolean,
    layout: TextLayoutResult?,
    lineStepPx: Float,
    leftExtendPx: Float,
    rightExtendPx: Float,
) {
    if (pattern == PaperPattern.BLANK) return
    val palette = notebookPalette(darkTheme)
    val step = lineStepPx.coerceAtLeast(16f)
    val baselineOffsetPx = 2.dp.toPx()
    val startX = -leftExtendPx
    val endX = size.width + rightExtendPx

    val lineYs = mutableListOf<Float>()
    if (layout != null && layout.lineCount > 0) {
        for (i in 0 until layout.lineCount) {
            lineYs += layout.getLineBaseline(i) + baselineOffsetPx
        }
        var nextY = lineYs.last() + step
        while (nextY <= size.height) {
            lineYs += nextY
            nextY += step
        }
    } else {
        var nextY = step
        while (nextY <= size.height) {
            lineYs += nextY
            nextY += step
        }
    }
    if (lineYs.isEmpty()) return

    when (pattern) {
        PaperPattern.RULED -> {
            val stroke = 1.dp.toPx()
            lineYs.forEach { y ->
                drawLine(
                    color = palette.lineColor,
                    start = Offset(startX, y),
                    end = Offset(endX, y),
                    strokeWidth = stroke,
                )
            }
        }
        PaperPattern.GRID -> {
            val stroke = 0.85.dp.toPx()
            val gridLineColor = palette.lineColor.copy(alpha = 0.78f)
            val topBorderY = (lineYs.first() - step)
            val gridTopY = if (topBorderY >= -4.dp.toPx()) {
                drawLine(
                    color = gridLineColor,
                    start = Offset(startX, topBorderY),
                    end = Offset(endX, topBorderY),
                    strokeWidth = stroke,
                )
                topBorderY
            } else {
                0f
            }
            lineYs.forEach { y ->
                drawLine(
                    color = gridLineColor,
                    start = Offset(startX, y),
                    end = Offset(endX, y),
                    strokeWidth = stroke,
                )
            }
            val gridBottomY = maxOf(size.height, lineYs.last())
            var x = 0f
            while (x <= endX) {
                drawLine(
                    color = gridLineColor,
                    start = Offset(x, gridTopY),
                    end = Offset(x, gridBottomY),
                    strokeWidth = stroke,
                )
                x += step
            }
        }
        PaperPattern.DOTTED -> {
            val dotRadius = 1.4.dp.toPx()
            lineYs.forEach { y ->
                var x = 0f
                while (x <= endX) {
                    drawCircle(
                        color = palette.dotColor,
                        radius = dotRadius,
                        center = Offset(x, y),
                    )
                    x += step
                }
            }
        }
        PaperPattern.KRAFT, PaperPattern.VINTAGE, PaperPattern.BLUEPRINT -> {
            drawSpecialPaperTexture(
                pattern = pattern,
                darkTheme = darkTheme,
                stepPx = step,
                startY = 0f,
                compactPreview = false,
            )
        }
        PaperPattern.BLANK -> Unit
    }
}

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
    val palette = notebookPalette(darkTheme)
    val stepPx = lineSpacingDp.toPx().coerceAtLeast(16f)
    val startY = topOffsetDp.toPx()

    when (pattern) {
        PaperPattern.RULED -> {
            var y = startY + stepPx
            while (y < size.height) {
                drawLine(
                    color = palette.lineColor,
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
                    color = palette.lineColor.copy(alpha = 0.72f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.8.dp.toPx(),
                )
                y += gridStep
            }
            var x = gridStep
            while (x < size.width) {
                drawLine(
                    color = palette.lineColor.copy(alpha = 0.72f),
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
                        color = palette.dotColor,
                        radius = 1.4.dp.toPx(),
                        center = Offset(x, y),
                    )
                    x += dotStep
                }
                y += dotStep
            }
        }
        PaperPattern.KRAFT, PaperPattern.VINTAGE, PaperPattern.BLUEPRINT -> {
            drawSpecialPaperTexture(
                pattern = pattern,
                darkTheme = darkTheme,
                stepPx = stepPx,
                startY = startY,
                compactPreview = lineSpacingDp < 16.dp,
            )
        }
        PaperPattern.BLANK -> Unit
    }

    drawSpineAndMargin(
        palette = palette,
        pattern = pattern,
        showMarginLine = showMarginLine,
        showBindingHoles = showBindingHoles,
    )
}

/** Thẻ xem trước nhỏ cho kiểu giấy trong màn hình Cài đặt. */
@Composable
fun PaperPatternPreview(
    pattern: PaperPattern,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = specialPaperBackground(pattern, darkTheme)
        ?: if (darkTheme) Color(0xFF211D17) else Color(0xFFFAF3E0)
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
