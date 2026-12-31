package com.an.notes.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.CardCornerStyle
import com.an.notes.core.common.settings.CardDensity
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.common.settings.ThemeMode
import com.an.notes.core.ui.locale.LocalHostActivity

/** Trạng thái dark theme thực tế do app chọn (không phụ thuộc mù vào system). */
val LocalIsDarkTheme = staticCompositionLocalOf { false }

/** Trạng thái bật/tắt màu động Material You theo hệ thống. */
val LocalDynamicColor = staticCompositionLocalOf { false }

/** Phông chữ mặc định hiện tại của app. */
val LocalDefaultNoteFont = staticCompositionLocalOf { NoteFont.BE_VIETNAM_PRO }

/** Phong cách giao diện: MODERN (Google Keep) hoặc NOTEBOOK (Cuốn sổ tay thật). */
val LocalAppStyle = staticCompositionLocalOf { AppStyle.MODERN }

/** Kiểu giấy sổ tay: RULED / GRID / DOTTED / BLANK. */
val LocalPaperPattern = staticCompositionLocalOf { PaperPattern.RULED }

/** Bộ màu nhấn chủ đạo hiện tại. */
val LocalAccentTheme = staticCompositionLocalOf { AccentTheme.DEFAULT }

private val BrandBlue = Color(0xFF1B64E7)
private val BrandBlueDark = Color(0xFF91B7FF)
private val WarmAmber = Color(0xFFD97706)
private val WarmAmberLight = Color(0xFFFEF3C7)

private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBE6FF),
    onPrimaryContainer = Color(0xFF0A2463),
    secondary = WarmAmber,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = WarmAmberLight,
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF042F2E),
    background = Color(0xFFFBF9F5),
    onBackground = Color(0xFF1C1B19),
    surface = Color(0xFFFBF9F5),
    onSurface = Color(0xFF1C1B19),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F3EC),
    surfaceContainer = Color(0xFFF1EDE5),
    surfaceContainerHigh = Color(0xFFEBE6DC),
    surfaceContainerHighest = Color(0xFFE3DDD2),
    surfaceVariant = Color(0xFFECE8DF),
    onSurfaceVariant = Color(0xFF5C5852),
    outline = Color(0xFF9C968B),
    outlineVariant = Color(0xFFE0DACF),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColors = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = Color(0xFF002766),
    primaryContainer = Color(0xFF173D8C),
    onPrimaryContainer = Color(0xFFD8E5FF),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF5C3404),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF121316),
    onBackground = Color(0xFFECEAE4),
    surface = Color(0xFF121316),
    onSurface = Color(0xFFECEAE4),
    surfaceContainerLowest = Color(0xFF0D0E10),
    surfaceContainerLow = Color(0xFF18191E),
    surfaceContainer = Color(0xFF1E2026),
    surfaceContainerHigh = Color(0xFF262830),
    surfaceContainerHighest = Color(0xFF2E313B),
    surfaceVariant = Color(0xFF23252C),
    onSurfaceVariant = Color(0xFFA8A49B),
    outline = Color(0xFF6B6E78),
    outlineVariant = Color(0xFF32353E),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF7F1D1D),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFEE2E2),
)

// ---------- Bảng màu phong cách "Cuốn sổ tay ngoài đời thật" ----------
private val NotebookLightColors = lightColorScheme(
    primary = Color(0xFF8C3B2B),            // Bìa da nâu đỏ / bút mực cổ điển
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3DDD6),
    onPrimaryContainer = Color(0xFF42180F),
    secondary = Color(0xFF9A6B2F),          // Chỉ khâu vàng đồng
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E7CC),
    onSecondaryContainer = Color(0xFF3E2607),
    tertiary = Color(0xFF2F5E4E),           // Xanh rêu bookmark
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6EAE2),
    onTertiaryContainer = Color(0xFF0E2D22),
    background = Color(0xFFF4ECDA),         // Giấy kem ấm áp như sổ Moleskine
    onBackground = Color(0xFF2B221A),       // Mực nâu đen espresso
    surface = Color(0xFFF4ECDA),
    onSurface = Color(0xFF2B221A),
    surfaceContainerLowest = Color(0xFFFCF7EB),
    surfaceContainerLow = Color(0xFFF0E6D1),
    surfaceContainer = Color(0xFFE9DDC4),
    surfaceContainerHigh = Color(0xFFE1D2B6),
    surfaceContainerHighest = Color(0xFFD7C5A5),
    surfaceVariant = Color(0xFFE7DAC0),
    onSurfaceVariant = Color(0xFF665643),
    outline = Color(0xFF9C8B72),
    outlineVariant = Color(0xFFD5C5A7),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

private val NotebookDarkColors = darkColorScheme(
    primary = Color(0xFFE29582),
    onPrimary = Color(0xFF491B12),
    primaryContainer = Color(0xFF672B1F),
    onPrimaryContainer = Color(0xFFFFDDD4),
    secondary = Color(0xFFD7B176),
    onSecondary = Color(0xFF3E2707),
    secondaryContainer = Color(0xFF5A3B12),
    onSecondaryContainer = Color(0xFFF8E7CC),
    tertiary = Color(0xFF8CC4AF),
    onTertiary = Color(0xFF12372A),
    tertiaryContainer = Color(0xFF214E3E),
    onTertiaryContainer = Color(0xFFD5EAE2),
    background = Color(0xFF1C1814),         // Giấy da nâu tối buổi đêm
    onBackground = Color(0xFFEEE4D3),
    surface = Color(0xFF1C1814),
    onSurface = Color(0xFFEEE4D3),
    surfaceContainerLowest = Color(0xFF161310),
    surfaceContainerLow = Color(0xFF241F19),
    surfaceContainer = Color(0xFF2C261F),
    surfaceContainerHigh = Color(0xFF352E25),
    surfaceContainerHighest = Color(0xFF3F372D),
    surfaceVariant = Color(0xFF312A22),
    onSurfaceVariant = Color(0xFFB6A893),
    outline = Color(0xFF7B6E5C),
    outlineVariant = Color(0xFF453C31),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF7F1D1D),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFEE2E2),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun buildTypography(base: FontFamily, display: FontFamily): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = base,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = base,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = base,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = base,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = base,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = base,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = base,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = base,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

private data class AccentTokenSet(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
)

private fun accentTokens(accent: AccentTheme, darkTheme: Boolean): AccentTokenSet? = when (accent) {
    AccentTheme.DEFAULT -> null
    AccentTheme.OCEAN -> if (darkTheme) {
        AccentTokenSet(
            primary = Color(0xFF7DD3FC),
            onPrimary = Color(0xFF00344A),
            primaryContainer = Color(0xFF034C6B),
            onPrimaryContainer = Color(0xFFC9ECFF),
            secondary = Color(0xFF5EEAD4),
            onSecondary = Color(0xFF003731),
            secondaryContainer = Color(0xFF0E4D46),
            onSecondaryContainer = Color(0xFFCCFBF1),
            tertiary = Color(0xFF93C5FD),
            tertiaryContainer = Color(0xFF1E3A8A),
            onTertiaryContainer = Color(0xFFDBEAFE),
        )
    } else {
        AccentTokenSet(
            primary = Color(0xFF0284C7),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE0F2FE),
            onPrimaryContainer = Color(0xFF082F49),
            secondary = Color(0xFF0D9488),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFCCFBF1),
            onSecondaryContainer = Color(0xFF042F2E),
            tertiary = Color(0xFF2563EB),
            tertiaryContainer = Color(0xFFDBEAFE),
            onTertiaryContainer = Color(0xFF1E3A8A),
        )
    }
    AccentTheme.FOREST -> if (darkTheme) {
        AccentTokenSet(
            primary = Color(0xFF86EFAC),
            onPrimary = Color(0xFF052E16),
            primaryContainer = Color(0xFF16532D),
            onPrimaryContainer = Color(0xFFDCFCE7),
            secondary = Color(0xFFA7F3D0),
            onSecondary = Color(0xFF022C22),
            secondaryContainer = Color(0xFF065F46),
            onSecondaryContainer = Color(0xFFD1FAE5),
            tertiary = Color(0xFFFDE047),
            tertiaryContainer = Color(0xFF422006),
            onTertiaryContainer = Color(0xFFFEF9C3),
        )
    } else {
        AccentTokenSet(
            primary = Color(0xFF15803D),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDCFCE7),
            onPrimaryContainer = Color(0xFF052E16),
            secondary = Color(0xFF059669),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFD1FAE5),
            onSecondaryContainer = Color(0xFF022C22),
            tertiary = Color(0xFFCA8A04),
            tertiaryContainer = Color(0xFFFEF9C3),
            onTertiaryContainer = Color(0xFF422006),
        )
    }
    AccentTheme.CHERRY -> if (darkTheme) {
        AccentTokenSet(
            primary = Color(0xFFFDA4AF),
            onPrimary = Color(0xFF4C0519),
            primaryContainer = Color(0xFF881337),
            onPrimaryContainer = Color(0xFFFFE4E6),
            secondary = Color(0xFFF9A8D4),
            onSecondary = Color(0xFF500724),
            secondaryContainer = Color(0xFF831843),
            onSecondaryContainer = Color(0xFFFCE7F3),
            tertiary = Color(0xFFFDBA74),
            tertiaryContainer = Color(0xFF7C2D12),
            onTertiaryContainer = Color(0xFFFFEDD5),
        )
    } else {
        AccentTokenSet(
            primary = Color(0xFFE11D48),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFE4E6),
            onPrimaryContainer = Color(0xFF4C0519),
            secondary = Color(0xFFDB2777),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFCE7F3),
            onSecondaryContainer = Color(0xFF500724),
            tertiary = Color(0xFFEA580C),
            tertiaryContainer = Color(0xFFFFEDD5),
            onTertiaryContainer = Color(0xFF431407),
        )
    }
    AccentTheme.AMBER -> if (darkTheme) {
        AccentTokenSet(
            primary = Color(0xFFFCD34D),
            onPrimary = Color(0xFF451A03),
            primaryContainer = Color(0xFF78350F),
            onPrimaryContainer = Color(0xFFFEF3C7),
            secondary = Color(0xFFFDBA74),
            onSecondary = Color(0xFF431407),
            secondaryContainer = Color(0xFF7C2D12),
            onSecondaryContainer = Color(0xFFFFEDD5),
            tertiary = Color(0xFFFB7185),
            tertiaryContainer = Color(0xFF881337),
            onTertiaryContainer = Color(0xFFFFE4E6),
        )
    } else {
        AccentTokenSet(
            primary = Color(0xFFD97706),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFEF3C7),
            onPrimaryContainer = Color(0xFF451A03),
            secondary = Color(0xFFEA580C),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFFEDD5),
            onSecondaryContainer = Color(0xFF431407),
            tertiary = Color(0xFFBE123C),
            tertiaryContainer = Color(0xFFFFE4E6),
            onTertiaryContainer = Color(0xFF4C0519),
        )
    }
    AccentTheme.LAVENDER -> if (darkTheme) {
        AccentTokenSet(
            primary = Color(0xFFC4B5FD),
            onPrimary = Color(0xFF2E1065),
            primaryContainer = Color(0xFF4C1D95),
            onPrimaryContainer = Color(0xFFEDE9FE),
            secondary = Color(0xFFF0ABFC),
            onSecondary = Color(0xFF4A044E),
            secondaryContainer = Color(0xFF701A75),
            onSecondaryContainer = Color(0xFFFAE8FF),
            tertiary = Color(0xFF93C5FD),
            tertiaryContainer = Color(0xFF1E3A8A),
            onTertiaryContainer = Color(0xFFDBEAFE),
        )
    } else {
        AccentTokenSet(
            primary = Color(0xFF7C3AED),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFEDE9FE),
            onPrimaryContainer = Color(0xFF2E1065),
            secondary = Color(0xFFC026D3),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFAE8FF),
            onSecondaryContainer = Color(0xFF4A044E),
            tertiary = Color(0xFF2563EB),
            tertiaryContainer = Color(0xFFDBEAFE),
            onTertiaryContainer = Color(0xFF1E3A8A),
        )
    }
}

/** Màu đại diện của từng bộ màu nhấn để hiển thị trong bộ chọn Cài đặt. */
fun accentSwatchColor(accent: AccentTheme, darkTheme: Boolean = false): Color = when (accent) {
    AccentTheme.DEFAULT -> if (darkTheme) BrandBlueDark else BrandBlue
    else -> accentTokens(accent, darkTheme)?.primary ?: BrandBlue
}

/** Resolve bảng màu đầy đủ cho app và thẻ xem trước trong Cài đặt. */
fun resolveNotesColorScheme(
    darkTheme: Boolean,
    appStyle: AppStyle,
    accentTheme: AccentTheme = AccentTheme.DEFAULT,
    dynamicScheme: ColorScheme? = null,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
): ColorScheme {
    val base = when {
        themeMode == ThemeMode.AMOLED -> AmoledDarkColors
        themeMode == ThemeMode.SEPIA -> SepiaLightColors
        appStyle == AppStyle.NOTEBOOK -> if (darkTheme) NotebookDarkColors else NotebookLightColors
        darkTheme -> DarkColors
        else -> LightColors
    }
    if (dynamicScheme != null && themeMode != ThemeMode.AMOLED && themeMode != ThemeMode.SEPIA) {
        return if (appStyle == AppStyle.NOTEBOOK) {
            base.copy(
                primary = dynamicScheme.primary,
                onPrimary = dynamicScheme.onPrimary,
                primaryContainer = dynamicScheme.primaryContainer,
                onPrimaryContainer = dynamicScheme.onPrimaryContainer,
                inversePrimary = dynamicScheme.inversePrimary,
                secondary = dynamicScheme.secondary,
                onSecondary = dynamicScheme.onSecondary,
                secondaryContainer = dynamicScheme.secondaryContainer,
                onSecondaryContainer = dynamicScheme.onSecondaryContainer,
                tertiary = dynamicScheme.tertiary,
                onTertiary = dynamicScheme.onTertiary,
                tertiaryContainer = dynamicScheme.tertiaryContainer,
                onTertiaryContainer = dynamicScheme.onTertiaryContainer,
            )
        } else {
            dynamicScheme
        }
    }
    val tokens = accentTokens(accentTheme, darkTheme) ?: return base
    return base.copy(
        primary = tokens.primary,
        onPrimary = tokens.onPrimary,
        primaryContainer = tokens.primaryContainer,
        onPrimaryContainer = tokens.onPrimaryContainer,
        secondary = tokens.secondary,
        onSecondary = tokens.onSecondary,
        secondaryContainer = tokens.secondaryContainer,
        onSecondaryContainer = tokens.onSecondaryContainer,
        tertiary = tokens.tertiary,
        tertiaryContainer = tokens.tertiaryContainer,
        onTertiaryContainer = tokens.onTertiaryContainer,
    )
}

/**
 * Theme chính của VNotes: cảm hứng Google Keep ấm áp, tối giản, phông chữ tiếng Việt
 * sắc nét và 12 bảng màu thẻ ghi chú.
 */
@Composable
fun NotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    defaultFont: NoteFont = NoteFont.BE_VIETNAM_PRO,
    appStyle: AppStyle = AppStyle.MODERN,
    paperPattern: PaperPattern = PaperPattern.RULED,
    accentTheme: AccentTheme = AccentTheme.DEFAULT,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    cardDensity: CardDensity = CardDensity.COMFORTABLE,
    cardCornerStyle: CardCornerStyle = CardCornerStyle.ROUNDED,
    content: @Composable () -> Unit,
) {
    val effectiveDark = when (themeMode) {
        ThemeMode.AMOLED -> true
        ThemeMode.SEPIA -> false
        else -> darkTheme
    }
    val context = LocalContext.current
    val hostActivity = LocalHostActivity.current
    val dynamicSupported = dynamicColor &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        themeMode != ThemeMode.AMOLED &&
        themeMode != ThemeMode.SEPIA
    val dynamicScheme: ColorScheme? = if (dynamicSupported) {
        val dynamicContext = hostActivity ?: context.applicationContext ?: context
        if (effectiveDark) dynamicDarkColorScheme(dynamicContext) else dynamicLightColorScheme(dynamicContext)
    } else {
        null
    }

    val colorScheme = resolveNotesColorScheme(
        darkTheme = effectiveDark,
        appStyle = appStyle,
        accentTheme = accentTheme,
        dynamicScheme = dynamicScheme,
        themeMode = themeMode,
    )
    val bodyFamily = AppFonts.fontFamily(defaultFont)
    val displayFamily = if (appStyle == AppStyle.NOTEBOOK) AppFonts.Lora else AppFonts.PlusJakartaSans
    val typography = buildTypography(base = bodyFamily, display = displayFamily)

    CompositionLocalProvider(
        LocalIsDarkTheme provides effectiveDark,
        LocalDynamicColor provides dynamicSupported,
        LocalDefaultNoteFont provides defaultFont,
        LocalAppStyle provides appStyle,
        LocalPaperPattern provides paperPattern,
        LocalAccentTheme provides accentTheme,
        LocalThemeMode provides themeMode,
        LocalCardDensity provides cardDensity,
        LocalCardCornerStyle provides cardCornerStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content,
        )
    }
}

/** Số lượng màu thẻ kiểu Google Keep (0 = màu mặc định). */
const val NOTE_COLOR_COUNT = 12

@Composable
fun noteContainerColor(index: Int): Color {
    val dark = LocalIsDarkTheme.current
    return when (index) {
        1 -> if (dark) Color(0xFF4A2829) else Color(0xFFFDE8E6) // Coral / Đỏ san hô
        2 -> if (dark) Color(0xFF4C3320) else Color(0xFFFEEAD3) // Peach / Đào ấm
        3 -> if (dark) Color(0xFF4A411B) else Color(0xFFFFF5CC) // Butter / Vàng bơ
        4 -> if (dark) Color(0xFF28422A) else Color(0xFFE4F4DC) // Sage / Xanh lá non
        5 -> if (dark) Color(0xFF1D403E) else Color(0xFFD6F5EF) // Mint / Bạc hà
        6 -> if (dark) Color(0xFF1F384C) else Color(0xFFDCF0FD) // Sky / Xanh da trời
        7 -> if (dark) Color(0xFF242F52) else Color(0xFFE3EAFF) // Cobalt Mist / Xanh dương nhạt
        8 -> if (dark) Color(0xFF3A294E) else Color(0xFFF0E6FF) // Lavender / Oải hương
        9 -> if (dark) Color(0xFF4C283C) else Color(0xFFFCE4F0) // Blossom / Hồng phấn
        10 -> if (dark) Color(0xFF3E3128) else Color(0xFFF2E8DE) // Clay / Nâu kem
        11 -> if (dark) Color(0xFF2D3138) else Color(0xFFECEFF4) // Fog / Xám sương
        else -> if (LocalDynamicColor.current && LocalAppStyle.current == AppStyle.MODERN) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            if (dark) Color(0xFF1B1D22) else Color(0xFFFFFFFF)
        }
    }
}

@Composable
fun noteBorderColor(index: Int): Color {
    val dark = LocalIsDarkTheme.current
    return when (index) {
        0 -> if (LocalDynamicColor.current && LocalAppStyle.current == AppStyle.MODERN) {
            MaterialTheme.colorScheme.outlineVariant
        } else {
            if (dark) Color(0xFF2E323C) else Color(0xFFE5DFD5)
        }
        else -> noteContainerColor(index).copy(
            red = (noteContainerColor(index).red * (if (dark) 1.3f else 0.90f)).coerceIn(0f, 1f),
            green = (noteContainerColor(index).green * (if (dark) 1.3f else 0.90f)).coerceIn(0f, 1f),
            blue = (noteContainerColor(index).blue * (if (dark) 1.3f else 0.90f)).coerceIn(0f, 1f),
        )
    }
}

/** 12 màu chữ kiểu Microsoft Word (0 = màu mặc định). */
@Composable
fun richTextColor(index: Int): Color {
    val dark = LocalIsDarkTheme.current
    return when (index) {
        1 -> if (dark) Color(0xFFF87171) else Color(0xFFDC2626) // Crimson
        2 -> if (dark) Color(0xFFFB7185) else Color(0xFFE11D48) // Rose Red
        3 -> if (dark) Color(0xFFFB923C) else Color(0xFFEA580C) // Orange
        4 -> if (dark) Color(0xFFFBBF24) else Color(0xFFB45309) // Amber
        5 -> if (dark) Color(0xFFFACC15) else Color(0xFFA16207) // Gold
        6 -> if (dark) Color(0xFF4ADE80) else Color(0xFF15803D) // Forest
        7 -> if (dark) Color(0xFF2DD4BF) else Color(0xFF0F766E) // Teal
        8 -> if (dark) Color(0xFF60A5FA) else Color(0xFF1D4ED8) // Royal Blue
        9 -> if (dark) Color(0xFF818CF8) else Color(0xFF4338CA) // Indigo
        10 -> if (dark) Color(0xFFC084FC) else Color(0xFF7E22CE) // Plum
        11 -> if (dark) Color(0xFF9CA3AF) else Color(0xFF6B7280) // Slate Gray
        else -> Color.Unspecified
    }
}

/** 8 màu bút tô sáng (Highlight) kiểu Microsoft Word (0 = không tô). */
@Composable
fun richHighlightColor(index: Int): Color {
    val dark = LocalIsDarkTheme.current
    return when (index) {
        1 -> if (dark) Color(0x88CA8A04) else Color(0xFFFEF08A) // Yellow
        2 -> if (dark) Color(0x8865A30D) else Color(0xFFD9F99D) // Lime
        3 -> if (dark) Color(0x8815803D) else Color(0xFFBBF7D0) // Mint Green
        4 -> if (dark) Color(0x880369A1) else Color(0xFFBAE6FD) // Sky Blue
        5 -> if (dark) Color(0x881D4ED8) else Color(0xFFBFDBFE) // Soft Blue
        6 -> if (dark) Color(0x88BE123C) else Color(0xFFFECDD3) // Rose Pink
        7 -> if (dark) Color(0x886D28D9) else Color(0xFFDDD6FE) // Lavender
        8 -> if (dark) Color(0x88C2410C) else Color(0xFFFED7AA) // Apricot
        else -> Color.Transparent
    }
}

/** Màu tô nền đoạn văn nhẹ nhàng kiểu Paint Bucket của Word (0 = trong suốt). */
@Composable
fun paragraphShadingColor(index: Int): Color {
    val dark = LocalIsDarkTheme.current
    return when (index) {
        1 -> if (dark) Color(0x33CA8A04) else Color(0x55FEF08A)
        2 -> if (dark) Color(0x3365A30D) else Color(0x55D9F99D)
        3 -> if (dark) Color(0x3315803D) else Color(0x55BBF7D0)
        4 -> if (dark) Color(0x330369A1) else Color(0x55BAE6FD)
        5 -> if (dark) Color(0x331D4ED8) else Color(0x55BFDBFE)
        6 -> if (dark) Color(0x33BE123C) else Color(0x55FECDD3)
        7 -> if (dark) Color(0x336D28D9) else Color(0x55DDD6FE)
        8 -> if (dark) Color(0x33C2410C) else Color(0x55FED7AA)
        else -> Color.Transparent
    }
}

@Composable
fun calloutAccentColor(type: com.an.notes.core.common.rich.RichBlockType): Color {
    val dark = LocalIsDarkTheme.current
    return when (type) {
        com.an.notes.core.common.rich.RichBlockType.CALLOUT_TIP ->
            if (dark) Color(0xFF34D399) else Color(0xFF059669)
        com.an.notes.core.common.rich.RichBlockType.CALLOUT_WARN ->
            if (dark) Color(0xFFFBBF24) else Color(0xFFD97706)
        else -> if (dark) Color(0xFF60A5FA) else Color(0xFF2563EB)
    }
}
