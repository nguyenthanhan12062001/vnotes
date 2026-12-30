package com.an.notes.di

import android.content.Context
import com.an.notes.core.data.db.NotesDatabase
import com.an.notes.core.data.reminder.ReminderScheduler
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.security.CryptoManager
import com.an.notes.core.data.settings.SettingsStore
import com.an.notes.reminder.ReminderWorker

/**
 * Dependency container thủ công (không dùng DI framework) để giảm bề mặt phụ
 * thuộc và tránh reflection lúc khởi động.
 *
 * Notification channel và notification dùng resource của app nên phần đó nằm ở
 * module app: container chỉ truyền class của Worker cho ReminderScheduler, giữ
 * chiều phụ thuộc một chiều feature -> core.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val database: NotesDatabase = NotesDatabase.getInstance(appContext)

    val crypto: CryptoManager = CryptoManager()
    val settings: SettingsStore = SettingsStore(appContext)
    val reminders: ReminderScheduler = ReminderScheduler(appContext, ReminderWorker::class.java)
    val repository: NotesRepository = NotesRepository(database, database.noteDao(), database.tagDao())
}
