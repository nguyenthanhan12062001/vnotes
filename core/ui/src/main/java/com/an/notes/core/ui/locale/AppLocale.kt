package com.an.notes.core.ui.locale

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import com.an.notes.core.common.settings.AppLanguage
import java.util.Locale

/**
 * Activity đang host cây Compose.
 *
 * Vì [ProvideAppLocale] thay `LocalContext` bằng một Context đã override locale
 * (`createConfigurationContext` trả về `ContextImpl`, không phải Activity), code
 * UI không thể lấy Activity bằng `LocalContext.current as FragmentActivity`.
 * CompositionLocal này giữ lại Activity gốc để các màn hình cần Activity
 * (BiometricPrompt) vẫn hoạt động sau khi đổi ngôn ngữ.
 */
val LocalHostActivity = staticCompositionLocalOf<FragmentActivity?> { null }

/**
 * Áp ngôn ngữ người dùng chọn cho toàn bộ cây Compose.
 *
 * Cách làm: tạo một Context đã override locale rồi cung cấp lại qua
 * LocalContext + LocalConfiguration. Vì `stringResource()` đọc
 * LocalContext.current.resources và phụ thuộc LocalConfiguration, mọi chuỗi
 * trong app (kể cả của thư viện) sẽ đổi ngôn ngữ ngay lập tức, không cần
 * khởi động lại Activity và không cần quyền gì thêm.
 *
 * Không dùng appcompat/AppCompatDelegate để tránh thêm phụ thuộc và tránh việc
 * Activity bị recreate (đang có BiometricPrompt/FragmentActivity).
 */
object AppLocale {

    /** null nghĩa là theo ngôn ngữ hệ thống. */
    fun localeFor(language: AppLanguage): Locale? =
        language.languageTag.takeIf { it.isNotBlank() }?.let { Locale.forLanguageTag(it) }

    fun contextFor(context: Context, language: AppLanguage): Context {
        val locale = localeFor(language) ?: return context
        return context.createConfigurationContext(configurationFor(context, locale))
    }

    /** Dùng cho thành phần không phải Compose (notification, Worker, channel...). */
    fun string(context: Context, language: AppLanguage, id: Int): String =
        contextFor(context, language).resources.getString(id)

    internal fun configurationFor(context: Context, locale: Locale): Configuration =
        Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
}

/** Đi ngược chuỗi ContextWrapper để tìm Activity host (nếu có). */
private fun Context.findFragmentActivity(): FragmentActivity? {
    var current: Context? = this
    // Giới hạn số bước để không lặp vô hạn nếu một ContextWrapper tự tham chiếu.
    var depth = 0
    while (current != null && depth < MAX_WRAPPER_DEPTH) {
        if (current is FragmentActivity) return current
        current = (current as? ContextWrapper)?.baseContext
        depth++
    }
    return null
}

private const val MAX_WRAPPER_DEPTH = 16

@Composable
fun ProvideAppLocale(language: AppLanguage, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val locale = AppLocale.localeFor(language)

    if (locale == null) {
        // Theo ngôn ngữ hệ thống: giữ nguyên Context của Activity nhưng vẫn
        // công bố Activity để các màn hình dùng chung một cách lấy Activity.
        CompositionLocalProvider(LocalHostActivity provides activity) {
            content()
        }
        return
    }

    val configuration = remember(language, context) {
        AppLocale.configurationFor(context, locale)
    }
    val localized = remember(language, context) {
        context.createConfigurationContext(configuration)
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides configuration,
        LocalHostActivity provides activity,
    ) {
        content()
    }
}
