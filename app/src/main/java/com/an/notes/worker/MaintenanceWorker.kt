package com.an.notes.worker

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.an.notes.NotesApp
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.data.media.AttachmentStorage
import com.an.notes.core.data.transfer.Transfer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Tác vụ nền offline hằng ngày (WorkManager):
 * 1. Tự động dọn các ghi chú trong Thùng rác quá hạn (mặc định 30 ngày) kèm file đính kèm trên ổ đĩa.
 * 2. Tự động sao lưu cục bộ `.vnotes` vào thư mục SAF nếu người dùng đã chọn.
 */
class MaintenanceWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NotesApp ?: return Result.success()
        val repo = app.container.repository
        val settings = app.container.settings

        // 1. Dọn thùng rác quá hạn
        val purgeDays = settings.trashAutoPurgeDays.value
        if (purgeDays > 0) {
            runCatching {
                val (_, paths) = repo.purgeExpiredTrash(purgeDays)
                if (paths.isNotEmpty()) {
                    AttachmentStorage.deleteFiles(applicationContext, paths)
                }
            }
        }

        // 2. Tự động sao lưu cục bộ qua SAF nếu có thư mục đã lưu quyền
        val treeUriRaw = settings.autoBackupTreeUri.value
        if (treeUriRaw.isNotBlank()) {
            runCatching {
                val treeUri = Uri.parse(treeUriRaw)
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val stamp = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())
                val fileName = "vnotes-auto-$stamp.vnotes"
                val fileUri = DocumentsContract.createDocument(
                    applicationContext.contentResolver,
                    parentUri,
                    "application/zip",
                    fileName,
                )
                if (fileUri != null) {
                    val rows = repo.exportSnapshot()
                    val notebooks = repo.notebookCoversSnapshot()
                    val templates = repo.templatesSnapshot()
                    val export = Transfer.buildExport(
                        rows = rows,
                        notebooks = notebooks,
                        templates = templates,
                        includeAttachments = true,
                        payloadVersion = ExportPayload.ZIP_PAYLOAD_VERSION,
                    )
                    applicationContext.contentResolver.openOutputStream(fileUri, "wt")?.use { out ->
                        if (Transfer.writeZipBackup(out, export, AttachmentStorage.dir(applicationContext))) {
                            settings.setAutoBackupLastAt(System.currentTimeMillis())
                        }
                    }
                }
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "vnotes_daily_maintenance"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MaintenanceWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(1, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
