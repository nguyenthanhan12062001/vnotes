package com.an.notes.quick

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.an.notes.MainActivity
import com.an.notes.R
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.ui.locale.AppLocale
import com.an.notes.widget.VNotesWidgetProvider

/**
 * Cài đặt lối tắt nhấn giữ biểu tượng app (4 tác vụ nhanh: Ghi chú, Checklist, Vẽ, Tìm).
 * Dùng dynamic shortcuts để tự động hoạt động đúng trên cả bản `.debug` và release
 * đồng thời cập nhật nhãn theo ngôn ngữ EN/VI đang chọn.
 */
object AppShortcutsHelper {

    fun sync(context: Context, language: AppLanguage) {
        val icon = IconCompat.createWithResource(context, R.drawable.ic_notification)
        val shortcuts = listOf(
            buildShortcut(
                context = context,
                id = "new_note",
                label = AppLocale.string(context, language, R.string.shortcut_new_note),
                action = VNotesWidgetProvider.ACTION_NEW_NOTE,
                icon = icon,
            ),
            buildShortcut(
                context = context,
                id = "new_checklist",
                label = AppLocale.string(context, language, R.string.shortcut_new_checklist),
                action = VNotesWidgetProvider.ACTION_NEW_CHECKLIST,
                icon = icon,
            ),
            buildShortcut(
                context = context,
                id = "new_drawing",
                label = AppLocale.string(context, language, R.string.shortcut_new_drawing),
                action = VNotesWidgetProvider.ACTION_NEW_DRAWING,
                icon = icon,
            ),
            buildShortcut(
                context = context,
                id = "search_notes",
                label = AppLocale.string(context, language, R.string.shortcut_search),
                action = VNotesWidgetProvider.ACTION_SEARCH,
                icon = icon,
            ),
        )
        runCatching {
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        }
    }

    private fun buildShortcut(
        context: Context,
        id: String,
        label: String,
        action: String,
        icon: IconCompat,
    ): ShortcutInfoCompat {
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = Intent.ACTION_VIEW
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(VNotesWidgetProvider.EXTRA_QUICK_ACTION, action)
        }
        return ShortcutInfoCompat.Builder(context, id)
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(icon)
            .setIntent(intent)
            .build()
    }
}
