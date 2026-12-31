package com.an.notes.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.an.notes.MainActivity
import com.an.notes.NotesApp
import com.an.notes.R
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.reminder.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Widget màn hình chính hiển thị nhanh ghi chú ghim / gần đây và nút tạo mới. */
class VNotesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? NotesApp
                val notes = runCatching { app?.container?.repository?.topNotesForWidget(3) }.getOrNull().orEmpty()
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, buildViews(context, notes))
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun buildViews(context: Context, notes: List<NoteEntity>): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_vnotes)

        val openAppIntent = PendingIntent.getActivity(
            context,
            100,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val newNoteIntent = PendingIntent.getActivity(
            context,
            101,
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_QUICK_ACTION, ACTION_NEW_NOTE)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val newChecklistIntent = PendingIntent.getActivity(
            context,
            102,
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_QUICK_ACTION, ACTION_NEW_CHECKLIST)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val searchIntent = PendingIntent.getActivity(
            context,
            103,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_QUICK_ACTION, ACTION_SEARCH)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        views.setOnClickPendingIntent(R.id.widget_title, openAppIntent)
        views.setOnClickPendingIntent(R.id.widget_btn_new, newNoteIntent)
        views.setOnClickPendingIntent(R.id.widget_btn_checklist, newChecklistIntent)
        views.setOnClickPendingIntent(R.id.widget_btn_search, searchIntent)

        val rowIds = listOf(R.id.widget_note_1, R.id.widget_note_2, R.id.widget_note_3)
        if (notes.isEmpty()) {
            views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
            rowIds.forEach { views.setViewVisibility(it, View.GONE) }
        } else {
            views.setViewVisibility(R.id.widget_empty, View.GONE)
            rowIds.forEachIndexed { idx, viewId ->
                val note = notes.getOrNull(idx)
                if (note == null) {
                    views.setViewVisibility(viewId, View.GONE)
                } else {
                    val label = buildString {
                        if (note.pinned) append("• ")
                        if (note.locked) append("🔒 ")
                        append(note.title.ifBlank { context.getString(com.an.notes.core.ui.R.string.note_untitled) })
                    }
                    views.setTextViewText(viewId, label)
                    views.setViewVisibility(viewId, View.VISIBLE)
                    val openNote = PendingIntent.getActivity(
                        context,
                        200 + idx,
                        Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(ReminderWorker.EXTRA_NOTE_ID, note.id)
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    views.setOnClickPendingIntent(viewId, openNote)
                }
            }
        }
        return views
    }

    companion object {
        const val EXTRA_QUICK_ACTION = "com.an.notes.extra.QUICK_ACTION"
        const val ACTION_NEW_NOTE = "new_note"
        const val ACTION_NEW_CHECKLIST = "new_checklist"
        const val ACTION_NEW_DRAWING = "new_drawing"
        const val ACTION_SEARCH = "search"

        fun requestRefresh(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, VNotesWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, VNotesWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }

        fun refreshAll(context: Context) {
            requestRefresh(context)
            StickyNoteWidgetProvider.requestRefresh(context)
            ChecklistWidgetProvider.requestRefresh(context)
            StreakWidgetProvider.requestRefresh(context)
        }
    }
}
