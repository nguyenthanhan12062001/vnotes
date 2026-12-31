package com.an.notes.core.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.PaperPattern

/** Màu nền giấy riêng cho các họa tiết đặc biệt (Kraft, Vintage, Blueprint). */
fun specialPaperBackground(pattern: PaperPattern, darkTheme: Boolean): Color? = when (pattern) {
    PaperPattern.KRAFT -> if (darkTheme) Color(0xFF3E3022) else Color(0xFFDCC4A1)
    PaperPattern.VINTAGE -> if (darkTheme) Color(0xFF2B231A) else Color(0xFFF1E4C8)
    PaperPattern.BLUEPRINT -> if (darkTheme) Color(0xFF0A2242) else Color(0xFF154A8A)
    else -> null
}

/** Vẽ nền & đường kẻ cho giấy Kraft, Vintage, Blueprint (không cần thư viện ảnh). */
internal fun DrawScope.drawSpecialPaperTexture(
    pattern: PaperPattern,
    darkTheme: Boolean,
    stepPx: Float,
    startY: Float,
    compactPreview: Boolean = false,
) {
    when (pattern) {
        PaperPattern.KRAFT -> drawKraftTexture(darkTheme, stepPx, startY, compactPreview)
        PaperPattern.VINTAGE -> drawVintageTexture(darkTheme, stepPx, startY, compactPreview)
        PaperPattern.BLUEPRINT -> drawBlueprintTexture(darkTheme, stepPx, startY, compactPreview)
        else -> Unit
    }
}

private fun DrawScope.drawKraftTexture(
    darkTheme: Boolean,
    stepPx: Float,
    startY: Float,
    compactPreview: Boolean,
) {
    val bg = specialPaperBackground(PaperPattern.KRAFT, darkTheme) ?: return
    drawRect(color = bg)

    val speckDark = if (darkTheme) Color(0x331B1209) else Color(0x2E7B5731)
    val speckLight = if (darkTheme) Color(0x1EE5CFAF) else Color(0x33FFF3DD)
    val fiberCount = if (compactPreview) 28 else 95
    var seed = 0x51A7BEEFL
    fun nextFloat(): Float {
        seed = seed * 6364136223846793005L + 1442695040888963407L
        return ((seed ushr 40) and 0xFFFFFF).toFloat() / 0x1000000.toFloat()
    }
    repeat(fiberCount) { idx ->
        val x = nextFloat() * size.width
        val y = nextFloat() * size.height
        val len = (if (compactPreview) 4f else 9f) + nextFloat() * (if (compactPreview) 8f else 22f)
        val angle = (nextFloat() - 0.5f) * 0.4f
        drawLine(
            color = if (idx % 2 == 0) speckDark else speckLight,
            start = Offset(x, y),
            end = Offset(x + len, y + len * angle),
            strokeWidth = (0.7f + nextFloat() * 0.9f).dp.toPx(),
        )
    }

    val lineColor = if (darkTheme) Color(0x44C8AD87) else Color(0x446E4B26)
    var y = startY + stepPx
    while (y < size.height) {
        drawLine(
            color = lineColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 0.85.dp.toPx(),
        )
        y += stepPx
    }
}

private fun DrawScope.drawVintageTexture(
    darkTheme: Boolean,
    stepPx: Float,
    startY: Float,
    compactPreview: Boolean,
) {
    val bg = specialPaperBackground(PaperPattern.VINTAGE, darkTheme) ?: return
    drawRect(color = bg)

    val edgeTint = if (darkTheme) Color(0x40120D08) else Color(0x289B7542)
    val frameInset = if (compactPreview) 4.dp.toPx() else 8.dp.toPx()
    drawRect(
        color = edgeTint,
        topLeft = Offset(frameInset, frameInset),
        size = androidx.compose.ui.geometry.Size(
            (size.width - frameInset * 2).coerceAtLeast(1f),
            (size.height - frameInset * 2).coerceAtLeast(1f),
        ),
        style = Stroke(width = if (compactPreview) 0.9.dp.toPx() else 1.2.dp.toPx()),
    )

    val ruleColor = if (darkTheme) Color(0x48BCA07A) else Color(0x55A07D52)
    var y = startY + stepPx
    while (y < size.height) {
        drawLine(
            color = ruleColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 0.85.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 4f), 0f),
        )
        y += stepPx
    }

    val agedDot = if (darkTheme) Color(0x22D6BE99) else Color(0x268C6438)
    var seed = 0x2F4C91DL
    fun nextFloat(): Float {
        seed = seed * 6364136223846793005L + 1442695040888963407L
        return ((seed ushr 40) and 0xFFFFFF).toFloat() / 0x1000000.toFloat()
    }
    repeat(if (compactPreview) 14 else 40) {
        drawCircle(
            color = agedDot,
            radius = (0.8f + nextFloat() * 1.8f).dp.toPx(),
            center = Offset(nextFloat() * size.width, nextFloat() * size.height),
        )
    }
}

private fun DrawScope.drawBlueprintTexture(
    darkTheme: Boolean,
    stepPx: Float,
    startY: Float,
    compactPreview: Boolean,
) {
    val bg = specialPaperBackground(PaperPattern.BLUEPRINT, darkTheme) ?: return
    drawRect(color = bg)

    val minorColor = if (darkTheme) Color(0x2A7DD3FC) else Color(0x2EBAE6FD)
    val majorColor = if (darkTheme) Color(0x55BAE6FD) else Color(0x59E0F2FE)
    val minorStep = (if (compactPreview) 9.dp else 18.dp).toPx().coerceAtLeast(10f)
    val majorEvery = 4

    var row = 0
    var y = startY
    while (y < size.height) {
        val isMajor = row % majorEvery == 0
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = (if (isMajor) 1.0f else 0.55f).dp.toPx(),
        )
        y += minorStep
        row++
    }
    var col = 0
    var x = 0f
    while (x < size.width) {
        val isMajor = col % majorEvery == 0
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = (if (isMajor) 1.0f else 0.55f).dp.toPx(),
        )
        x += minorStep
        col++
    }
    // Nhẹ giữ stepPx tránh warning unused ở các chỗ preview khác.
    if (stepPx < 0f) return
}
