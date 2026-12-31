package com.an.notes.feature.settings

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.an.notes.core.common.crypto.PasswordCrypto
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ExportBackupNote
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.CardCornerStyle
import com.an.notes.core.common.settings.CardDensity
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.PaperPattern
import com.an.notes.core.common.settings.ThemeMode
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.db.NoteTemplateEntity
import com.an.notes.core.data.db.NotebookEntity
import com.an.notes.core.data.media.AttachmentStorage
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.settings.SettingsStore
import com.an.notes.core.data.transfer.ImportConflictMode
import com.an.notes.core.data.transfer.ImportError
import com.an.notes.core.data.transfer.Transfer
import com.an.notes.core.ui.text.UiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

data class PendingBackupPreview(
    val uri: Uri,
    val isZip: Boolean,
    val summary: Transfer.BackupPreviewSummary,
)

class SettingsViewModel(
    private val repository: NotesRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    var message by mutableStateOf<UiText?>(null)
        private set

    var busy by mutableStateOf(false)
        private set

    var pendingBackupPreview by mutableStateOf<PendingBackupPreview?>(null)
        private set

    private val _insights = MutableStateFlow(InsightsSnapshot())
    val insights: StateFlow<InsightsSnapshot> = _insights.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = settingsStore.themeMode
    val dynamicColor: StateFlow<Boolean> = settingsStore.dynamicColor
    val language: StateFlow<AppLanguage> = settingsStore.language
    val defaultFont: StateFlow<NoteFont> = settingsStore.defaultFont
    val appStyle: StateFlow<AppStyle> = settingsStore.appStyle
    val paperPattern: StateFlow<PaperPattern> = settingsStore.paperPattern
    val appLockEnabled: StateFlow<Boolean> = settingsStore.appLockEnabled
    val pageFlipSound: StateFlow<Boolean> = settingsStore.pageFlipSound
    val bottomDockStyle: StateFlow<BottomDockStyle> = settingsStore.bottomDockStyle
    val accentTheme: StateFlow<AccentTheme> = settingsStore.accentTheme
    val trashAutoPurgeDays: StateFlow<Int> = settingsStore.trashAutoPurgeDays
    val autoBackupTreeUri: StateFlow<String> = settingsStore.autoBackupTreeUri
    val autoBackupLastAt: StateFlow<Long> = settingsStore.autoBackupLastAt
    val hasAppPin: StateFlow<Boolean> = settingsStore.hasAppPin
    val cardDensity: StateFlow<CardDensity> = settingsStore.cardDensity
    val cardCornerStyle: StateFlow<CardCornerStyle> = settingsStore.cardCornerStyle
    val showDashboard: StateFlow<Boolean> = settingsStore.showDashboard

    fun setThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)

    fun setDynamicColor(enabled: Boolean) = settingsStore.setDynamicColor(enabled)

    fun setLanguage(language: AppLanguage) = settingsStore.setLanguage(language)

    fun setDefaultFont(font: NoteFont) = settingsStore.setDefaultFont(font)

    fun setAppStyle(style: AppStyle) = settingsStore.setAppStyle(style)

    fun setPaperPattern(pattern: PaperPattern) = settingsStore.setPaperPattern(pattern)

    fun setAppLockEnabled(enabled: Boolean) = settingsStore.setAppLockEnabled(enabled)

    fun setPageFlipSound(enabled: Boolean) = settingsStore.setPageFlipSound(enabled)

    fun setBottomDockStyle(style: BottomDockStyle) = settingsStore.setBottomDockStyle(style)

    fun setTrashAutoPurgeDays(days: Int) = settingsStore.setTrashAutoPurgeDays(days)

    fun setAutoBackupTreeUri(uriString: String) = settingsStore.setAutoBackupTreeUri(uriString)

    fun setCardDensity(density: CardDensity) = settingsStore.setCardDensity(density)

    fun setCardCornerStyle(style: CardCornerStyle) = settingsStore.setCardCornerStyle(style)

    fun setShowDashboard(show: Boolean) = settingsStore.setShowDashboard(show)

    fun setAppPin(pin: String): Boolean {
        val ok = settingsStore.setAppPin(pin)
        if (ok) message = UiText.res(R.string.settings_app_pin_saved)
        return ok
    }

    fun clearAppPin() {
        settingsStore.clearAppPin()
        message = UiText.res(R.string.settings_app_pin_removed)
    }

    fun setAccentTheme(accent: AccentTheme) {
        if (accent != AccentTheme.DEFAULT) {
            settingsStore.setDynamicColor(false)
        }
        settingsStore.setAccentTheme(accent)
    }

    fun clearMessage() {
        message = null
    }

    private fun finishBusyWithMessage(nextMessage: UiText) {
        Snapshot.withMutableSnapshot {
            message = nextMessage
            busy = false
        }
    }

    /** Tính toán thống kê viết lách & kiểm tra dung lượng tệp đính kèm dư thừa (100% offline). */
    fun refreshInsights(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val snap = withContext(Dispatchers.IO) {
                val agg = runCatching { repository.insightsAggregate() }
                    .getOrDefault(com.an.notes.core.data.db.NoteInsightsAggregate())
                val timestamps = runCatching { repository.activeNoteTimestamps() }.getOrDefault(emptyList())
                val referenced = runCatching { repository.allReferencedAttachmentPaths() }.getOrDefault(emptySet())
                val totalBytes = AttachmentStorage.totalSizeBytes(appContext)
                val orphans = AttachmentStorage.findOrphanFiles(appContext, referenced)
                val orphanBytes = orphans.sumOf { it.length() }

                val zone = ZoneId.systemDefault()
                val activeDays = HashSet<LocalDate>(timestamps.size)
                for (ts in timestamps) {
                    activeDays.add(Instant.ofEpochMilli(ts.updatedAt).atZone(zone).toLocalDate())
                }
                val streak = computeStreakDays(activeDays, LocalDate.now(zone))
                InsightsSnapshot(
                    totalNotes = agg.totalNotes,
                    totalWords = agg.totalWords,
                    checklistDone = agg.checklistDone,
                    checklistTotal = agg.checklistTotal,
                    writingStreakDays = streak,
                    attachmentSizeBytes = totalBytes,
                    orphanCount = orphans.size,
                    orphanSizeBytes = orphanBytes,
                )
            }
            _insights.value = snap
        }
    }

    fun cleanOrphanFiles(context: Context) {
        if (busy) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            busy = true
            val freed = withContext(Dispatchers.IO) {
                val referenced = runCatching { repository.allReferencedAttachmentPaths() }.getOrDefault(emptySet())
                AttachmentStorage.deleteOrphanFiles(appContext, referenced)
            }
            finishBusyWithMessage(UiText.res(R.string.settings_storage_cleaned_msg, formatBytes(freed)))
            refreshInsights(appContext)
        }
    }

    /** Xuất toàn bộ ghi chú ra file JSON (giữ tương thích ngược v1). */
    fun export(context: Context, uri: Uri, phrase: String? = null) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            val chars = phrase?.toCharArray() ?: CharArray(0)
            val encrypted = chars.isNotEmpty()
            val result = runCatching {
                val rows = repository.exportSnapshot()
                val export = Transfer.buildExport(rows)
                val payload = if (encrypted) {
                    withContext(Dispatchers.Default) { Transfer.sealExport(export.json, chars) }
                        ?: error("seal failed")
                } else {
                    export.json
                }
                val appContext = context.applicationContext
                withContext(Dispatchers.IO) {
                    val stream = appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: error("open failed")
                    stream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                }
                export
            }
            PasswordCrypto.wipe(chars)
            finishBusyWithMessage(
                result.fold(
                    onSuccess = { export -> exportSuccessMessage(encrypted, export.exported, export.skippedLocked) },
                    onFailure = { UiText.res(R.string.settings_export_failed) },
                ),
            )
        }
    }

    /** Xuất gói sao lưu đầy đủ `.vnotes` (ZIP) gồm ảnh/bản vẽ/ghi âm/bìa sổ/mẫu. */
    fun exportZip(context: Context, uri: Uri, phrase: String? = null) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            val chars = phrase?.toCharArray() ?: CharArray(0)
            val encrypted = chars.isNotEmpty()
            val appContext = context.applicationContext
            val result = runCatching {
                val rows = repository.exportSnapshot()
                val notebooks = repository.notebookCoversSnapshot()
                val templates = repository.templatesSnapshot()
                val export = Transfer.buildExport(
                    rows = rows,
                    notebooks = notebooks,
                    templates = templates,
                    includeAttachments = true,
                    payloadVersion = ExportPayload.ZIP_PAYLOAD_VERSION,
                )
                val ok = withContext(Dispatchers.IO) {
                    val stream = appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: error("open failed")
                    stream.use {
                        Transfer.writeZipBackup(
                            output = it,
                            exportResult = export,
                            attachmentDir = AttachmentStorage.dir(appContext),
                            phrase = chars.takeIf { c -> c.isNotEmpty() },
                        )
                    }
                }
                if (!ok) error("zip export failed")
                export
            }
            PasswordCrypto.wipe(chars)
            finishBusyWithMessage(
                result.fold(
                    onSuccess = { export -> exportSuccessMessage(encrypted, export.exported, export.skippedLocked) },
                    onFailure = { UiText.res(R.string.settings_export_failed) },
                ),
            )
        }
    }

    /** Chạy ngay một bản tự sao lưu `.vnotes` vào thư mục SAF đã chọn. */
    fun runAutoBackupNow(context: Context) {
        val treeUriStr = settingsStore.autoBackupTreeUri.value
        if (treeUriStr.isBlank() || busy) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            busy = true
            val result = runCatching {
                val rows = repository.exportSnapshot()
                val notebooks = repository.notebookCoversSnapshot()
                val templates = repository.templatesSnapshot()
                val export = Transfer.buildExport(
                    rows = rows,
                    notebooks = notebooks,
                    templates = templates,
                    includeAttachments = true,
                    payloadVersion = ExportPayload.ZIP_PAYLOAD_VERSION,
                )
                val ok = withContext(Dispatchers.IO) {
                    val treeUri = Uri.parse(treeUriStr)
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(
                        treeUri,
                        DocumentsContract.getTreeDocumentId(treeUri),
                    )
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                    val created = DocumentsContract.createDocument(
                        appContext.contentResolver,
                        docUri,
                        "application/zip",
                        "vnotes-auto-$stamp.vnotes",
                    ) ?: return@withContext false
                    appContext.contentResolver.openOutputStream(created)?.use { out ->
                        Transfer.writeZipBackup(
                            output = out,
                            exportResult = export,
                            attachmentDir = AttachmentStorage.dir(appContext),
                            phrase = null,
                        )
                    } ?: false
                }
                if (!ok) error("auto backup failed")
                settingsStore.setAutoBackupLastAt(System.currentTimeMillis())
                export.exported
            }
            finishBusyWithMessage(
                result.fold(
                    onSuccess = { count -> UiText.res(R.string.settings_auto_backup_success, count) },
                    onFailure = { UiText.res(R.string.settings_auto_backup_failed) },
                ),
            )
        }
    }

    /** Nhập ghi chú từ file JSON (tương thích ngược). */
    fun import(
        context: Context,
        uri: Uri,
        phrase: String? = null,
        conflictMode: ImportConflictMode = ImportConflictMode.KEEP_BOTH,
    ) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            val chars = phrase?.toCharArray() ?: CharArray(0)
            val phraseOrNull = chars.takeIf { it.isNotEmpty() }
            val result = runCatching {
                val appContext = context.applicationContext
                val bytes = withContext(Dispatchers.IO) {
                    val stream = appContext.contentResolver.openInputStream(uri)
                        ?: error("open failed")
                    stream.use { Transfer.readBounded(it, ExportPayload.MAX_IMPORT_BYTES) }
                }
                if (bytes == null) {
                    Plan.ImportFailed(ImportError.TOO_LARGE)
                } else {
                    val raw = String(bytes, Charsets.UTF_8)
                    val plan = withContext(Dispatchers.Default) {
                        Transfer.parseImport(raw, phraseOrNull)
                    }
                    when (plan) {
                        is Transfer.ImportPlan.Failure -> Plan.ImportFailed(plan.error)
                        is Transfer.ImportPlan.Success -> {
                            val summary = importNotesAndExtras(
                                appContext = appContext,
                                notes = plan.notes,
                                notebooks = emptyList(),
                                templates = emptyList(),
                                attachmentFiles = emptyMap(),
                                conflictMode = conflictMode,
                            )
                            Plan.Imported(summary)
                        }
                    }
                }
            }
            val appContext = context.applicationContext
            PasswordCrypto.wipe(chars)
            finishBusyWithMessage(formatImportMessage(result, conflictMode))
            if (result.getOrNull() is Plan.Imported) {
                refreshInsights(appContext)
            }
        }
    }

    fun dismissBackupPreview() {
        pendingBackupPreview = null
    }

    /** Đọc tóm tắt file sao lưu (.vnotes ZIP hoặc JSON) trước khi ghi vào DB. */
    fun inspectBackup(
        context: Context,
        uri: Uri,
        isZip: Boolean,
        phrase: String? = null,
    ) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            val chars = phrase?.toCharArray() ?: CharArray(0)
            val phraseOrNull = chars.takeIf { it.isNotEmpty() }
            val appContext = context.applicationContext
            val previewResult = runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    val stream = appContext.contentResolver.openInputStream(uri)
                        ?: error("open failed")
                    stream.use {
                        Transfer.readBounded(
                            it,
                            if (isZip) ExportPayload.MAX_ZIP_IMPORT_BYTES else ExportPayload.MAX_IMPORT_BYTES,
                        )
                    }
                }
                if (bytes == null) {
                    Transfer.BackupPreviewPlan.Failure(ImportError.TOO_LARGE)
                } else {
                    withContext(Dispatchers.Default) {
                        Transfer.inspectBackupPreview(bytes, phraseOrNull)
                    }
                }
            }
            PasswordCrypto.wipe(chars)
            Snapshot.withMutableSnapshot {
                busy = false
                previewResult.fold(
                    onSuccess = { plan ->
                        when (plan) {
                            is Transfer.BackupPreviewPlan.Success -> {
                                pendingBackupPreview = PendingBackupPreview(
                                    uri = uri,
                                    isZip = isZip,
                                    summary = plan.summary,
                                )
                            }
                            is Transfer.BackupPreviewPlan.Failure -> {
                                message = UiText.res(plan.error.messageRes())
                            }
                        }
                    },
                    onFailure = {
                        message = UiText.res(R.string.settings_import_failed)
                    },
                )
            }
        }
    }

    /** Khôi phục từ gói ZIP `.vnotes` hoặc file JSON (hỗ trợ cả bản mã hoá). */
    fun importBackup(
        context: Context,
        uri: Uri,
        phrase: String? = null,
        conflictMode: ImportConflictMode = ImportConflictMode.KEEP_BOTH,
    ) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            val chars = phrase?.toCharArray() ?: CharArray(0)
            val phraseOrNull = chars.takeIf { it.isNotEmpty() }
            val appContext = context.applicationContext
            val result = runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    val stream = appContext.contentResolver.openInputStream(uri)
                        ?: error("open failed")
                    stream.use { Transfer.readBounded(it, ExportPayload.MAX_ZIP_IMPORT_BYTES) }
                }
                if (bytes == null) {
                    Plan.ImportFailed(ImportError.TOO_LARGE)
                } else {
                    val plan = withContext(Dispatchers.Default) {
                        Transfer.parseBackupBytes(bytes, phraseOrNull)
                    }
                    when (plan) {
                        is Transfer.ZipImportPlan.Failure -> Plan.ImportFailed(plan.error)
                        is Transfer.ZipImportPlan.Success -> {
                            val summary = importNotesAndExtras(
                                appContext = appContext,
                                notes = plan.bundle.notes,
                                notebooks = plan.bundle.notebooks,
                                templates = plan.bundle.templates,
                                attachmentFiles = plan.bundle.attachmentFiles,
                                conflictMode = conflictMode,
                            )
                            Plan.Imported(summary)
                        }
                    }
                }
            }
            PasswordCrypto.wipe(chars)
            finishBusyWithMessage(formatImportMessage(result, conflictMode))
            if (result.getOrNull() is Plan.Imported) {
                refreshInsights(appContext)
            }
        }
    }

    private fun exportSuccessMessage(encrypted: Boolean, exported: Int, skippedLocked: Int): UiText = when {
        encrypted && skippedLocked > 0 -> UiText.res(
            R.string.settings_export_success_encrypted_skipped,
            exported,
            skippedLocked,
        )
        encrypted -> UiText.res(
            R.string.settings_export_success_encrypted,
            exported,
        )
        skippedLocked > 0 -> UiText.res(
            R.string.settings_export_success_skipped,
            exported,
            skippedLocked,
        )
        else -> UiText.res(R.string.settings_export_success, exported)
    }

    private fun formatImportMessage(result: Result<Plan>, conflictMode: ImportConflictMode): UiText =
        result.fold(
            onSuccess = { plan ->
                when (plan) {
                    is Plan.Imported -> {
                        if (conflictMode == ImportConflictMode.KEEP_BOTH ||
                            (plan.summary.skipped == 0 && plan.summary.updated == 0)
                        ) {
                            UiText.res(R.string.settings_import_success, plan.summary.inserted)
                        } else {
                            UiText.res(
                                R.string.settings_import_summary_full,
                                plan.summary.inserted,
                                plan.summary.skipped,
                                plan.summary.updated,
                            )
                        }
                    }
                    is Plan.ImportFailed -> UiText.res(plan.error.messageRes())
                }
            },
            onFailure = { UiText.res(R.string.settings_import_failed) },
        )

    private suspend fun importNotesAndExtras(
        appContext: Context,
        notes: List<ExportBackupNote>,
        notebooks: List<com.an.notes.core.common.model.ExportNotebookCover>,
        templates: List<com.an.notes.core.common.model.ExportTemplate>,
        attachmentFiles: Map<String, ByteArray>,
        conflictMode: ImportConflictMode,
    ): ImportSummary {
        val restoredPaths = HashMap<String, String>()
        if (attachmentFiles.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                attachmentFiles.forEach { (name, bytes) ->
                    val written = AttachmentStorage.writeImportedAttachment(appContext, name, bytes)
                    if (written != null) {
                        restoredPaths[name] = written.absolutePath
                    }
                }
            }
        }

        val existingByKey = if (conflictMode != ImportConflictMode.KEEP_BOTH) {
            repository.allActiveAndArchivedNotes()
                .filter { !it.locked }
                .associateBy { noteMatchKey(it.title, it.createdAt) }
        } else {
            emptyMap()
        }

        val now = System.currentTimeMillis()
        var inserted = 0
        var skipped = 0
        var updated = 0

        for (note in notes) {
            val mappedAttachments = note.attachments.mapNotNull { att ->
                val name = File(att.path).name
                val newPath = restoredPaths[name] ?: return@mapNotNull null
                att.copy(path = newPath)
            }
            val safeUpdatedAt = if (note.updatedAt > 0L) note.updatedAt else now
            val existing = existingByKey[noteMatchKey(note.title, note.createdAt)]

            val entityBase = NoteEntity(
                id = if (conflictMode == ImportConflictMode.UPDATE_NEWER && existing != null) existing.id else 0L,
                title = note.title,
                body = note.body,
                type = note.type,
                checklist = AppJson.encodeChecklist(note.checklist),
                tablesJson = AppJson.encodeTables(note.tables),
                attachmentsJson = AppJson.encodeAttachments(mappedAttachments),
                color = note.color,
                fontKey = note.fontKey,
                notebook = note.notebook,
                bookmarkColor = note.bookmarkColor.coerceIn(0, 6),
                washiTape = note.washiTape.coerceIn(0, 6),
                sticker = note.sticker.take(8),
                reminderRepeat = note.reminderRepeat,
                pinned = note.pinned,
                favorite = note.favorite,
                archived = note.archived,
                trashed = false,
                trashedAt = null,
                locked = false,
                reminderAt = null,
                createdAt = note.createdAt,
                updatedAt = safeUpdatedAt,
            )

            when {
                conflictMode == ImportConflictMode.SKIP_DUPLICATES && existing != null -> {
                    skipped++
                }
                conflictMode == ImportConflictMode.UPDATE_NEWER && existing != null -> {
                    if (safeUpdatedAt > existing.updatedAt) {
                        repository.saveNote(entityBase, note.tags)
                        updated++
                    } else {
                        skipped++
                    }
                }
                else -> {
                    repository.insertImported(entityBase, note.tags)
                    inserted++
                }
            }
        }

        for (nb in notebooks) {
            repository.saveNotebookCover(
                NotebookEntity(
                    name = nb.name,
                    coverColor = nb.coverColor,
                    coverStyle = nb.coverStyle,
                    spineLabel = nb.spineLabel,
                ),
            )
        }
        for (tpl in templates) {
            repository.saveTemplate(
                NoteTemplateEntity(
                    name = tpl.name,
                    title = tpl.title,
                    body = tpl.body,
                    type = tpl.type,
                    checklist = AppJson.encodeChecklist(tpl.checklist),
                    tablesJson = AppJson.encodeTables(tpl.tables),
                    color = tpl.color,
                    fontKey = tpl.fontKey,
                    createdAt = if (tpl.createdAt > 0L) tpl.createdAt else now,
                ),
            )
        }

        return ImportSummary(inserted = inserted, skipped = skipped, updated = updated)
    }

    private fun noteMatchKey(title: String, createdAt: Long): String =
        "${title.trim().lowercase(Locale.ROOT)}|$createdAt"

    private fun computeStreakDays(days: Set<LocalDate>, today: LocalDate): Int {
        if (days.isEmpty()) return 0
        var cursor = if (today in days) today else today.minusDays(1)
        var streak = 0
        while (cursor in days) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private data class ImportSummary(val inserted: Int, val skipped: Int, val updated: Int)

    private sealed interface Plan {
        data class Imported(val summary: ImportSummary) : Plan
        data class ImportFailed(val error: ImportError) : Plan
    }

    /** Mã lỗi dữ liệu -> resource id để UI dịch theo ngôn ngữ đang chọn. */
    private fun ImportError.messageRes(): Int = when (this) {
        ImportError.TOO_LARGE -> R.string.settings_import_error_too_large
        ImportError.NOT_JSON -> R.string.settings_import_error_not_json
        ImportError.CORRUPT -> R.string.settings_import_error_corrupt
        ImportError.NEWER_VERSION -> R.string.settings_import_error_newer_version
        ImportError.FOREIGN_APP -> R.string.settings_import_error_foreign_app
        ImportError.EMPTY -> R.string.settings_import_error_empty
        ImportError.PASSWORD_REQUIRED -> R.string.settings_import_error_passphrase_required
        ImportError.BAD_PASSWORD -> R.string.settings_import_error_bad_passphrase
    }
}
