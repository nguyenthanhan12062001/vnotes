package com.an.notes.core.common.settings

/** Chế độ giao diện. Không phụ thuộc Android để dùng chung cho data & UI. */
enum class ThemeMode {
    SYSTEM, LIGHT, DARK, AMOLED, SEPIA;

    companion object {
        fun fromName(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

/** Phong cách thiết kế tổng thể của app: Hiện đại (Google Keep) hoặc Sổ tay giấy thật. */
enum class AppStyle {
    MODERN, NOTEBOOK;

    companion object {
        fun fromName(raw: String?): AppStyle =
            entries.firstOrNull { it.name == raw } ?: MODERN
    }
}

/** Họa tiết giấy khi dùng phong cách Cuốn sổ tay thật. */
enum class PaperPattern {
    RULED, GRID, DOTTED, BLANK, KRAFT, VINTAGE, BLUEPRINT;

    companion object {
        fun fromName(raw: String?): PaperPattern =
            entries.firstOrNull { it.name == raw } ?: RULED
    }
}

/** Chất liệu bìa sổ tay tùy chỉnh. */
enum class NotebookCoverStyle {
    LEATHER, LINEN, KRAFT, MARBLE;

    companion object {
        fun fromName(raw: String?): NotebookCoverStyle =
            entries.firstOrNull { it.name == raw } ?: LEATHER
    }
}

/** Kiểu thanh công cụ đáy & nút tạo nhanh ở màn hình chính. */
enum class BottomDockStyle {
    CLASSIC,
    FLOATING_DOCK;

    companion object {
        fun fromName(raw: String?): BottomDockStyle =
            entries.firstOrNull { it.name == raw } ?: CLASSIC
    }
}

/** Bộ màu nhấn chủ đạo chọn sẵn cho ứng dụng. */
enum class AccentTheme {
    DEFAULT,
    OCEAN,
    FOREST,
    CHERRY,
    AMBER,
    LAVENDER;

    companion object {
        fun fromName(raw: String?): AccentTheme =
            entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

/** Chu kỳ lặp lại nhắc hẹn ghi chú. */
enum class RepeatMode {
    NONE, DAILY, WEEKLY, MONTHLY;

    companion object {
        fun fromName(raw: String?): RepeatMode =
            entries.firstOrNull { it.name == raw } ?: NONE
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

/** Kiểu hiển thị danh sách ghi chú (lưới so le, danh sách, bảng Kanban, dòng thời gian). */
enum class NotesViewMode {
    GRID, LIST, KANBAN, TIMELINE;

    companion object {
        fun fromName(raw: String?): NotesViewMode =
            entries.firstOrNull { it.name == raw } ?: GRID
    }
}

/** Mật độ hiển thị thẻ ghi chú trên màn hình chính. */
enum class CardDensity {
    COMPACT, COMFORTABLE, SPACIOUS;

    companion object {
        fun fromName(raw: String?): CardDensity =
            entries.firstOrNull { it.name == raw } ?: COMFORTABLE
    }
}

/** Độ bo góc của thẻ ghi chú. */
enum class CardCornerStyle {
    SUBTLE, ROUNDED, SOFT;

    companion object {
        fun fromName(raw: String?): CardCornerStyle =
            entries.firstOrNull { it.name == raw } ?: ROUNDED
    }
}

/** Nhóm phông chữ để phân loại trong bộ chọn phông. */
enum class FontCategory {
    SANS, SERIF, HANDWRITING, MONO
}

/**
 * Danh sách phông chữ hỗ trợ đầy đủ dấu tiếng Việt (đóng gói offline trong :core:ui).
 */
enum class NoteFont(
    val displayName: String,
    val category: FontCategory,
    val supportsHandwritingStyle: Boolean = false,
) {
    BE_VIETNAM_PRO("Be Vietnam Pro", FontCategory.SANS),
    PLUS_JAKARTA_SANS("Plus Jakarta Sans", FontCategory.SANS),
    INTER("Inter", FontCategory.SANS),
    LORA("Lora", FontCategory.SERIF),
    PLAYFAIR_DISPLAY("Playfair Display", FontCategory.SERIF),
    PATRICK_HAND("Patrick Hand", FontCategory.HANDWRITING, true),
    MALI("Mali", FontCategory.HANDWRITING, true),
    DANCING_SCRIPT("Dancing Script", FontCategory.HANDWRITING, true),
    PANGOLIN("Pangolin", FontCategory.HANDWRITING, true),
    SRIRACHA("Sriracha", FontCategory.HANDWRITING, true),
    JETBRAINS_MONO("JetBrains Mono", FontCategory.MONO);

    companion object {
        fun fromName(raw: String?): NoteFont? =
            if (raw.isNullOrBlank()) null else entries.firstOrNull { it.name == raw }

        fun fromNameOrDefault(raw: String?): NoteFont =
            fromName(raw) ?: BE_VIETNAM_PRO
    }
}
