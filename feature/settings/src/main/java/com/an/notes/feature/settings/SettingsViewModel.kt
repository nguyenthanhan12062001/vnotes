package com.an.notes.feature.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.an.notes.core.common.crypto.PasswordCrypto
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.AppStyle
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.common.settings.PaperPattern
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
    val defaultFont: StateFlow<NoteFont> = settingsStore.defaultFont
    val appStyle: StateFlow<AppStyle> = settingsStore.appStyle
    val paperPattern: StateFlow<PaperPattern> = settingsStore.paperPattern
    val appLockEnabled: StateFlow<Boolean> = settingsStore.appLockEnabled
    val pageFlipSound: StateFlow<Boolean> = settingsStore.pageFlipSound
    val bottomDockStyle: StateFlow<BottomDockStyle> = settingsStore.bottomDockStyle
    val accentTheme: StateFlow<AccentTheme> = settingsStore.accentTheme

    fun setThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)

    fun setDynamicColor(enabled: Boolean) = settingsStore.setDynamicColor(enabled)

    fun setLanguage(language: AppLanguage) = settingsStore.setLanguage(language)

    fun setDefaultFont(font: NoteFont) = settingsStore.setDefaultFont(font)

    fun setAppStyle(style: AppStyle) = settingsStore.setAppStyle(style)

    fun setPaperPattern(pattern: PaperPattern) = settingsStore.setPaperPattern(pattern)

    fun setAppLockEnabled(enabled: Boolean) = settingsStore.setAppLockEnabled(enabled)

    fun setPageFlipSound(enabled: Boolean) = settingsStore.setPageFlipSound(enabled)

    fun setBottomDockStyle(style: BottomDockStyle) = settingsStore.setBottomDockStyle(style)

    fun setAccentTheme(accent: AccentTheme) {
        if (accent != AccentTheme.DEFAULT) {
            settingsStore.setDynamicColor(false)
        }
        settingsStore.setAccentTheme(accent)
    }

    fun clearMessage() {
        message = null
    }

    /**
     * Xuất toàn bộ ghi chú ra file JSON.
     *
     * [phrase] rỗng/null: xuất JSON thuần như trước. Có [phrase]: file được mã hoá
     * AES-256-GCM (PBKDF2-HMAC-SHA256) để không lộ nội dung khi file nằm ở bộ nhớ
     * dùng chung. Mảng ký tự của mật khẩu luôn được xoá sau khi dùng.
     */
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
            busy = false
            message = result.fold(
                onSuccess = { export ->
                    when {
                        encrypted -> UiText.res(
                            R.string.settings_export_success_encrypted,
                            export.exported,
                        )

                        export.skippedLocked > 0 -> UiText.res(
                            R.string.settings_export_success_skipped,
                            export.exported,
                            export.skippedLocked,
                        )

                        else -> UiText.res(R.string.settings_export_success, export.exported)
                    }
                },
                onFailure = { UiText.res(R.string.settings_export_failed) },
            )
        }
    }

    /**
     * Nhập ghi chú từ file JSON (thuần hoặc đã mã hoá bằng mật khẩu).
     * File quá lớn bị chặn khi đọc stream, trước khi parse.
     */
    fun import(context: Context, uri: Uri, phrase: String? = null) {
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
                    // PBKDF2 tốn CPU: chạy ngoài main thread.
                    val plan = withContext(Dispatchers.Default) {
                        Transfer.parseImport(raw, phraseOrNull)
                    }
                    when (plan) {
                        is Transfer.ImportPlan.Failure -> Plan.ImportFailed(plan.error)
                        is Transfer.ImportPlan.Success -> Plan.Imported(insertAll(plan.notes))
                    }
                }
            }
            PasswordCrypto.wipe(chars)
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
                tablesJson = AppJson.encodeTables(note.tables),
                color = note.color,
                fontKey = note.fontKey,
                notebook = note.notebook,
                reminderRepeat = note.reminderRepeat,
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
        ImportError.PASSWORD_REQUIRED -> R.string.settings_import_error_passphrase_required
        ImportError.BAD_PASSWORD -> R.string.settings_import_error_bad_passphrase
    }
}
