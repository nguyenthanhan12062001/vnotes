package com.an.notes.reminder

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.an.notes.MainActivity
import com.an.notes.NotesApp
import com.an.notes.R
import com.an.notes.core.data.reminder.ReminderScheduler
import com.an.notes.core.ui.locale.AppLocale

/**
 * Worker gửi thông báo nhắc hẹn.
 *
 * Bảo mật:
 *  - Nội dung thông báo lấy từ resource theo ngôn ngữ app, không bao giờ chứa
 *    nội dung ghi chú (chỉ tiêu đề đã cắt ngắn 80 ký tự).
 *  - PendingIntent dùng FLAG_IMMUTABLE, chỉ mang theo note id.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : Worker(appContext, params) {

    override fun doWork(): Result {
        val noteId = inputData.getLong(ReminderScheduler.KEY_NOTE_ID, -1L)
        if (noteId <= 0L) return Result.failure()

        val title = inputData.getString(ReminderScheduler.KEY_TITLE)
            ?.take(MAX_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: localized(R.string.reminder_default_title)

        val app = applicationContext as? NotesApp
        val noteRow = if (app != null) {
            kotlinx.coroutines.runBlocking {
                runCatching { app.container.repository.getNote(noteId)?.note }.getOrNull()
            }
        } else {
            null
        }
        // Không gửi thông báo rác nếu ghi chú đã bị xoá hoặc chuyển vào thùng rác.
        if (app != null && (noteRow == null || noteRow.trashed)) {
            return Result.success()
        }

        if (!hasNotificationPermission()) return Result.success()

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTE_ID, noteId)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            noteId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snooze15mIntent = Intent(applicationContext, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_SNOOZE_15M
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_NOTE_TITLE, title)
        }
        val snooze15mPi = PendingIntent.getBroadcast(
            applicationContext,
            noteId.toInt() * 10 + 3,
            snooze15mIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(applicationContext, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_SNOOZE_1H
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_NOTE_TITLE, title)
        }
        val snoozePi = PendingIntent.getBroadcast(
            applicationContext,
            noteId.toInt() * 10 + 1,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val doneIntent = Intent(applicationContext, ReminderActionReceiver::class.java).apply {
            action = ReminderActionReceiver.ACTION_DONE
            putExtra(EXTRA_NOTE_ID, noteId)
        }
        val donePi = PendingIntent.getBroadcast(
            applicationContext,
            noteId.toInt() * 10 + 2,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, NotesApp.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(localized(R.string.reminder_notification_text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(0, localized(R.string.reminder_action_snooze_15m), snooze15mPi)
            .addAction(0, localized(R.string.reminder_action_snooze), snoozePi)
            .addAction(0, localized(R.string.reminder_action_done), donePi)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(noteId.toInt(), notification)

        // Tự động lên lịch lại từ mốc trigger gốc (tránh trôi giờ khi bị trễ Doze).
        val repeatRaw = inputData.getString(ReminderScheduler.KEY_REPEAT)
        val repeatMode = com.an.notes.core.common.settings.RepeatMode.fromName(repeatRaw)
        val scheduledBase = inputData.getLong(ReminderScheduler.KEY_TRIGGER_AT, System.currentTimeMillis())
        val nextAt = ReminderScheduler.nextTriggerMillis(scheduledBase, repeatMode, System.currentTimeMillis())
        if (nextAt != null) {
            app?.container?.reminders?.schedule(noteId, title, nextAt, repeatMode)
            if (app != null) {
                kotlinx.coroutines.runBlocking {
                    runCatching { app.container.repository.setReminderAt(noteId, nextAt) }
                }
            }
        } else if (app != null) {
            kotlinx.coroutines.runBlocking {
                runCatching { app.container.repository.setReminderAt(noteId, null) }
            }
        }
        return Result.success()
    }

    /** Chuỗi theo ngôn ngữ người dùng chọn trong app (không theo ngôn ngữ hệ thống). */
    private fun localized(id: Int): String {
        val app = applicationContext as? NotesApp
            ?: return applicationContext.getString(id)
        val language = app.container.settings.language.value
        return AppLocale.string(applicationContext, language, id)
    }

    private fun hasNotificationPermission(): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        val enabled = NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return granted && enabled && manager.areNotificationsEnabled()
    }

    companion object {
        const val EXTRA_NOTE_ID = "com.an.notes.extra.NOTE_ID"
        const val EXTRA_NOTE_TITLE = "com.an.notes.extra.NOTE_TITLE"
        private const val MAX_TITLE = 80
    }
}
