package com.an.notes.feature.settings

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.an.notes.core.common.crypto.PasswordCrypto
import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.ExportPayload
import com.an.notes.core.common.settings.AccentTheme
import com.an.notes.core.common.settings.AppLanguage
import com.an.notes.core.common.settings.BottomDockStyle
import com.an.notes.core.common.settings.ThemeMode
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.db.NotesDatabase
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.settings.SettingsStore
import com.an.notes.core.ui.text.UiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsViewModelRobolectricTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: NotesDatabase
    private lateinit var repository: NotesRepository
    private lateinit var store: SettingsStore
    private lateinit var vm: SettingsViewModel
    private lateinit var tempFiles: MutableList<File>

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("vnotes_settings", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = NotesRepository(db, db.noteDao(), db.tagDao())
        store = SettingsStore(context)
        vm = SettingsViewModel(repository, store)
        tempFiles = mutableListOf()
    }

    @After
    fun tearDown() {
        tempFiles.forEach { it.delete() }
        db.close()
        Dispatchers.resetMain()
    }

    private fun testUri(name: String): Uri = Uri.parse("content://com.an.notes.test.saf/${name}_${System.nanoTime()}.json")

    private fun tempFileUri(content: String): Uri {
        val file = File(context.cacheDir, "import_${System.nanoTime()}.json").also {
            it.writeText(content)
            tempFiles += it
        }
        return Uri.fromFile(file)
    }

    private fun registerExportStream(uri: Uri): ByteArrayOutputStream {
        val out = ByteArrayOutputStream()
        Shadows.shadowOf(context.contentResolver).registerOutputStream(uri, out)
        return out
    }

    private fun registerImportBytes(uri: Uri, bytes: ByteArray) {
        Shadows.shadowOf(context.contentResolver).registerInputStream(uri, ByteArrayInputStream(bytes))
    }

    private fun awaitNotBusy(timeoutMs: Long = 20_000L) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (vm.busy && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
        }
        assertFalse("Timed out waiting for SettingsViewModel operation to finish", vm.busy)
    }

    @Test
    fun appearanceAndLanguageSetters_delegateToSettingsStore() {
        vm.setThemeMode(ThemeMode.DARK)
        vm.setDynamicColor(true)
        vm.setAccentTheme(AccentTheme.CHERRY)
        vm.setBottomDockStyle(BottomDockStyle.FLOATING_DOCK)
        vm.setLanguage(AppLanguage.ENGLISH)

        assertEquals(ThemeMode.DARK, vm.themeMode.value)
        assertFalse(vm.dynamicColor.value)
        assertEquals(AccentTheme.CHERRY, vm.accentTheme.value)
        assertEquals(BottomDockStyle.FLOATING_DOCK, vm.bottomDockStyle.value)
        assertEquals(AppLanguage.ENGLISH, vm.language.value)
    }

    @Test
    fun exportAndImport_plainJson_roundTripsNotesAndReportsSkippedLocked() = runTest {
        repository.saveNote(NoteEntity(title = "Public", body = "Hello"), listOf("tag1"))
        repository.saveNote(NoteEntity(title = "Locked", body = "v1:iv:ct", locked = true), emptyList())

        val outUri = testUri("plain_export")
        val exported = registerExportStream(outUri)
        vm.export(context, outUri)
        awaitNotBusy()

        assertEquals(UiText.res(R.string.settings_export_success_skipped, 1, 1), vm.message)
        val raw = exported.toString(Charsets.UTF_8.name())
        assertFalse(PasswordCrypto.looksEncrypted(raw))
        assertTrue(raw.contains("Public"))
        assertFalse(raw.contains("v1:iv:ct"))

        vm.clearMessage()
        assertNull(vm.message)

        // Clear DB and re-import
        db.clearAllTables()
        val inUri = tempFileUri(raw)
        vm.import(context, inUri)
        awaitNotBusy()

        assertEquals(UiText.res(R.string.settings_import_success, 1), vm.message)
        val snapshot = repository.exportSnapshot()
        assertEquals(1, snapshot.size)
        assertEquals("Public", snapshot.single().first.title)
        assertEquals(listOf("tag1"), snapshot.single().second)
    }

    @Test
    fun exportAndImport_encrypted_handlesCorrectMissingAndWrongPassphrase() = runTest {
        repository.saveNote(NoteEntity(title = "SecretBackup", body = "Sensitive"), emptyList())
        val phrase = "strong-backup-passphrase"
        val outUri = testUri("enc_export")
        val exported = registerExportStream(outUri)

        vm.export(context, outUri, phrase)
        awaitNotBusy()

        assertEquals(UiText.res(R.string.settings_export_success_encrypted, 1), vm.message)
        val rawBytes = exported.toByteArray()
        val raw = String(rawBytes, Charsets.UTF_8)
        assertTrue(PasswordCrypto.looksEncrypted(raw))
        assertFalse(raw.contains("Sensitive"))

        // Missing passphrase
        vm.clearMessage()
        val missingUri = testUri("enc_import_missing")
        registerImportBytes(missingUri, rawBytes)
        vm.import(context, missingUri, null)
        awaitNotBusy()
        assertEquals(UiText.res(R.string.settings_import_error_passphrase_required), vm.message)

        // Wrong passphrase
        vm.clearMessage()
        val wrongUri = testUri("enc_import_wrong")
        registerImportBytes(wrongUri, rawBytes)
        vm.import(context, wrongUri, "wrong-backup-passphrase")
        awaitNotBusy()
        assertEquals(UiText.res(R.string.settings_import_error_bad_passphrase), vm.message)

        // Correct passphrase
        vm.clearMessage()
        db.clearAllTables()
        val okUri = testUri("enc_import_ok")
        registerImportBytes(okUri, rawBytes)
        vm.import(context, okUri, phrase)
        awaitNotBusy()
        assertEquals(UiText.res(R.string.settings_import_success, 1), vm.message)
        assertNotNull(repository.exportSnapshot().singleOrNull())
    }

    @Test
    fun import_mapsAllErrorCodesToExpectedMessages() = runTest {
        val cases = listOf(
            "<xml/>" to R.string.settings_import_error_not_json,
            "{bad" to R.string.settings_import_error_corrupt,
            AppJson.encodePayload(ExportPayload(app = "other.app")) to R.string.settings_import_error_foreign_app,
            AppJson.encodePayload(ExportPayload(version = 999)) to R.string.settings_import_error_newer_version,
            AppJson.encodePayload(ExportPayload(notes = emptyList())) to R.string.settings_import_error_empty,
        )

        for ((content, expectedRes) in cases) {
            vm.import(context, tempFileUri(content))
            awaitNotBusy()
            assertEquals(UiText.res(expectedRes), vm.message)
        }
    }

    @Test
    fun export_reportsFailureForUnregisteredProviderUri() = runTest {
        vm.export(context, Uri.parse("content://nonexistent.authority/file.json"))
        awaitNotBusy()
        assertEquals(UiText.res(R.string.settings_export_failed), vm.message)
    }

    @Test
    fun inspectBackup_populatesPreviewWithoutModifyingDb_andValidatesPassphrase() = runTest {
        repository.saveNote(NoteEntity(title = "NoteOne", body = "Alpha"), listOf("work"))
        val phrase = "inspect-pass-42"
        val outUri = testUri("inspect_enc")
        val exported = registerExportStream(outUri)
        vm.export(context, outUri, phrase)
        awaitNotBusy()
        val encBytes = exported.toByteArray()

        // Wrong passphrase yields BAD_PASSWORD without setting pendingBackupPreview
        vm.clearMessage()
        val inspectBadUri = testUri("inspect_bad")
        registerImportBytes(inspectBadUri, encBytes)
        vm.inspectBackup(context, inspectBadUri, isZip = false, phrase = "wrong")
        awaitNotBusy()
        assertNull(vm.pendingBackupPreview)
        assertEquals(UiText.res(R.string.settings_import_error_bad_passphrase), vm.message)

        // Correct passphrase sets pendingBackupPreview cleanly without altering DB
        vm.clearMessage()
        db.clearAllTables()
        val inspectOkUri = testUri("inspect_ok")
        registerImportBytes(inspectOkUri, encBytes)
        vm.inspectBackup(context, inspectOkUri, isZip = false, phrase = phrase)
        awaitNotBusy()

        val preview = vm.pendingBackupPreview
        assertNotNull(preview)
        assertEquals(1, preview!!.summary.noteCount)
        assertTrue(preview.summary.isEncrypted)
        assertTrue(repository.exportSnapshot().isEmpty())

        vm.dismissBackupPreview()
        assertNull(vm.pendingBackupPreview)
    }
}
