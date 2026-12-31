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
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.reminder.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Widget Checklist tương tác trực tiếp trên màn hình chính:
 * - Hiển thị danh sách việc gần nhất chưa khoá (tối đa 5 mục).
 * - Chạm từng dòng để tick hoàn thành trực tiếp vào Room DB mà không cần mở app.
 */
class ChecklistWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_ITEM) {
            val noteId = intent.getLongExtra(EXTRA_NOTE_ID, 0L)
            val itemId = intent.getStringExtra(EXTRA_ITEM_ID).orEmpty()
            if (noteId > 0L && itemId.isNotEmpty()) {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val app = context.applicationContext as? NotesApp
                        app?.container?.repository?.toggleChecklistItemFromWidget(noteId, itemId)
                        val manager = AppWidgetManager.getInstance(context)
                        val ids = manager.getAppWidgetIds(ComponentName(context, ChecklistWidgetProvider::class.java))
                        val note = runCatching { app?.container?.repository?.latestChecklistForWidget() }.getOrNull()
                        ids.forEach { id ->
                            manager.updateAppWidget(id, buildViews(context, id, note))
                        }
                        VNotesWidgetProvider.requestRefresh(context)
                        StickyNoteWidgetProvider.requestRefresh(context)
                    } finally {
                        pending.finish()
                    }
                }
                return
            }
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? NotesApp
                val note = runCatching { app?.container?.repository?.latestChecklistForWidget() }.getOrNull()
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, buildViews(context, id, note))
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_ITEM = "com.an.notes.widget.ACTION_TOGGLE_CHECKLIST_ITEM"
        const val EXTRA_NOTE_ID = "com.an.notes.widget.EXTRA_NOTE_ID"
        const val EXTRA_ITEM_ID = "com.an.notes.widget.EXTRA_ITEM_ID"

        fun buildViews(context: Context, widgetId: Int, note: NoteEntity?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_checklist)
            val rowIds = listOf(
                R.id.check_row_1,
                R.id.check_row_2,
                R.id.check_row_3,
                R.id.check_row_4,
                R.id.check_row_5,
            )

            val newChecklistIntent = PendingIntent.getActivity(
                context,
                widgetId * 100 + 99,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(VNotesWidgetProvider.EXTRA_QUICK_ACTION, VNotesWidgetProvider.ACTION_NEW_CHECKLIST)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.checklist_btn_new, newChecklistIntent)

            if (note == null || note.locked || note.trashed) {
                views.setTextViewText(R.id.checklist_title, context.getString(R.string.checklist_widget_label))
                views.setViewVisibility(R.id.checklist_empty, View.VISIBLE)
                rowIds.forEach { views.setViewVisibility(it, View.GONE) }
                val openApp = PendingIntent.getActivity(
                    context,
                    widgetId * 100 + 98,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.checklist_title, openApp)
                return views
            }

            views.setTextViewText(
                R.id.checklist_title,
                note.title.ifBlank { context.getString(R.string.checklist_widget_label) },
            )
            val openNote = PendingIntent.getActivity(
                context,
                widgetId * 100 + 97,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(ReminderWorker.EXTRA_NOTE_ID, note.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.checklist_title, openNote)

            val items = AppJson.decodeChecklist(note.checklist).take(5)
            if (items.isEmpty()) {
                views.setViewVisibility(R.id.checklist_empty, View.VISIBLE)
                rowIds.forEach { views.setViewVisibility(it, View.GONE) }
            } else {
                views.setViewVisibility(R.id.checklist_empty, View.GONE)
                rowIds.forEachIndexed { idx, viewId ->
                    val item = items.getOrNull(idx)
                    if (item == null) {
                        views.setViewVisibility(viewId, View.GONE)
                    } else {
                        val prefix = if (item.done) "☑  " else "☐  "
                        views.setTextViewText(viewId, prefix + item.text)
                        views.setTextColor(
                            viewId,
                            if (item.done) 0xFF8A7F73.toInt() else 0xFF2B221A.toInt(),
                        )
                        views.setViewVisibility(viewId, View.VISIBLE)

                        val toggleIntent = Intent(context, ChecklistWidgetProvider::class.java).apply {
                            action = ACTION_TOGGLE_ITEM
                            putExtra(EXTRA_NOTE_ID, note.id)
                            putExtra(EXTRA_ITEM_ID, item.id)
                        }
                        val togglePi = PendingIntent.getBroadcast(
                            context,
                            widgetId * 100 + idx,
                            toggleIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        )
                        views.setOnClickPendingIntent(viewId, togglePi)
                    }
                }
            }
            return views
        }

        fun requestRefresh(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, ChecklistWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, ChecklistWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }
    }
}
