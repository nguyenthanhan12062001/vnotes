package com.an.notes.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.an.notes.core.common.settings.CardCornerStyle
import com.an.notes.core.common.settings.CardDensity
import com.an.notes.core.common.settings.ThemeMode

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.SYSTEM }
val LocalCardDensity = staticCompositionLocalOf { CardDensity.COMFORTABLE }
val LocalCardCornerStyle = staticCompositionLocalOf { CardCornerStyle.ROUNDED }

/** Bảng màu đen tuyền tối ưu màn hình OLED/AMOLED (0xFF000000). */
internal val AmoledDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF08224A),
    primaryContainer = Color(0xFF102A52),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFA7F3D0),
    onSecondary = Color(0xFF063729),
    secondaryContainer = Color(0xFF0A2E23),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFFCD34D),
    onTertiary = Color(0xFF3A2400),
    tertiaryContainer = Color(0xFF3B2804),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F3F5),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2F3F5),
    surfaceVariant = Color(0xFF121316),
    onSurfaceVariant = Color(0xFFB3B8C4),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0C),
    surfaceContainer = Color(0xFF101114),
    surfaceContainerHigh = Color(0xFF17191D),
    surfaceContainerHighest = Color(0xFF202328),
    outline = Color(0xFF3A3F4A),
    outlineVariant = Color(0xFF1F2229),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

/** Bảng màu Sepia dịu mắt giống giấy sách cổ ban ngày. */
internal val SepiaLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF7C4D25),
    onPrimary = Color(0xFFFFFBF2),
    primaryContainer = Color(0xFFF0D9B5),
    onPrimaryContainer = Color(0xFF3D220B),
    secondary = Color(0xFF6B5B45),
    onSecondary = Color(0xFFFFFBF2),
    secondaryContainer = Color(0xFFEADBC4),
    onSecondaryContainer = Color(0xFF33281B),
    tertiary = Color(0xFF5D6B3C),
    onTertiary = Color(0xFFFFFBF2),
    tertiaryContainer = Color(0xFFDDE6C3),
    onTertiaryContainer = Color(0xFF263010),
    background = Color(0xFFF5ECD7),
    onBackground = Color(0xFF35281C),
    surface = Color(0xFFF5ECD7),
    onSurface = Color(0xFF35281C),
    surfaceVariant = Color(0xFFEBE0C6),
    onSurfaceVariant = Color(0xFF63513E),
    surfaceContainerLowest = Color(0xFFFAF3E3),
    surfaceContainerLow = Color(0xFFF2E8D0),
    surfaceContainer = Color(0xFFECE0C5),
    surfaceContainerHigh = Color(0xFFE5D7B9),
    surfaceContainerHighest = Color(0xFFDECEAE),
    outline = Color(0xFF9C876E),
    outlineVariant = Color(0xFFD4C5A9),
    error = Color(0xFFB33939),
    onError = Color(0xFFFFFFFF),
)

/** Bán kính bo góc chuẩn cho thẻ ghi chú theo tùy chọn người dùng. */
fun cardCornerRadius(style: CardCornerStyle): Dp = when (style) {
    CardCornerStyle.SUBTLE -> 10.dp
    CardCornerStyle.ROUNDED -> 18.dp
    CardCornerStyle.SOFT -> 26.dp
}

/** Padding nội dung bên trong thẻ ghi chú theo mật độ hiển thị. */
fun cardContentPadding(density: CardDensity): Dp = when (density) {
    CardDensity.COMPACT -> 10.dp
    CardDensity.COMFORTABLE -> 14.dp
    CardDensity.SPACIOUS -> 18.dp
}

/** Khoảng cách giữa các thẻ ghi chú trong lưới/danh sách. */
fun cardGridSpacing(density: CardDensity): Dp = when (density) {
    CardDensity.COMPACT -> 8.dp
    CardDensity.COMFORTABLE -> 11.dp
    CardDensity.SPACIOUS -> 14.dp
}

/** Số dòng tối đa của phần xem trước nội dung thẻ ghi chú. */
fun cardPreviewMaxLines(density: CardDensity): Int = when (density) {
    CardDensity.COMPACT -> 3
    CardDensity.COMFORTABLE -> 6
    CardDensity.SPACIOUS -> 10
}
