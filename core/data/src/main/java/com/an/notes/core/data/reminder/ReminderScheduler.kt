package com.an.notes.core.data.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.an.notes.core.common.settings.RepeatMode
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Lên lịch nhắc hẹn bằng WorkManager (hỗ trợ lặp lại: Hằng ngày / Hằng tuần / Hằng tháng).
 */
class ReminderScheduler(
    context: Context,
    private val workerClass: Class<out ListenableWorker>,
) {

    private val appContext = context.applicationContext

    private val workManager: WorkManager get() = WorkManager.getInstance(appContext)

    fun schedule(
        noteId: Long,
        title: String,
        triggerAtMillis: Long,
        repeatMode: RepeatMode = RepeatMode.NONE,
    ) {
        if (noteId <= 0L) return
        val delay = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequest.Builder(workerClass)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    KEY_NOTE_ID to noteId,
                    KEY_TITLE to title.take(80),
                    KEY_REPEAT to repeatMode.name,
                    KEY_TRIGGER_AT to triggerAtMillis,
                ),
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
        const val KEY_REPEAT = "note_repeat"
        const val KEY_TRIGGER_AT = "note_trigger_at"
        private const val TAG = "note-reminder"

        /** Tính mốc thời gian nhắc tiếp theo dựa trên chu kỳ lặp, tránh trôi giờ khi bị trễ Doze. */
        fun nextTriggerMillis(
            fromMillis: Long,
            repeatMode: RepeatMode,
            nowMillis: Long = fromMillis,
        ): Long? {
            if (repeatMode == RepeatMode.NONE) return null
            val cal = Calendar.getInstance().apply { timeInMillis = fromMillis }
            var guard = 0
            do {
                when (repeatMode) {
                    RepeatMode.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
                    RepeatMode.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                    RepeatMode.MONTHLY -> cal.add(Calendar.MONTH, 1)
                    RepeatMode.NONE -> return null
                }
                guard++
            } while (cal.timeInMillis <= nowMillis && guard < 1000)
            return cal.timeInMillis
        }
    }
}
