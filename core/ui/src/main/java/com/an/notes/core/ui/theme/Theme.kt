package com.an.notes.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Color(0xFF3F51B5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E3FF),
    onPrimaryContainer = Color(0xFF00105C),
    secondary = Color(0xFF5B5D72),
    secondaryContainer = Color(0xFFE0E1F9),
    onSecondaryContainer = Color(0xFF181A2C),
    surface = Color(0xFFFFFBFE),
    onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFE3E1EC),
    onSurfaceVariant = Color(0xFF46464F),
    error = Color(0xFFBA1A1A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB9C3FF),
    onPrimary = Color(0xFF00218A),
    primaryContainer = Color(0xFF26389C),
    onPrimaryContainer = Color(0xFFE0E3FF),
    secondary = Color(0xFFC4C5DD),
    secondaryContainer = Color(0xFF434659),
    onSecondaryContainer = Color(0xFFE0E1F9),
    surface = Color(0xFF131318),
    onSurface = Color(0xFFE4E1E6),
    surfaceVariant = Color(0xFF46464F),
    onSurfaceVariant = Color(0xFFC7C5D0),
    error = Color(0xFFFFB4AB),
)

/**
 * Theme của app. `darkTheme` do tầng app quyết định từ lựa chọn của người dùng
 * (theo hệ thống / sáng / tối) nên ở đây không đọc cấu hình hệ thống.
 */
@Composable
fun NotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(colorScheme = colorScheme, content = content)
}

/** Số lượng nhãn màu cho ghi chú (index 0 = màu mặc định). */
const val NOTE_COLOR_COUNT = 8

@Composable
fun noteContainerColor(index: Int): Color {
    val dark = isSystemInDarkTheme()
    return when (index) {
        1 -> if (dark) Color(0xFF5C2B2B) else Color(0xFFFFDAD6)
        2 -> if (dark) Color(0xFF5A3D1E) else Color(0xFFFFE2C4)
        3 -> if (dark) Color(0xFF544B1C) else Color(0xFFFAF2C0)
        4 -> if (dark) Color(0xFF2E4A2E) else Color(0xFFD6F0D4)
        5 -> if (dark) Color(0xFF1F4A48) else Color(0xFFCBEFEC)
        6 -> if (dark) Color(0xFF283A5C) else Color(0xFFD8E4FF)
        7 -> if (dark) Color(0xFF43305C) else Color(0xFFEBDCFF)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
}
