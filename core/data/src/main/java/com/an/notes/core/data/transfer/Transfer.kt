package com.an.notes.core.data.transfer

import com.an.notes.core.common.crypto.PasswordCrypto
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ExportBackupNote
import com.an.notes.core.common.model.ExportNotebookCover
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.common.model.ExportTemplate
import com.an.notes.core.common.text.Sanitizer
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.db.NoteTemplateEntity
import com.an.notes.core.data.db.NotebookEntity
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Chiến lược xử lý ghi chú trùng khi khôi phục sao lưu. */
enum class ImportConflictMode {
    KEEP_BOTH,
    SKIP_DUPLICATES,
    UPDATE_NEWER,
}

/**
 * Lý do một file backup bị từ chối.
 *
 * Trả về mã lỗi (không trả chuỗi hiển thị) để tầng UI tự dịch sang ngôn ngữ
 * đang chọn — nhờ vậy module dữ liệu không chứa chuỗi đa ngôn ngữ.
 */
enum class ImportError {
    TOO_LARGE,
    NOT_JSON,
    CORRUPT,
    NEWER_VERSION,
    FOREIGN_APP,
    EMPTY,

    /** File đã mã hoá bằng mật khẩu nhưng người dùng chưa nhập mật khẩu. */
    PASSWORD_REQUIRED,

    /** Sai mật khẩu, hoặc file đã bị sửa (GCM xác thực thất bại). */
    BAD_PASSWORD,
}

/**
 * Xuất/nhập dữ liệu (JSON v1 tương thích ngược & gói ZIP `.vnotes` v2 kèm ảnh/vẽ/ghi âm/bìa sổ/mẫu).
 *
 * Bảo mật:
 *  - Không bao giờ xuất ghi chú đang khoá (tránh rò rỉ ciphertext hoặc plaintext
 *    ra file backup không được bảo vệ).
 *  - Khi nhập: giới hạn kích thước (chống Zip bomb / DoS), kiểm tra schema, chống
 *    path traversal, làm sạch từng field.
 */
object Transfer {

    private const val ZIP_ENTRY_DATA = "backup.json"
    private const val ZIP_DIR_ATTACHMENTS = "attachments/"
    private const val MAX_SINGLE_ENTRY_BYTES = 16 * 1024 * 1024

    data class ExportResult(
        val json: String,
        val exported: Int,
        val skippedLocked: Int,
    )

    data class FullImportBundle(
        val notes: List<ExportBackupNote>,
        val notebooks: List<ExportNotebookCover> = emptyList(),
        val templates: List<ExportTemplate> = emptyList(),
        val attachmentFiles: Map<String, ByteArray> = emptyMap(),
    )

    data class BackupPreviewSummary(
        val version: Int,
        val exportedAt: Long,
        val noteCount: Int,
        val notebookCount: Int,
        val templateCount: Int,
        val attachmentCount: Int,
        val isZipBundle: Boolean,
        val isEncrypted: Boolean,
    )

    sealed interface BackupPreviewPlan {
        data class Success(val summary: BackupPreviewSummary) : BackupPreviewPlan
        data class Failure(val error: ImportError) : BackupPreviewPlan
    }

    sealed interface ImportPlan {
        data class Success(val notes: List<ExportBackupNote>) : ImportPlan
        data class Failure(val error: ImportError) : ImportPlan
    }

    sealed interface ZipImportPlan {
        data class Success(val bundle: FullImportBundle) : ZipImportPlan
        data class Failure(val error: ImportError) : ZipImportPlan
    }

    /** Đọc thông tin tóm tắt của gói sao lưu (không ghi vào DB) để người dùng xem trước khi khôi phục. */
    fun inspectBackupPreview(rawBytes: ByteArray, phrase: CharArray? = null): BackupPreviewPlan {
        if (rawBytes.size > ExportPayload.MAX_ZIP_IMPORT_BYTES) {
            return BackupPreviewPlan.Failure(ImportError.TOO_LARGE)
        }
        val isZip = looksLikeZip(rawBytes)
        val isEncrypted = if (isZip) false else {
            val trimmed = String(rawBytes, Charsets.UTF_8).trimStart()
            trimmed.startsWith("{") && PasswordCrypto.looksEncrypted(trimmed)
        }
        return when (val plan = parseBackupBytes(rawBytes, phrase)) {
            is ZipImportPlan.Failure -> BackupPreviewPlan.Failure(plan.error)
            is ZipImportPlan.Success -> {
                val bundle = plan.bundle
                val newestTs = bundle.notes.maxOfOrNull { it.updatedAt } ?: 0L
                BackupPreviewPlan.Success(
                    BackupPreviewSummary(
                        version = if (isZip || bundle.notebooks.isNotEmpty() || bundle.templates.isNotEmpty()) {
                            ExportPayload.ZIP_PAYLOAD_VERSION
                        } else {
                            ExportPayload.PAYLOAD_VERSION
                        },
                        exportedAt = newestTs,
                        noteCount = bundle.notes.size,
                        notebookCount = bundle.notebooks.size,
                        templateCount = bundle.templates.size,
                        attachmentCount = bundle.attachmentFiles.size,
                        isZipBundle = isZip || bundle.attachmentFiles.isNotEmpty(),
                        isEncrypted = isEncrypted,
                    ),
                )
            }
        }
    }

    fun buildExport(
        rows: List<Pair<NoteEntity, List<String>>>,
        notebooks: List<NotebookEntity> = emptyList(),
        templates: List<NoteTemplateEntity> = emptyList(),
        includeAttachments: Boolean = false,
        payloadVersion: Int = ExportPayload.PAYLOAD_VERSION,
    ): ExportResult {
        var skipped = 0
        val notes = ArrayList<ExportBackupNote>(rows.size)
        for ((note, tags) in rows) {
            if (note.locked) {
                skipped++
                continue
            }
            if (notes.size >= ExportPayload.MAX_IMPORT_NOTES) break
            val attachments = if (includeAttachments) {
                AppJson.decodeAttachments(note.attachmentsJson)
            } else {
                emptyList()
            }
            notes += ExportBackupNote(
                title = note.title,
                body = note.body,
                type = note.type,
                checklist = AppJson.decodeChecklist(note.checklist),
                tables = AppJson.decodeTables(note.tablesJson),
                attachments = attachments,
                color = note.color.coerceIn(0, COLOR_COUNT - 1),
                fontKey = note.fontKey,
                notebook = note.notebook,
                bookmarkColor = note.bookmarkColor.coerceIn(0, 6),
                washiTape = note.washiTape.coerceIn(0, 6),
                sticker = note.sticker.take(8),
                reminderRepeat = note.reminderRepeat,
                pinned = note.pinned,
                favorite = note.favorite,
                archived = note.archived,
                tags = Sanitizer.tags(tags),
                createdAt = note.createdAt,
                updatedAt = note.updatedAt,
            )
        }
        val exportNotebooks = notebooks.map {
            ExportNotebookCover(
                name = it.name.trim().take(40),
                coverColor = it.coverColor.coerceIn(0, COLOR_COUNT - 1),
                coverStyle = it.coverStyle,
                spineLabel = it.spineLabel.trim().take(24),
            )
        }
        val exportTemplates = templates.map {
            ExportTemplate(
                name = it.name.trim().take(48),
                title = it.title,
                body = it.body,
                type = it.type,
                checklist = AppJson.decodeChecklist(it.checklist),
                tables = AppJson.decodeTables(it.tablesJson),
                color = it.color.coerceIn(0, COLOR_COUNT - 1),
                fontKey = it.fontKey,
                createdAt = it.createdAt,
            )
        }
        val payload = ExportPayload(
            version = payloadVersion,
            exportedAt = System.currentTimeMillis(),
            app = ExportPayload.APP_ID,
            notes = notes,
            notebooks = exportNotebooks,
            templates = exportTemplates,
        )
        return ExportResult(AppJson.encodePayload(payload), notes.size, skipped)
    }

    /** Xuất toàn bộ ghi chú + đính kèm + bìa sổ tay + mẫu ghi chú ra gói ZIP (tuỳ chọn mã hoá AES-256-GCM). */
    fun writeZipBackup(
        output: OutputStream,
        exportResult: ExportResult,
        attachmentDir: File,
        phrase: CharArray? = null,
    ): Boolean = runCatching {
        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry(ZIP_ENTRY_DATA))
                zos.write(exportResult.json.toByteArray(Charsets.UTF_8))
                zos.closeEntry()

                val payload = AppJson.decodePayload(exportResult.json)
                val referencedNames = HashSet<String>()
                payload?.notes?.forEach { note ->
                    note.attachments.forEach { att ->
                        val f = File(att.path)
                        referencedNames.add(f.name)
                        referencedNames.add("${f.nameWithoutExtension}.strokes.json")
                    }
                }
                val baseCanonical = attachmentDir.canonicalPath
                referencedNames.forEach { name ->
                    val file = File(attachmentDir, name)
                    if (file.exists() && file.isFile && file.canonicalPath.startsWith(baseCanonical)) {
                        zos.putNextEntry(ZipEntry("$ZIP_DIR_ATTACHMENTS${file.name}"))
                        file.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            baos.toByteArray()
        }

        if (phrase != null && phrase.isNotEmpty()) {
            val sealed = PasswordCrypto.seal(zipBytes, phrase)
            output.write(sealed.toByteArray(Charsets.UTF_8))
        } else {
            output.write(zipBytes)
        }
        output.flush()
        true
    }.getOrDefault(false)

    /** Kiểm tra nhanh bytes có phải header ZIP ("PK\u0003\u0004") hay không. */
    fun looksLikeZip(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()

    /** Đọc gói sao lưu ZIP (`.vnotes`), hỗ trợ cả file thường lẫn file mã hoá AES-256-GCM và JSON cũ. */
    fun parseBackupBytes(rawBytes: ByteArray, phrase: CharArray? = null): ZipImportPlan {
        if (rawBytes.size > ExportPayload.MAX_ZIP_IMPORT_BYTES) {
            return ZipImportPlan.Failure(ImportError.TOO_LARGE)
        }
        val effectiveBytes: ByteArray = if (looksLikeZip(rawBytes)) {
            rawBytes
        } else {
            val text = String(rawBytes, Charsets.UTF_8).trimStart()
            if (!text.startsWith("{")) return ZipImportPlan.Failure(ImportError.NOT_JSON)
            if (PasswordCrypto.looksEncrypted(text)) {
                if (phrase == null || phrase.isEmpty()) {
                    return ZipImportPlan.Failure(ImportError.PASSWORD_REQUIRED)
                }
                val opened = PasswordCrypto.open(text, phrase)
                    ?: return ZipImportPlan.Failure(ImportError.BAD_PASSWORD)
                if (opened.size > ExportPayload.MAX_ZIP_IMPORT_BYTES) {
                    return ZipImportPlan.Failure(ImportError.TOO_LARGE)
                }
                opened
            } else {
                // Fallback tương thích ngược: file JSON thuần v1/v2.
                val plainPlan = parsePlainBundle(text)
                return plainPlan
            }
        }

        if (!looksLikeZip(effectiveBytes)) {
            return parsePlainBundle(String(effectiveBytes, Charsets.UTF_8))
        }

        var jsonText: String? = null
        val files = LinkedHashMap<String, ByteArray>()
        var totalUncompressed = 0L

        runCatching {
            ZipInputStream(ByteArrayInputStream(effectiveBytes)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }
                    val entryBytes = readBounded(zis, MAX_SINGLE_ENTRY_BYTES)
                        ?: return ZipImportPlan.Failure(ImportError.TOO_LARGE)
                    totalUncompressed += entryBytes.size
                    if (totalUncompressed > ExportPayload.MAX_ZIP_IMPORT_BYTES) {
                        return ZipImportPlan.Failure(ImportError.TOO_LARGE)
                    }
                    when {
                        entry.name == ZIP_ENTRY_DATA -> {
                            jsonText = String(entryBytes, Charsets.UTF_8)
                        }
                        entry.name.startsWith(ZIP_DIR_ATTACHMENTS) -> {
                            val safeName = File(entry.name.removePrefix(ZIP_DIR_ATTACHMENTS)).name
                            if (safeName.isNotBlank() && !safeName.contains("..")) {
                                files[safeName] = entryBytes
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }
        }.onFailure {
            return ZipImportPlan.Failure(ImportError.CORRUPT)
        }

        val json = jsonText ?: return ZipImportPlan.Failure(ImportError.CORRUPT)
        return when (val plan = parsePlainBundle(json)) {
            is ZipImportPlan.Failure -> plan
            is ZipImportPlan.Success -> ZipImportPlan.Success(
                plan.bundle.copy(attachmentFiles = files),
            )
        }
    }

    fun parseImport(raw: String, phrase: CharArray? = null): ImportPlan {
        if (raw.length > ExportPayload.MAX_IMPORT_BYTES) {
            return ImportPlan.Failure(ImportError.TOO_LARGE)
        }
        val trimmed = raw.trimStart()
        if (!trimmed.startsWith("{")) {
            return ImportPlan.Failure(ImportError.NOT_JSON)
        }

        // File mã hoá bằng mật khẩu: phải có mật khẩu mới đọc được nội dung.
        if (PasswordCrypto.looksEncrypted(trimmed)) {
            if (phrase == null || phrase.isEmpty()) {
                return ImportPlan.Failure(ImportError.PASSWORD_REQUIRED)
            }
            val plain = PasswordCrypto.open(trimmed, phrase)
                ?: return ImportPlan.Failure(ImportError.BAD_PASSWORD)
            if (plain.size > ExportPayload.MAX_IMPORT_BYTES) {
                return ImportPlan.Failure(ImportError.TOO_LARGE)
            }
            return parsePlain(String(plain, Charsets.UTF_8))
        }

        return parsePlain(trimmed)
    }

    /**
     * Mã hoá JSON đã xuất bằng mật khẩu. Trả về null nếu cụm mật khẩu không hợp lệ
     * (quá ngắn/quá dài) để tầng UI báo lỗi thay vì ghi ra file rỗng.
     */
    fun sealExport(json: String, phrase: CharArray): String? {
        if (json.length > ExportPayload.MAX_IMPORT_BYTES) return null
        return runCatching {
            PasswordCrypto.seal(json.toByteArray(Charsets.UTF_8), phrase)
        }.getOrNull()
    }

    private fun parsePlain(raw: String): ImportPlan = when (val plan = parsePlainBundle(raw)) {
        is ZipImportPlan.Success -> ImportPlan.Success(plan.bundle.notes)
        is ZipImportPlan.Failure -> ImportPlan.Failure(plan.error)
    }

    private fun parsePlainBundle(raw: String): ZipImportPlan {
        val payload = AppJson.decodePayload(raw)
            ?: return ZipImportPlan.Failure(ImportError.CORRUPT)
        if (payload.version > ExportPayload.ZIP_PAYLOAD_VERSION) {
            return ZipImportPlan.Failure(ImportError.NEWER_VERSION)
        }
        if (payload.app != ExportPayload.APP_ID) {
            return ZipImportPlan.Failure(ImportError.FOREIGN_APP)
        }

        val notes = payload.notes
            .take(ExportPayload.MAX_IMPORT_NOTES)
            .map(::sanitize)
            .filter {
                it.title.isNotBlank() || it.body.isNotBlank() ||
                    it.checklist.isNotEmpty() || it.tables.isNotEmpty() || it.attachments.isNotEmpty()
            }

        if (notes.isEmpty() && payload.notebooks.isEmpty() && payload.templates.isEmpty()) {
            return ZipImportPlan.Failure(ImportError.EMPTY)
        }
        val notebooks = payload.notebooks
            .filter { it.name.isNotBlank() }
            .map {
                it.copy(
                    name = it.name.trim().take(40),
                    coverColor = it.coverColor.coerceIn(0, COLOR_COUNT - 1),
                    spineLabel = it.spineLabel.trim().take(24),
                )
            }
        val templates = payload.templates
            .filter { it.name.isNotBlank() }
            .map {
                it.copy(
                    name = it.name.trim().take(48),
                    title = Sanitizer.title(it.title),
                    body = Sanitizer.body(it.body),
                    color = it.color.coerceIn(0, COLOR_COUNT - 1),
                    fontKey = com.an.notes.core.common.settings.NoteFont.fromName(it.fontKey)?.name ?: "",
                )
            }
        return ZipImportPlan.Success(
            FullImportBundle(
                notes = notes,
                notebooks = notebooks,
                templates = templates,
            ),
        )
    }

    private fun sanitize(source: ExportBackupNote): ExportBackupNote {
        val items = source.checklist
            .asSequence()
            .map { it.copy(text = Sanitizer.itemText(it.text)) }
            .filter { it.text.isNotEmpty() }
            .take(Sanitizer.MAX_CHECKLIST_ITEMS)
            .toList()
        val now = System.currentTimeMillis()
        return ExportBackupNote(
            title = Sanitizer.title(source.title),
            body = Sanitizer.body(source.body),
            type = if (source.type == NoteEntity.TYPE_CHECKLIST) {
                NoteEntity.TYPE_CHECKLIST
            } else {
                NoteEntity.TYPE_TEXT
            },
            checklist = items,
            tables = source.tables.take(AppJson.MAX_TABLES),
            attachments = source.attachments.take(AppJson.MAX_ATTACHMENTS),
            color = source.color.coerceIn(0, COLOR_COUNT - 1),
            fontKey = com.an.notes.core.common.settings.NoteFont.fromName(source.fontKey)?.name ?: "",
            notebook = source.notebook.trim().take(40),
            bookmarkColor = source.bookmarkColor.coerceIn(0, 6),
            washiTape = source.washiTape.coerceIn(0, 6),
            sticker = source.sticker.trim().take(8),
            reminderRepeat = com.an.notes.core.common.settings.RepeatMode.fromName(source.reminderRepeat).name,
            pinned = source.pinned,
            favorite = source.favorite,
            archived = source.archived,
            tags = Sanitizer.tags(source.tags),
            createdAt = source.createdAt.takeIf { it in 1..now } ?: now,
            updatedAt = source.updatedAt.takeIf { it in 1..now } ?: now,
        )
    }

    const val COLOR_COUNT = 12

    /**
     * Đọc stream có giới hạn kích thước. Trả về null nếu vượt [max]
     * (chống payload khổng lồ gây OOM).
     */
    fun readBounded(input: InputStream, max: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val chunk = ByteArray(8 * 1024)
        while (true) {
            val read = input.read(chunk)
            if (read < 0) break
            if (out.size() + read > max) return null
            out.write(chunk, 0, read)
        }
        return out.toByteArray()
    }
}
