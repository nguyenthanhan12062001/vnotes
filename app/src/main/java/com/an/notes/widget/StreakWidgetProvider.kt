package com.an.notes.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.an.notes.MainActivity
import com.an.notes.NotesApp
import com.an.notes.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Widget màn hình chính hiển thị Chuỗi ngày viết (Streak), số ghi chú và nút + tạo nhanh (100% offline). */
class StreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? NotesApp
                val notes = runCatching { app?.container?.repository?.allActiveAndArchivedNotes() }
                    .getOrNull().orEmpty()
                val zone = ZoneId.systemDefault()
                val activeDays = notes.flatMap { n ->
                    listOf(
                        Instant.ofEpochMilli(n.createdAt).atZone(zone).toLocalDate(),
                        Instant.ofEpochMilli(n.updatedAt).atZone(zone).toLocalDate(),
                    )
                }.toSet()
                val today = LocalDate.now(zone)
                var streak = 0
                var cursor = if (today in activeDays) today else today.minusDays(1)
                while (cursor in activeDays) {
                    streak++
                    cursor = cursor.minusDays(1)
                }
                val views = buildViews(context, streak = streak, activeNotes = notes.count { !it.archived })
                appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
            } finally {
                pending.finish()
            }
        }
    }

    private fun buildViews(context: Context, streak: Int, activeNotes: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_streak)
        views.setTextViewText(R.id.streak_widget_count, "🔥 ${streak}d")
        views.setTextViewText(
            R.id.streak_widget_subtitle,
            context.getString(R.string.streak_widget_summary, activeNotes),
        )
        val openApp = PendingIntent.getActivity(
            context,
            401,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val newNote = PendingIntent.getActivity(
            context,
            402,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(VNotesWidgetProvider.EXTRA_QUICK_ACTION, VNotesWidgetProvider.ACTION_NEW_NOTE)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.streak_widget_root, openApp)
        views.setOnClickPendingIntent(R.id.streak_widget_new_btn, newNote)
        return views
    }

    companion object {
        fun requestRefresh(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, StreakWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, StreakWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }
    }
}
