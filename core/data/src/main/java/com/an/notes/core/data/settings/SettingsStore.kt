package com.an.notes.core.data.settings

import android.content.Context
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.CardCornerStyle
import com.an.notes.core.common.settings.CardDensity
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

    private val _trashAutoPurgeDays = MutableStateFlow(prefs.getInt(KEY_TRASH_PURGE_DAYS, DEFAULT_TRASH_PURGE_DAYS))
    val trashAutoPurgeDays: StateFlow<Int> = _trashAutoPurgeDays.asStateFlow()

    private val _autoBackupTreeUri = MutableStateFlow(prefs.getString(KEY_AUTO_BACKUP_URI, "").orEmpty())
    val autoBackupTreeUri: StateFlow<String> = _autoBackupTreeUri.asStateFlow()

    private val _autoBackupLastAt = MutableStateFlow(prefs.getLong(KEY_AUTO_BACKUP_LAST_AT, 0L))
    val autoBackupLastAt: StateFlow<Long> = _autoBackupLastAt.asStateFlow()

    private val _hasAppPin = MutableStateFlow(!prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty())
    val hasAppPin: StateFlow<Boolean> = _hasAppPin.asStateFlow()

    private val _cardDensity = MutableStateFlow(CardDensity.fromName(prefs.getString(KEY_CARD_DENSITY, null)))
    val cardDensity: StateFlow<CardDensity> = _cardDensity.asStateFlow()

    private val _cardCornerStyle = MutableStateFlow(CardCornerStyle.fromName(prefs.getString(KEY_CARD_CORNER, null)))
    val cardCornerStyle: StateFlow<CardCornerStyle> = _cardCornerStyle.asStateFlow()

    private val _showDashboard = MutableStateFlow(prefs.getBoolean(KEY_SHOW_DASHBOARD, true))
    val showDashboard: StateFlow<Boolean> = _showDashboard.asStateFlow()

    private val _pinnedOrderIds = MutableStateFlow(parseIdList(prefs.getString(KEY_PINNED_ORDER, null)))
    val pinnedOrderIds: StateFlow<List<Long>> = _pinnedOrderIds.asStateFlow()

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

    fun setTrashAutoPurgeDays(days: Int) {
        val safe = days.coerceIn(0, 365)
        prefs.edit().putInt(KEY_TRASH_PURGE_DAYS, safe).apply()
        _trashAutoPurgeDays.value = safe
    }

    fun setAutoBackupTreeUri(uriString: String) {
        prefs.edit().putString(KEY_AUTO_BACKUP_URI, uriString).apply()
        _autoBackupTreeUri.value = uriString
    }

    fun setAutoBackupLastAt(timestampMs: Long) {
        prefs.edit().putLong(KEY_AUTO_BACKUP_LAST_AT, timestampMs).apply()
        _autoBackupLastAt.value = timestampMs
    }

    fun setCardDensity(density: CardDensity) {
        prefs.edit().putString(KEY_CARD_DENSITY, density.name).apply()
        _cardDensity.value = density
    }

    fun setCardCornerStyle(style: CardCornerStyle) {
        prefs.edit().putString(KEY_CARD_CORNER, style.name).apply()
        _cardCornerStyle.value = style
    }

    fun setShowDashboard(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_DASHBOARD, show).apply()
        _showDashboard.value = show
    }

    fun setPinnedOrderIds(ids: List<Long>) {
        val clean = ids.filter { it > 0L }.distinct()
        prefs.edit().putString(KEY_PINNED_ORDER, clean.joinToString(",")).apply()
        _pinnedOrderIds.value = clean
    }

    private fun parseIdList(raw: String?): List<Long> =
        raw.orEmpty()
            .split(',')
            .mapNotNull { it.trim().toLongOrNull() }
            .filter { it > 0L }
            .distinct()

    /** Lưu mã PIN dự phòng cho Khoá ứng dụng bằng PBKDF2-HMAC-SHA256 + muối ngẫu nhiên. */
    fun setAppPin(pin: String): Boolean {
        val clean = pin.trim()
        if (clean.length !in 4..12) return false
        val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        val hash = hashPin(clean.toCharArray(), salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP))
            .putString(KEY_PIN_HASH, android.util.Base64.encodeToString(hash, android.util.Base64.NO_WRAP))
            .apply()
        _hasAppPin.value = true
        return true
    }

    fun clearAppPin() {
        prefs.edit().remove(KEY_PIN_SALT).remove(KEY_PIN_HASH).apply()
        _hasAppPin.value = false
    }

    fun verifyAppPin(pin: String): Boolean {
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val hashB64 = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val salt = runCatching { android.util.Base64.decode(saltB64, android.util.Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { android.util.Base64.decode(hashB64, android.util.Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = hashPin(pin.trim().toCharArray(), salt)
        return java.security.MessageDigest.isEqual(expected, actual)
    }

    fun getNoteScrollPosition(noteId: Long): Int {
        if (noteId <= 0L) return 0
        return prefs.getInt("$KEY_SCROLL_PREFIX$noteId", 0).coerceAtLeast(0)
    }

    fun setNoteScrollPosition(noteId: Long, scrollPx: Int) {
        if (noteId <= 0L) return
        prefs.edit().putInt("$KEY_SCROLL_PREFIX$noteId", scrollPx.coerceAtLeast(0)).apply()
    }

    private fun hashPin(pin: CharArray, salt: ByteArray): ByteArray {
        val spec = javax.crypto.spec.PBEKeySpec(pin, salt, PIN_ITERATIONS, 256)
        return try {
            javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            pin.fill('\u0000')
        }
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
        const val KEY_TRASH_PURGE_DAYS = "trash_auto_purge_days"
        const val KEY_AUTO_BACKUP_URI = "auto_backup_tree_uri"
        const val KEY_AUTO_BACKUP_LAST_AT = "auto_backup_last_at"
        const val KEY_PIN_SALT = "app_pin_salt"
        const val KEY_PIN_HASH = "app_pin_hash"
        const val KEY_SCROLL_PREFIX = "note_scroll_"
        const val KEY_CARD_DENSITY = "card_density"
        const val KEY_CARD_CORNER = "card_corner_style"
        const val KEY_SHOW_DASHBOARD = "show_dashboard"
        const val KEY_PINNED_ORDER = "pinned_order_ids"
        const val DEFAULT_TRASH_PURGE_DAYS = 30
        const val PIN_ITERATIONS = 100_000
    }
}
