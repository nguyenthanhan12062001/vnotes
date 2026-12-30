package com.an.notes.feature.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.ThemeMode
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.settings.SettingsStore
import com.an.notes.core.data.transfer.ImportError
import com.an.notes.core.data.transfer.Transfer
import com.an.notes.core.ui.text.UiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val repository: NotesRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    var message by mutableStateOf<UiText?>(null)
        private set

    var busy by mutableStateOf(false)
        private set

    val themeMode: StateFlow<ThemeMode> = settingsStore.themeMode
    val dynamicColor: StateFlow<Boolean> = settingsStore.dynamicColor
    val language: StateFlow<AppLanguage> = settingsStore.language

    fun setThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)

    fun setDynamicColor(enabled: Boolean) = settingsStore.setDynamicColor(enabled)

    fun setLanguage(language: AppLanguage) = settingsStore.setLanguage(language)

    fun clearMessage() {
        message = null
    }

    fun export(context: Context, uri: Uri) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            val result = runCatching {
                val rows = repository.exportSnapshot()
                val export = Transfer.buildExport(rows)
                val appContext = context.applicationContext
                withContext(Dispatchers.IO) {
                    val stream = appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: error("open failed")
                    stream.use { it.write(export.json.toByteArray(Charsets.UTF_8)) }
                }
                export
            }
            busy = false
            message = result.fold(
                onSuccess = { export ->
                    if (export.skippedLocked > 0) {
                        UiText.res(
                            R.string.settings_export_success_skipped,
                            export.exported,
                            export.skippedLocked,
                        )
                    } else {
                        UiText.res(R.string.settings_export_success, export.exported)
                    }
                },
                onFailure = { UiText.res(R.string.settings_export_failed) },
            )
        }
    }

    fun import(context: Context, uri: Uri) {
        if (busy) return
        viewModelScope.launch {
            busy = true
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
                    when (val plan = Transfer.parseImport(raw)) {
                        is Transfer.ImportPlan.Failure -> Plan.ImportFailed(plan.error)
                        is Transfer.ImportPlan.Success -> Plan.Imported(insertAll(plan.notes))
                    }
                }
            }
            busy = false
            message = result.fold(
                onSuccess = { plan ->
                    when (plan) {
                        is Plan.Imported -> UiText.res(R.string.settings_import_success, plan.count)
                        is Plan.ImportFailed -> UiText.res(plan.error.messageRes())
                    }
                },
                onFailure = { UiText.res(R.string.settings_import_failed) },
            )
        }
    }

    private suspend fun insertAll(notes: List<com.an.notes.core.common.model.ExportBackupNote>): Int {
        val now = System.currentTimeMillis()
        var imported = 0
        for (note in notes) {
            val entity = NoteEntity(
                title = note.title,
                body = note.body,
                type = note.type,
                checklist = AppJson.encodeChecklist(note.checklist),
                color = note.color,
                pinned = note.pinned,
                favorite = note.favorite,
                archived = note.archived,
                trashed = false,
                trashedAt = null,
                // Ghi chú nhập từ file không giữ trạng thái khoá: khoá của máy khác
                // không giải mã được trên máy này, và file backup không chứa ciphertext.
                locked = false,
                reminderAt = null,
                createdAt = note.createdAt,
                updatedAt = if (note.updatedAt > 0L) note.updatedAt else now,
            )
            repository.insertImported(entity, note.tags)
            imported++
        }
        return imported
    }

    private sealed interface Plan {
        data class Imported(val count: Int) : Plan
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
    }
}
