package com.an.notes

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.an.notes.core.ui.locale.AppLocale
import com.an.notes.di.AppContainer
import com.an.notes.quick.AppShortcutsHelper
import com.an.notes.worker.MaintenanceWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotesApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Đẩy các tác vụ khởi tạo phụ khỏi Main Thread để giảm thời gian cold start.
        appScope.launch {
            syncNotificationChannel()
            AppShortcutsHelper.sync(this@NotesApp, container.settings.language.value)
            MaintenanceWorker.schedule(this@NotesApp)
        }
    }

    /**
     * Tạo/cập nhật notification channel theo ngôn ngữ đang chọn.
     * Gọi lại mỗi khi ngôn ngữ đổi: createNotificationChannel với cùng id sẽ
     * cập nhật tên và mô tả channel đang có.
     */
    fun syncNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val language = container.settings.language.value
        val channel = NotificationChannel(
            CHANNEL_ID,
            AppLocale.string(this, language, R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = AppLocale.string(this@NotesApp, language, R.string.reminder_channel_description)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "note_reminders"
    }
}
