package com.an.notes.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.an.notes.NotesApp
import com.an.notes.core.common.settings.RepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Xử lý nút thao tác nhanh ngay trên thông báo nhắc hẹn (Báo lại +15 phút / +1 giờ / Đánh dấu xong). */
class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getLongExtra(ReminderWorker.EXTRA_NOTE_ID, -1L)
        if (noteId <= 0L) return
        val title = intent.getStringExtra(ReminderWorker.EXTRA_NOTE_TITLE).orEmpty()
        NotificationManagerCompat.from(context).cancel(noteId.toInt())
        val app = context.applicationContext as? NotesApp ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_SNOOZE_15M -> {
                        val nextAt = System.currentTimeMillis() + 15L * 60L * 1000L
                        app.container.repository.setReminderAt(noteId, nextAt)
                        app.container.reminders.schedule(noteId, title, nextAt, RepeatMode.NONE)
                    }
                    ACTION_SNOOZE_1H -> {
                        val nextAt = System.currentTimeMillis() + 60L * 60L * 1000L
                        app.container.repository.setReminderAt(noteId, nextAt)
                        app.container.reminders.schedule(noteId, title, nextAt, RepeatMode.NONE)
                    }
                    ACTION_DONE -> {
                        app.container.reminders.cancel(noteId)
                        app.container.repository.setReminderAt(noteId, null)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SNOOZE_15M = "com.an.notes.reminder.ACTION_SNOOZE_15M"
        const val ACTION_SNOOZE_1H = "com.an.notes.reminder.ACTION_SNOOZE_1H"
        const val ACTION_DONE = "com.an.notes.reminder.ACTION_DONE"
    }
}
