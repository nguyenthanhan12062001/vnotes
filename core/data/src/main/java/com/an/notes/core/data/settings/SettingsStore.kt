package com.an.notes.core.data.settings

import android.content.Context
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.NotesViewMode
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.common.settings.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Kho cài đặt người dùng (SharedPreferences riêng của app, MODE_PRIVATE).
 * Lưu theme, phong cách giao diện (Hiện đại / Cuốn sổ tay), kiểu giấy, màu động,
 * ngôn ngữ, phông chữ mặc định, chế độ lưới/danh sách và Khóa toàn bộ app.
 */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(ThemeMode.fromName(prefs.getString(KEY_THEME, null)))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _appStyle = MutableStateFlow(AppStyle.fromName(prefs.getString(KEY_APP_STYLE, null)))
    val appStyle: StateFlow<AppStyle> = _appStyle.asStateFlow()

    private val _paperPattern = MutableStateFlow(PaperPattern.fromName(prefs.getString(KEY_PAPER_PATTERN, null)))
    val paperPattern: StateFlow<PaperPattern> = _paperPattern.asStateFlow()

    private val _dynamicColor = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC, false))
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.fromName(prefs.getString(KEY_LANGUAGE, null)))
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _defaultFont = MutableStateFlow(NoteFont.fromNameOrDefault(prefs.getString(KEY_FONT, null)))
    val defaultFont: StateFlow<NoteFont> = _defaultFont.asStateFlow()

    private val _viewMode = MutableStateFlow(NotesViewMode.fromName(prefs.getString(KEY_VIEW_MODE, null)))
    val viewMode: StateFlow<NotesViewMode> = _viewMode.asStateFlow()

    private val _appLockEnabled = MutableStateFlow(prefs.getBoolean(KEY_APP_LOCK, false))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _pageFlipSound = MutableStateFlow(prefs.getBoolean(KEY_PAGE_FLIP_SOUND, true))
    val pageFlipSound: StateFlow<Boolean> = _pageFlipSound.asStateFlow()

    private val _bottomDockStyle = MutableStateFlow(BottomDockStyle.fromName(prefs.getString(KEY_BOTTOM_DOCK, null)))
    val bottomDockStyle: StateFlow<BottomDockStyle> = _bottomDockStyle.asStateFlow()

    private val _accentTheme = MutableStateFlow(AccentTheme.fromName(prefs.getString(KEY_ACCENT_THEME, null)))
    val accentTheme: StateFlow<AccentTheme> = _accentTheme.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun setAppStyle(style: AppStyle) {
        prefs.edit().putString(KEY_APP_STYLE, style.name).apply()
        _appStyle.value = style
    }

    fun setPaperPattern(pattern: PaperPattern) {
        prefs.edit().putString(KEY_PAPER_PATTERN, pattern.name).apply()
        _paperPattern.value = pattern
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC, enabled).apply()
        _dynamicColor.value = enabled
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _language.value = language
    }

    fun setDefaultFont(font: NoteFont) {
        prefs.edit().putString(KEY_FONT, font.name).apply()
        _defaultFont.value = font
    }

    fun setViewMode(mode: NotesViewMode) {
        prefs.edit().putString(KEY_VIEW_MODE, mode.name).apply()
        _viewMode.value = mode
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCK, enabled).apply()
        _appLockEnabled.value = enabled
    }

    fun setPageFlipSound(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PAGE_FLIP_SOUND, enabled).apply()
        _pageFlipSound.value = enabled
    }

    fun setBottomDockStyle(style: BottomDockStyle) {
        prefs.edit().putString(KEY_BOTTOM_DOCK, style.name).apply()
        _bottomDockStyle.value = style
    }

    fun setAccentTheme(accent: AccentTheme) {
        prefs.edit().putString(KEY_ACCENT_THEME, accent.name).apply()
        _accentTheme.value = accent
    }

    private companion object {
        const val PREFS_NAME = "vnotes_settings"
        const val KEY_THEME = "theme_mode"
        const val KEY_APP_STYLE = "app_style"
        const val KEY_PAPER_PATTERN = "paper_pattern"
        const val KEY_DYNAMIC = "dynamic_color"
        const val KEY_LANGUAGE = "app_language"
        const val KEY_FONT = "default_font"
        const val KEY_VIEW_MODE = "notes_view_mode"
        const val KEY_APP_LOCK = "app_lock_enabled"
        const val KEY_PAGE_FLIP_SOUND = "page_flip_sound"
        const val KEY_BOTTOM_DOCK = "bottom_dock_style"
        const val KEY_ACCENT_THEME = "accent_theme"
    }
}
