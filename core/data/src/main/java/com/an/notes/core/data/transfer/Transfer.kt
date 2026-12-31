package com.an.notes.core.data.transfer

import com.an.notes.core.common.crypto.PasswordCrypto
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ExportBackupNote
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.common.text.Sanitizer
import com.an.notes.core.data.db.NoteEntity
import java.io.ByteArrayOutputStream
import java.io.InputStream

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
 * Xuất/nhập dữ liệu.
 *
 * Bảo mật:
 *  - Không bao giờ xuất ghi chú đang khoá (tránh rò rỉ ciphertext hoặc plaintext
 *    ra file backup không được bảo vệ).
 *  - Khi nhập: giới hạn kích thước, kiểm tra schema, làm sạch từng field,
 *    bỏ qua bản ghi hỏng thay vì ném exception ra UI.
 */
object Transfer {

    data class ExportResult(
        val json: String,
        val exported: Int,
        val skippedLocked: Int,
    )

    sealed interface ImportPlan {
        data class Success(val notes: List<ExportBackupNote>) : ImportPlan
        data class Failure(val error: ImportError) : ImportPlan
    }

    fun buildExport(rows: List<Pair<NoteEntity, List<String>>>): ExportResult {
        var skipped = 0
        val notes = ArrayList<ExportBackupNote>(rows.size)
        for ((note, tags) in rows) {
            if (note.locked) {
                skipped++
                continue
            }
            if (notes.size >= ExportPayload.MAX_IMPORT_NOTES) break
            notes += ExportBackupNote(
                title = note.title,
                body = note.body,
                type = note.type,
                checklist = AppJson.decodeChecklist(note.checklist),
                tables = AppJson.decodeTables(note.tablesJson),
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
        val payload = ExportPayload(
            version = ExportPayload.PAYLOAD_VERSION,
            exportedAt = System.currentTimeMillis(),
            app = ExportPayload.APP_ID,
            notes = notes,
        )
        return ExportResult(AppJson.encodePayload(payload), notes.size, skipped)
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

    private fun parsePlain(raw: String): ImportPlan {
        val payload = AppJson.decodePayload(raw)
            ?: return ImportPlan.Failure(ImportError.CORRUPT)
        if (payload.version > ExportPayload.PAYLOAD_VERSION) {
            return ImportPlan.Failure(ImportError.NEWER_VERSION)
        }
        if (payload.app != ExportPayload.APP_ID) {
            return ImportPlan.Failure(ImportError.FOREIGN_APP)
        }

        val notes = payload.notes
            .take(ExportPayload.MAX_IMPORT_NOTES)
            .map(::sanitize)
            .filter { it.title.isNotBlank() || it.body.isNotBlank() || it.checklist.isNotEmpty() || it.tables.isNotEmpty() }

        if (notes.isEmpty()) return ImportPlan.Failure(ImportError.EMPTY)
        return ImportPlan.Success(notes)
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
            updatedAt = now,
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
