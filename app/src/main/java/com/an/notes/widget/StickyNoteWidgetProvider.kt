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
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.reminder.ReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Widget "giấy nhớ" ghim 1 ghi chú cụ thể ra màn hình chính.
 * Tuyệt đối không hiển thị nội dung nếu ghi chú đang khoá (AES-256-GCM).
 */
class StickyNoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? NotesApp
                val repo = app?.container?.repository
                appWidgetIds.forEach { widgetId ->
                    val noteId = getNoteId(context, widgetId)
                    val note = if (noteId > 0L) {
                        runCatching { repo?.getNote(noteId)?.note }.getOrNull()
                    } else {
                        null
                    }
                    appWidgetManager.updateAppWidget(widgetId, buildViews(context, widgetId, note))
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        appWidgetIds.forEach { prefs.remove(keyFor(it)) }
        prefs.apply()
    }

    companion object {
        private const val PREFS_NAME = "vnotes_sticky_widgets"

        private fun keyFor(widgetId: Int): String = "note_id_$widgetId"

        fun saveNoteId(context: Context, widgetId: Int, noteId: Long) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(keyFor(widgetId), noteId)
                .apply()
        }

        fun getNoteId(context: Context, widgetId: Int): Long =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getLong(keyFor(widgetId), 0L)

        fun buildViews(context: Context, widgetId: Int, note: NoteEntity?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_sticky_note)

            if (note == null || note.trashed) {
                views.setTextViewText(R.id.sticky_title, context.getString(R.string.app_name))
                views.setTextViewText(R.id.sticky_body, context.getString(R.string.sticky_widget_empty))
                views.setInt(R.id.sticky_root, "setBackgroundColor", STICKY_BG_DEFAULT)
                val openApp = PendingIntent.getActivity(
                    context,
                    widgetId * 10 + 1,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.sticky_root, openApp)
                return views
            }

            val title = buildString {
                if (note.sticker.isNotBlank()) append(note.sticker).append(' ')
                if (note.locked) append("🔒 ")
                append(note.title.ifBlank { context.getString(com.an.notes.core.ui.R.string.note_untitled) })
            }
            val bodyPreview = when {
                note.locked -> context.getString(com.an.notes.core.ui.R.string.note_locked_preview)
                note.isChecklist -> {
                    val items = AppJson.decodeChecklist(note.checklist)
                    items.take(5).joinToString("\n") { (if (it.done) "☑ " else "☐ ") + it.text }
                }
                else -> RichDocumentCodec.decode(note.body).text.take(260)
            }.ifBlank { context.getString(R.string.sticky_widget_empty) }

            views.setTextViewText(R.id.sticky_title, title)
            views.setTextViewText(R.id.sticky_body, bodyPreview)
            views.setInt(R.id.sticky_root, "setBackgroundColor", stickyBgColor(note.color))

            val openNote = PendingIntent.getActivity(
                context,
                widgetId * 10 + 2,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(ReminderWorker.EXTRA_NOTE_ID, note.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.sticky_root, openNote)
            return views
        }

        private const val STICKY_BG_DEFAULT = 0xFFFFF3C4.toInt()

        private fun stickyBgColor(colorIndex: Int): Int = when (colorIndex) {
            1 -> 0xFFFFCDD2.toInt()
            2 -> 0xFFFFE0B2.toInt()
            3 -> 0xFFFFF59D.toInt()
            4 -> 0xFFC8E6C9.toInt()
            5 -> 0xFFB2DFDB.toInt()
            6 -> 0xFFBBDEFB.toInt()
            7 -> 0xFFD1C4E9.toInt()
            8 -> 0xFFF8BBD0.toInt()
            9 -> 0xFFD7CCC8.toInt()
            10 -> 0xFFCFD8DC.toInt()
            11 -> 0xFFE6EE9C.toInt()
            else -> STICKY_BG_DEFAULT
        }

        fun requestRefresh(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, StickyNoteWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    val intent = Intent(context, StickyNoteWidgetProvider::class.java).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }
    }
}
