package com.an.notes.core.data.transfer

import com.an.notes.core.common.crypto.PasswordCrypto
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ExportBackupNote
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.data.db.NoteEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Test cho luồng xuất/nhập có mã hoá bằng mật khẩu. */
class EncryptedTransferTest {

    private val passphrase = "mat-khau-rat-manh-2024".toCharArray()
    private val wrongPassphrase = "mat-khau-sai-hoan-toan".toCharArray()

    private fun plainJson(): String = AppJson.encodePayload(
        ExportPayload(
            exportedAt = 1_000L,
            notes = listOf(
                ExportBackupNote(
                    title = "Ghi chú",
                    body = "Nội dung",
                    createdAt = 10L,
                    updatedAt = 20L,
                ),
            ),
        ),
    )

    @Test
    fun sealExport_thenParseImport_roundTripsNotes() {
        val sealed = Transfer.sealExport(plainJson(), passphrase)
        assertNotNull(sealed)
        assertTrue(PasswordCrypto.looksEncrypted(sealed!!))

        val plan = Transfer.parseImport(sealed, passphrase)

        assertTrue(plan is Transfer.ImportPlan.Success)
        val notes = (plan as Transfer.ImportPlan.Success).notes
        assertEquals(1, notes.size)
        assertEquals("Ghi chú", notes.first().title)
        assertEquals("Nội dung", notes.first().body)
    }

    @Test
    fun parseImport_encryptedWithoutPassphrase_reportsRequired() {
        val sealed = Transfer.sealExport(plainJson(), passphrase)!!

        assertEquals(
            Transfer.ImportPlan.Failure(ImportError.PASSWORD_REQUIRED),
            Transfer.parseImport(sealed),
        )
        assertEquals(
            Transfer.ImportPlan.Failure(ImportError.PASSWORD_REQUIRED),
            Transfer.parseImport(sealed, CharArray(0)),
        )
    }

    @Test
    fun parseImport_encryptedWithWrongPassphrase_reportsBadPassword() {
        val sealed = Transfer.sealExport(plainJson(), passphrase)!!

        assertEquals(
            Transfer.ImportPlan.Failure(ImportError.BAD_PASSWORD),
            Transfer.parseImport(sealed, wrongPassphrase),
        )
    }

    @Test
    fun parseImport_encryptedButTampered_reportsBadPassword() {
        val sealed = Transfer.sealExport(plainJson(), passphrase)!!
        val tampered = sealed.replace("\"data\":\"", "\"data\":\"AAAA")

        assertEquals(
            Transfer.ImportPlan.Failure(ImportError.BAD_PASSWORD),
            Transfer.parseImport(tampered, passphrase),
        )
    }

    @Test
    fun sealExport_rejectsPassphraseShorterThanMinimum() {
        assertNull(Transfer.sealExport(plainJson(), "short".toCharArray()))
    }

    @Test
    fun parseImport_plainJsonStillWorksWithoutPassphrase() {
        val plan = Transfer.parseImport(plainJson())

        assertTrue(plan is Transfer.ImportPlan.Success)
        assertEquals(1, (plan as Transfer.ImportPlan.Success).notes.size)
    }

    @Test
    fun sealExport_neverLeaksPlaintextIntoFile() {
        val sealed = Transfer.sealExport(plainJson(), passphrase)!!

        assertTrue(!sealed.contains("Nội dung"))
        assertTrue(!sealed.contains("Ghi chú"))
    }

    @Test
    fun sealExport_stillSkipsLockedNotes() {
        val rows = listOf(
            NoteEntity(title = "Mở", body = "nội dung", searchKey = "mo noi dung") to listOf("thẻ"),
            NoteEntity(title = "Khoá", body = "v1:iv:ct", locked = true, searchKey = "khoa") to emptyList(),
        )

        val export = Transfer.buildExport(rows)
        val sealed = Transfer.sealExport(export.json, passphrase)!!

        assertEquals(1, export.exported)
        assertEquals(1, export.skippedLocked)
        val plan = Transfer.parseImport(sealed, passphrase) as Transfer.ImportPlan.Success
        assertEquals(listOf("Mở"), plan.notes.map { it.title })
    }
}
