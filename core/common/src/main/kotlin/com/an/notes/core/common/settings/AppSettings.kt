package com.an.notes.core.common.settings

/** Chế độ giao diện. Không phụ thuộc Android để dùng chung cho data & UI. */
enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun fromName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

/**
 * Ngôn ngữ hiển thị của app.
 *
 * [languageTag] là thẻ BCP-47 dùng cho [java.util.Locale.forLanguageTag];
 * SYSTEM dùng ngôn ngữ của thiết bị (chuỗi rỗng = không override).
 */
enum class AppLanguage(val languageTag: String) {
    SYSTEM(""),
    ENGLISH("en"),
    VIETNAMESE("vi");

    companion object {
        fun fromName(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}
