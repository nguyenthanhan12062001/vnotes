package com.an.notes.core.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/**
 * Lên lịch nhắc hẹn bằng WorkManager.
 *
 * [workerClass] do module app truyền vào để module data không phải phụ thuộc
 * ngược lên app (worker cần mở MainActivity và cần resource của app).
 */
class ReminderScheduler(
    context: Context,
    private val workerClass: Class<out ListenableWorker>,
) {

    private val appContext = context.applicationContext

    private val workManager: WorkManager get() = WorkManager.getInstance(appContext)

    fun schedule(noteId: Long, title: String, triggerAtMillis: Long) {
        if (noteId <= 0L) return
        val delay = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequest.Builder(workerClass)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    KEY_NOTE_ID to noteId,
                    KEY_TITLE to title.take(80),
                )
            )
            .addTag(TAG)
            .build()

        workManager.enqueueUniqueWork(workName(noteId), ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(noteId: Long) {
        if (noteId <= 0L) return
        workManager.cancelUniqueWork(workName(noteId))
    }

    private fun workName(noteId: Long): String = "reminder-note-$noteId"

    companion object {
        const val KEY_NOTE_ID = "note_id"
        const val KEY_TITLE = "note_title"
        private const val TAG = "note-reminder"
    }
}
