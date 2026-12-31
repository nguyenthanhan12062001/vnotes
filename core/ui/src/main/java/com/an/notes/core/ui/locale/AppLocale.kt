package com.an.notes.core.ui.locale

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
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
 * CompositionLocal này giữ lại Activity gốc để các màn hình cần Activity
 * (BiometricPrompt, FLAG_SECURE) luôn truy cập được sau khi đổi ngôn ngữ.
 */
val LocalHostActivity = staticCompositionLocalOf<FragmentActivity?> { null }

/** Ngôn ngữ đang áp dụng trong cây Compose để Popup/Dialog/DropdownMenu giữ đồng bộ. */
val LocalAppLanguage = staticCompositionLocalOf<AppLanguage> { AppLanguage.SYSTEM }

/**
 * ContextWrapper giữ nguyên chuỗi baseContext trỏ về Activity host (để
 * `LocalActivityResultRegistryOwner`, `LocalOnBackPressedDispatcherOwner`,
 * `Toast`, `PackageManager`, `ContentResolver` vẫn tìm thấy Activity),
 * nhưng ghi đè `resources`/`assets` sang Context đã override locale.
 */
private class LocalizedContextWrapper(
    base: Context,
    private val localized: Context,
) : ContextWrapper(base) {
    override fun getResources(): Resources = localized.resources
    override fun getAssets(): AssetManager = localized.assets
}

/**
 * Áp ngôn ngữ người dùng chọn cho toàn bộ cây Compose.
 *
 * Cách làm: tạo một Context đã override locale (cả `setLocale` lẫn `setLocales`),
 * bọc bằng [LocalizedContextWrapper] giữ nguyên chuỗi `ContextWrapper` về Activity gốc,
 * rồi cung cấp qua `LocalContext` + `LocalConfiguration` + `LocalAppLanguage`.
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

    /** Bọc Context đã override locale nhưng vẫn giữ chuỗi ContextWrapper tới Activity. */
    internal fun wrapContext(context: Context, configuration: Configuration): Context =
        LocalizedContextWrapper(
            base = context,
            localized = context.createConfigurationContext(configuration),
        )

    /** Dùng cho thành phần không phải Compose (notification, Worker, channel...). */
    fun string(context: Context, language: AppLanguage, id: Int): String =
        contextFor(context, language).resources.getString(id)

    fun overrideConfigurationFor(context: Context, language: AppLanguage): Configuration? {
        val locale = localeFor(language) ?: return null
        return Configuration().apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
            setLayoutDirection(locale)
        }
    }

    internal fun configurationFor(context: Context, locale: Locale): Configuration =
        Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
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
        // công bố Activity & ngôn ngữ để các màn hình/Popup dùng chung.
        CompositionLocalProvider(
            LocalHostActivity provides activity,
            LocalAppLanguage provides language,
        ) {
            content()
        }
        return
    }

    val configuration = remember(language, context) {
        AppLocale.configurationFor(context, locale)
    }
    val localized = remember(language, context) {
        AppLocale.wrapContext(context, configuration)
    }
    remember(locale) {
        Locale.setDefault(locale)
        true
    }
    CompositionLocalProvider(
        LocalContext provides localized,
        LocalConfiguration provides configuration,
        LocalHostActivity provides activity,
        LocalAppLanguage provides language,
    ) {
        content()
    }
}
