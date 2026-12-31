package com.an.notes.core.ui.theme

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.settings.NotebookCoverStyle
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Palette màu dải ruy băng đánh dấu trang (0 = mặc định, 1..6 = màu tuỳ chọn). */
const val BOOKMARK_COLOR_COUNT = 7

/** Số lượng kiểu băng dính washi tape trang trí (0 = không có, 1..6). */
const val WASHI_TAPE_COUNT = 7

/** Các sticker trang trí nhỏ gắn góc sổ tay/thẻ ghi chú. */
val NOTE_STICKERS = listOf(
    "", "⭐", "🌸", "📌", "☕", "🌿", "💡", "❤️", "🎯", "✈️", "📚", "✨", "🔥", "🌙", "🎵", "🍀",
)

fun bookmarkRibbonColor(index: Int, fallback: Color): Color = when (index) {
    1 -> Color(0xFFB33939) // Đỏ đô
    2 -> Color(0xFF2F5E4E) // Xanh rêu
    3 -> Color(0xFF1D4ED8) // Xanh coban
    4 -> Color(0xFFD97706) // Vàng đồng
    5 -> Color(0xFF7E22CE) // Tím mận
    6 -> Color(0xFFBE185D) // Hồng rượu
    else -> fallback
}

fun notebookCoverBaseColor(index: Int): Color = when (index) {
    1 -> Color(0xFF7C3228) // Da bò đỏ nâu
    2 -> Color(0xFF2F4F4F) // Xanh rừng sẫm
    3 -> Color(0xFF243B6B) // Xanh hải quân
    4 -> Color(0xFF9C7A54) // Giấy Kraft nâu sáng
    5 -> Color(0xFF5D4157) // Mận chín
    6 -> Color(0xFF3E4A3D) // Ô liu trầm
    7 -> Color(0xFF8E6B3A) // Vàng da thuộc
    8 -> Color(0xFF4B5563) // Xám đá
    9 -> Color(0xFF9A4E61) // Hồng đất
    10 -> Color(0xFF2C3E50) // Xanh than
    11 -> Color(0xFFD6CBB8) // Vải lanh kem
    else -> Color(0xFF5C4033) // Nâu espresso mặc định
}

/** Băng dính washi tape trang trí có răng cưa hai đầu, họa tiết sọc/chấm bi/caro. */
@Composable
fun WashiTapeStrip(
    styleIndex: Int,
    modifier: Modifier = Modifier,
    rotationDegrees: Float = -2.2f,
) {
    if (styleIndex <= 0) return
    val baseColor = when (styleIndex) {
        1 -> Color(0xCCFCE7B2) // Kem sọc vàng
        2 -> Color(0xCCFBCFE8) // Hồng chấm bi
        3 -> Color(0xCCBBF7D0) // Bạc hà sọc chéo
        4 -> Color(0xCCBAE6FD) // Xanh mây caro
        5 -> Color(0xCCDDD6FE) // Oải hương chấm
        else -> Color(0xCCFED7AA) // Đào sọc dọc
    }
    val patternColor = when (styleIndex) {
        1 -> Color(0x88D97706)
        2 -> Color(0x88DB2777)
        3 -> Color(0x88059669)
        4 -> Color(0x880284C7)
        5 -> Color(0x887C3AED)
        else -> Color(0x88EA580C)
    }

    Canvas(
        modifier = modifier
            .width(66.dp)
            .height(16.dp)
            .graphicsLayer { rotationZ = rotationDegrees },
    ) {
        val w = size.width
        val h = size.height
        val tooth = 3.dp.toPx()
        val path = Path().apply {
            moveTo(tooth, 0f)
            lineTo(w - tooth, 0f)
            lineTo(w, h * 0.25f)
            lineTo(w - tooth, h * 0.5f)
            lineTo(w, h * 0.75f)
            lineTo(w - tooth, h)
            lineTo(tooth, h)
            lineTo(0f, h * 0.75f)
            lineTo(tooth, h * 0.5f)
            lineTo(0f, h * 0.25f)
            close()
        }
        drawPath(path, color = baseColor)
        when (styleIndex % 3) {
            1 -> {
                // Sọc chéo mảnh
                var x = -h
                while (x < w + h) {
                    drawLine(
                        color = patternColor,
                        start = Offset(x, h),
                        end = Offset(x + h * 0.9f, 0f),
                        strokeWidth = 2.dp.toPx(),
                    )
                    x += 9.dp.toPx()
                }
            }
            2 -> {
                // Chấm bi
                var x = 8.dp.toPx()
                while (x < w - 6.dp.toPx()) {
                    drawCircle(patternColor, radius = 1.6.dp.toPx(), center = Offset(x, h * 0.35f))
                    drawCircle(patternColor, radius = 1.6.dp.toPx(), center = Offset(x + 4.dp.toPx(), h * 0.72f))
                    x += 11.dp.toPx()
                }
            }
            else -> {
                // Caro
                var x = 6.dp.toPx()
                while (x < w - 4.dp.toPx()) {
                    drawLine(patternColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                    x += 8.dp.toPx()
                }
                drawLine(patternColor, Offset(tooth, h / 2f), Offset(w - tooth, h / 2f), strokeWidth = 1.dp.toPx())
            }
        }
    }
}

/** Ghim tròn / kẹp giấy 3D gắn góc thẻ ghi chú đã ghim ở chế độ Sổ tay. */
@Composable
fun NotebookPinBadge(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val r = size.minDimension * 0.34f
        val center = Offset(size.width * 0.52f, size.height * 0.42f)
        // Bóng đổ mềm xuống mặt giấy
        drawCircle(
            color = Color.Black.copy(alpha = 0.24f),
            radius = r * 1.05f,
            center = Offset(center.x + 1.2.dp.toPx(), center.y + 1.8.dp.toPx()),
        )
        // Chân kim ngắn
        drawLine(
            color = Color(0xFF8C929C),
            start = center,
            end = Offset(center.x - 2.6.dp.toPx(), center.y + 4.dp.toPx()),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Đầu ghim nổi khối 3D
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.72f), accentColor, accentColor.copy(alpha = 0.85f)),
                center = Offset(center.x - r * 0.32f, center.y - r * 0.32f),
                radius = r * 1.4f,
            ),
            radius = r,
            center = center,
        )
    }
}

/** Gờ kệ gỗ / giấy 3D đổ bóng phía dưới dãy Tủ sổ tay. */
@Composable
fun NotebookShelfLedge(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    val topPlank = if (darkTheme) Color(0xFF3E3127) else Color(0xFFDCC8AB)
    val bottomPlank = if (darkTheme) Color(0xFF281F18) else Color(0xFFC2A884)
    val highlight = if (darkTheme) Color(0x33FFFFFF) else Color(0x66FFFFFF)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        val plankHeight = 5.dp.toPx()
        // Bóng đổ dưới kệ
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = if (darkTheme) 0.42f else 0.18f), Color.Transparent),
                startY = plankHeight,
                endY = size.height,
            ),
            topLeft = Offset(10.dp.toPx(), plankHeight - 1.dp.toPx()),
            size = Size((size.width - 20.dp.toPx()).coerceAtLeast(0f), size.height - plankHeight + 1.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )
        // Mặt kệ nổi khối
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(topPlank, bottomPlank)),
            topLeft = Offset(8.dp.toPx(), 0f),
            size = Size((size.width - 16.dp.toPx()).coerceAtLeast(0f), plankHeight),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        drawLine(
            color = highlight,
            start = Offset(10.dp.toPx(), 0.8.dp.toPx()),
            end = Offset((size.width - 10.dp.toPx()).coerceAtLeast(10f), 0.8.dp.toPx()),
            strokeWidth = 0.8.dp.toPx(),
        )
    }
}

/** Thẻ bìa sổ tay ngoài đời thật hiển thị trên kệ sổ tay (Notebook Shelf) có độ dày trang 3D. */
@Composable
fun NotebookCoverCard(
    name: String,
    noteCount: Int,
    coverColorIndex: Int,
    coverStyle: NotebookCoverStyle,
    spineLabel: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val base = notebookCoverBaseColor(coverColorIndex)
    val isLightCover = coverColorIndex == 11
    val fgColor = if (isLightCover) Color(0xFF2B221A) else Color(0xFFFAF3E0)
    val accentColor = if (isLightCover) Color(0xFF8C3B2B) else Color(0xFFE7C88B)
    val liftScale by animateFloatAsState(
        targetValue = if (selected) 1.05f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "notebook_cover_lift",
    )
    val liftY by animateFloatAsState(
        targetValue = if (selected) -4f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "notebook_cover_offset",
    )

    Box(
        modifier = modifier
            .width(130.dp)
            .height(98.dp)
            .graphicsLayer {
                scaleX = liftScale
                scaleY = liftScale
                translationY = liftY.dp.toPx()
            },
    ) {
        // Lớp mép giấy dày phía sau bìa sổ tạo cảm giác khối 3D
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp, top = 4.dp),
            shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp),
            color = Color(0xFFEDE4D2),
            shadowElevation = if (selected) 8.dp else 3.dp,
        ) {}

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 4.dp, bottom = 4.dp)
                .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 12.dp, bottomEnd = 12.dp))
                .then(
                    if (selected) {
                        Modifier.border(
                            width = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 12.dp, bottomEnd = 12.dp),
                        )
                    } else {
                        Modifier
                    },
                )
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 12.dp, bottomEnd = 12.dp),
            color = base,
            shadowElevation = if (selected) 6.dp else 2.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Họa tiết chất liệu bìa & gáy sách
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (coverStyle) {
                        NotebookCoverStyle.LINEN -> {
                            var y = 6.dp.toPx()
                            while (y < size.height) {
                                drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                                y += 6.dp.toPx()
                            }
                            var x = 14.dp.toPx()
                            while (x < size.width) {
                                drawLine(Color.Black.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                                x += 7.dp.toPx()
                            }
                        }
                        NotebookCoverStyle.MARBLE -> {
                            drawRect(
                                brush = Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, Color.Black.copy(alpha = 0.18f)),
                                ),
                            )
                            drawLine(
                                Color.White.copy(alpha = 0.15f),
                                Offset(size.width * 0.18f, 0f),
                                Offset(size.width * 0.85f, size.height),
                                2.dp.toPx(),
                            )
                        }
                        NotebookCoverStyle.KRAFT -> {
                            var i = 0
                            while (i < 16) {
                                val px = (i * 19 % size.width.toInt()).toFloat()
                                val py = (i * 31 % size.height.toInt()).toFloat()
                                drawCircle(Color.Black.copy(alpha = 0.07f), radius = 1.2.dp.toPx(), center = Offset(px, py))
                                i++
                            }
                        }
                        NotebookCoverStyle.LEATHER -> {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.08f), Color.Transparent, Color.Black.copy(alpha = 0.18f)),
                                ),
                            )
                        }
                    }
                    // Gáy sổ khâu chỉ + viền sáng nổi khối bên trái
                    drawRect(Color.Black.copy(alpha = 0.24f), Offset.Zero, Size(14.dp.toPx(), size.height))
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(14.5.dp.toPx(), 0f),
                        end = Offset(14.5.dp.toPx(), size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                    drawLine(
                        color = accentColor.copy(alpha = 0.72f),
                        start = Offset(17.dp.toPx(), 4.dp.toPx()),
                        end = Offset(17.dp.toPx(), size.height - 4.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f),
                    )
                    // Dây thun kẹp sổ bên phải kiểu Moleskine
                    drawRect(
                        color = Color.Black.copy(alpha = 0.30f),
                        topLeft = Offset(size.width - 14.dp.toPx(), 0f),
                        size = Size(5.dp.toPx(), size.height),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 24.dp, end = 18.dp, top = 10.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (spineLabel.isNotBlank()) {
                        Text(
                            text = spineLabel.uppercase(),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = fgColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$noteCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor.copy(alpha = 0.78f),
                    )
                }
            }
        }
    }
}

/**
 * Phát âm thanh lật trang giấy nhẹ nhàng được tổng hợp hoàn toàn offline bằng `AudioTrack`
 * (không cần file âm thanh nhúng, không cần quyền đặc biệt).
 */
object PaperSoundEffect {
    private const val SAMPLE_RATE = 22_050

    fun playPageFlip(context: Context) {
        thread(name = "vnotes-page-flip", isDaemon = true) {
            runCatching {
                val durationMs = 115
                val numSamples = (SAMPLE_RATE * durationMs) / 1000
                val buffer = ShortArray(numSamples)
                val rng = Random(System.nanoTime())
                var prev = 0f
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples.toFloat()
                    // Envelope giống tiếng sột soạt trang giấy mỏng
                    val env = sin(t * PI).toFloat() * exp(-t * 2.2f)
                    val white = rng.nextFloat() * 2f - 1f
                    // Lọc thông dải nhẹ để nghe mềm như giấy thay vì tiếng xì
                    val filtered = (white - prev * 0.65f) * 0.45f
                    prev = white
                    val sample = (filtered * env * 0.22f * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buffer[i] = sample.toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep(durationMs + 40L)
                track.stop()
                track.release()
            }
        }
    }
}
