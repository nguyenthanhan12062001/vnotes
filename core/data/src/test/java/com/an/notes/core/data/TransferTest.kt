package com.an.notes.core.data

import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.model.ExportBackupNote
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.common.text.Sanitizer
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.transfer.ImportError
import com.an.notes.core.data.transfer.Transfer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

/**
 * Kiểm thử biên bảo mật cho luồng xuất/nhập dữ liệu:
 * chống payload khổng lồ, JSON hỏng, file của app khác, version tương lai.
 */
class TransferTest {

    private fun payload(vararg notes: ExportBackupNote): String =
        AppJson.encodePayload(ExportPayload(version = 1, app = ExportPayload.APP_ID, notes = notes.toList()))

    private fun failureError(raw: String): ImportError? =
        (Transfer.parseImport(raw) as? Transfer.ImportPlan.Failure)?.error

    @Test
    fun parseImport_rejectsNonJson() {
        assertEquals(ImportError.NOT_JSON, failureError("<xml>not json</xml>"))
    }

    @Test
    fun parseImport_rejectsGarbageJson() {
        assertEquals(ImportError.CORRUPT, failureError("{ this is not valid json "))
    }

    @Test
    fun parseImport_rejectsOversizedPayload() {
        val huge = "{" + " ".repeat(ExportPayload.MAX_IMPORT_BYTES + 10) + "}"
        assertEquals(ImportError.TOO_LARGE, failureError(huge))
    }

    @Test
    fun parseImport_rejectsForeignApp() {
        val raw = AppJson.encodePayload(
            ExportPayload(version = 1, app = "com.example.other", notes = listOf(ExportBackupNote(title = "x")))
        )
        assertEquals(ImportError.FOREIGN_APP, failureError(raw))
    }

    @Test
    fun parseImport_rejectsFutureVersion() {
        val raw = AppJson.encodePayload(
            ExportPayload(version = 99, app = ExportPayload.APP_ID, notes = listOf(ExportBackupNote(title = "x")))
        )
        assertEquals(ImportError.NEWER_VERSION, failureError(raw))
    }

    @Test
    fun parseImport_rejectsEmptyNoteList() {
        assertEquals(ImportError.EMPTY, failureError(payload()))
    }

    @Test
    fun parseImport_sanitizesFieldsAndClampsValues() {
        val dirty = ExportBackupNote(
            title = "T\u0000itle".padEnd(500, 'x'),
            body = "a\u0007b",
            checklist = listOf(
                ChecklistItem(id = "1", text = "  viec 1  "),
                ChecklistItem(id = "2", text = "   "),
            ),
            color = 9999,
            tags = listOf("ok", "ok", " ", "T" + "a".repeat(80)),
            createdAt = -5L,
            updatedAt = -1L,
        )
        val plan = Transfer.parseImport(payload(dirty))
        val success = plan as Transfer.ImportPlan.Success
        val note = success.notes.single()

        assertEquals(Sanitizer.MAX_TITLE, note.title.length)
        assertEquals("ab", note.body)
        assertEquals(1, note.checklist.size)
        assertEquals("viec 1", note.checklist[0].text)
        assertEquals(Transfer.COLOR_COUNT - 1, note.color)
        assertEquals(1, note.tags.count { it == "ok" })
        assertTrue(note.tags.all { it.length <= Sanitizer.MAX_TAG })
        assertTrue(note.createdAt > 0L)
    }

    @Test
    fun parseImport_ignoresUnknownExtraFields() {
        val json = """
            {
              "version": 1,
              "app": "com.an.notes",
              "extra": {"unexpected": true},
              "notes": [
                {"title": "ok", "body": "noi dung", "unknownField": "bi bo qua", "type": "text"}
              ]
            }
        """.trimIndent()
        val plan = Transfer.parseImport(json) as Transfer.ImportPlan.Success
        assertEquals("ok", plan.notes.single().title)
        assertEquals("noi dung", plan.notes.single().body)
    }

    @Test
    fun parseImport_normalizesUnknownTypeToText() {
        val plan = Transfer.parseImport(payload(ExportBackupNote(title = "t", type = "application/octet-stream")))
            as Transfer.ImportPlan.Success
        assertEquals(NoteEntity.TYPE_TEXT, plan.notes.single().type)
    }

    @Test
    fun buildExport_skipsLockedNotes() {
        val locked = NoteEntity(title = "secret", body = "v1:aa:bb", locked = true)
        val plain = NoteEntity(title = "plain", body = "noi dung")
        val result = Transfer.buildExport(listOf(locked to emptyList(), plain to listOf("tag1")))

        assertEquals(1, result.exported)
        assertEquals(1, result.skippedLocked)
        assertTrue(!result.json.contains("v1:aa:bb"))
        assertTrue(result.json.contains("plain"))
        assertTrue(result.json.contains("tag1"))
    }

    @Test
    fun readBounded_returnsNullWhenLimitExceeded() {
        val data = ByteArray(2048) { 1 }
        val result = Transfer.readBounded(ByteArrayInputStream(data), max = 1024)
        assertNull(result)
    }

    @Test
    fun readBounded_returnsExactContentWithinLimit() {
        val text = "hello world"
        val result = Transfer.readBounded(ByteArrayInputStream(text.toByteArray()), max = 1024)
        assertEquals(text, String(result!!))
    }

    @Test
    fun inspectBackupPreview_readsZipCountsWithoutDatabaseWrites() {
        val plain = NoteEntity(title = "Note A", body = "Alpha", updatedAt = 123456L)
        val export = Transfer.buildExport(
            rows = listOf(plain to listOf("work")),
        )
        val out = java.io.ByteArrayOutputStream()
        assertTrue(Transfer.writeZipBackup(out, export, java.io.File("."), null))
        val preview = Transfer.inspectBackupPreview(out.toByteArray())
            as Transfer.BackupPreviewPlan.Success
        assertEquals(1, preview.summary.noteCount)
        assertTrue(preview.summary.isZipBundle)
        assertEquals(false, preview.summary.isEncrypted)
        assertEquals(123456L, preview.summary.exportedAt)
    }
}
