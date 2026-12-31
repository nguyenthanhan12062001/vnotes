package com.an.notes.feature.editor

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichDocumentCodec
import com.an.notes.core.common.text.Sanitizer
import com.an.notes.core.data.db.NoteEntity
import com.an.notes.core.data.db.NotesDatabase
import com.an.notes.core.data.reminder.ReminderScheduler
import com.an.notes.core.data.repository.NotesRepository
import com.an.notes.core.data.security.CryptoManager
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
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EditorViewModelRobolectricTest {

    class DummyWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
        override fun doWork(): ListenableWorker.Result = Result.success()
    }

    /** Fake deterministic cipher for JVM tests without AndroidKeyStore. */
    private class FakeCryptoManager : CryptoManager() {
        var failDecrypt = false
        override fun encrypt(plain: String): String = "fake:${plain.reversed()}"
        override fun decrypt(payload: String): String? {
            if (failDecrypt || !payload.startsWith("fake:")) return null
            return payload.removePrefix("fake:").reversed()
        }
    }

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context
    private lateinit var db: NotesDatabase
    private lateinit var repository: NotesRepository
    private lateinit var reminders: ReminderScheduler
    private lateinit var crypto: FakeCryptoManager

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        val wmConfig = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, wmConfig)
        db = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = NotesRepository(db, db.noteDao(), db.tagDao())
        reminders = ReminderScheduler(context, DummyWorker::class.java)
        crypto = FakeCryptoManager()
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun createVm(noteId: Long = 0L) = EditorViewModel(repository, crypto, reminders, noteId)

    private fun awaitState(vm: EditorViewModel, predicate: (EditorUiState) -> Boolean): EditorUiState {
        val deadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < deadline) {
            val s = vm.state
            if (predicate(s)) return s
            Thread.sleep(20)
        }
        return vm.state
    }

    @Test
    fun newNote_startsLoadedAndUnlocked() = runTest {
        val vm = createVm(0L)
        assertTrue(vm.state.loaded)
        assertTrue(vm.state.isNew)
        assertTrue(vm.state.unlocked)
        assertFalse(vm.state.contentHidden)
    }

    @Test
    fun missingNote_reportsNotFoundMessage() = runTest {
        val vm = createVm(999L)
        val state = awaitState(vm) { it.loaded }
        assertTrue(state.loaded)
        assertEquals(UiText.res(R.string.editor_error_not_found), state.message)
    }

    @Test
    fun textAndChecklistConversion_roundTripsLines() = runTest {
        val vm = createVm()
        vm.setBody("- Mua sữa\n* Học Kotlin\n\nViết test")
        vm.setType(NoteEntity.TYPE_CHECKLIST)

        assertTrue(vm.state.isChecklist)
        assertEquals(listOf("Mua sữa", "Học Kotlin", "Viết test"), vm.state.items.map { it.text })

        vm.toggleItem(vm.state.items.first().id)
        vm.setType(NoteEntity.TYPE_TEXT)

        assertFalse(vm.state.isChecklist)
        assertTrue(RichDocumentCodec.isEncoded(vm.state.body))
        assertEquals("Mua sữa\nHọc Kotlin\nViết test", vm.state.richDoc.text)
        assertEquals(RichBlockType.CHECK_ON, vm.state.richDoc.paragraphStyleAt(0).blockType)
        assertEquals(RichBlockType.CHECK_OFF, vm.state.richDoc.paragraphStyleAt(1).blockType)
        assertEquals(RichBlockType.CHECK_OFF, vm.state.richDoc.paragraphStyleAt(2).blockType)
    }

    @Test
    fun checklistLimitAndTagValidation_enforced() = runTest {
        val vm = createVm()
        repeat(Sanitizer.MAX_CHECKLIST_ITEMS) { vm.addItem() }
        assertEquals(Sanitizer.MAX_CHECKLIST_ITEMS, vm.state.items.size)

        vm.addItem()
        assertEquals(
            UiText.res(R.string.editor_error_item_limit, Sanitizer.MAX_CHECKLIST_ITEMS),
            vm.state.message,
        )
        vm.clearMessage()
        assertNull(vm.state.message)

        vm.addTag("Work")
        vm.addTag("work")
        vm.addTag("   ")
        assertEquals(listOf("Work"), vm.state.tags)
        vm.removeTag("Work")
        assertTrue(vm.state.tags.isEmpty())
    }

    @Test
    fun save_persistsNoteAndSchedulesReminder_andSkipsEmptyNewNote() = runTest {
        val emptyVm = createVm()
        emptyVm.save()
        Thread.sleep(50)
        assertEquals(0L, emptyVm.state.id)

        val vm = createVm()
        val future = System.currentTimeMillis() + 60_000L
        vm.setTitle("Họp nhóm")
        vm.setBody("Chuẩn bị slide")
        vm.setColor(99)
        vm.addTag("team")
        vm.togglePinned()
        vm.toggleFavorite()
        vm.setReminder(future)
        vm.save()

        val id = awaitState(vm) { it.id > 0L }.id
        assertTrue(id > 0L)
        val stored = repository.getNote(id)
        assertNotNull(stored)
        assertEquals("Họp nhóm", stored!!.note.title)
        assertEquals("Chuẩn bị slide", stored.note.body)
        assertEquals(EditorViewModel.COLOR_COUNT - 1, stored.note.color)
        assertTrue(stored.note.pinned)
        assertTrue(stored.note.favorite)
        assertEquals(listOf("team"), stored.tags.map { it.name })

        val workInfos = WorkManager.getInstance(context).getWorkInfosForUniqueWork("reminder-note-$id").get()
        assertEquals(WorkInfo.State.ENQUEUED, workInfos.single().state)
    }

    @Test
    fun lockUnlockAndRemoveLock_encryptsContentAndBlocksEditsWhileHidden() = runTest {
        val vm = createVm()
        vm.setTitle("Secret")
        vm.setBody("Top secret body")
        vm.lockNote()

        assertTrue(vm.state.locked)
        assertTrue(vm.state.contentHidden)
        assertEquals("", vm.state.body)

        vm.setTitle("Should ignore")
        vm.setBody("Should ignore")
        assertEquals("Secret", vm.state.title)
        assertEquals("", vm.state.body)

        vm.save()
        val id = awaitState(vm) { it.id > 0L }.id
        assertTrue(id > 0L)
        val stored = repository.getNote(id)!!.note
        assertTrue(stored.locked)
        assertTrue(stored.body.startsWith("fake:"))
        assertFalse(stored.body.contains("Top secret body"))
        assertFalse(stored.searchKey.contains("top secret"))

        // Reload locked note into a new VM
        val reloaded = createVm(id)
        awaitState(reloaded) { it.loaded }
        assertTrue(reloaded.state.contentHidden)
        assertEquals("", reloaded.state.body)

        crypto.failDecrypt = true
        reloaded.unlockNote()
        assertEquals(UiText.res(R.string.editor_error_decrypt), reloaded.state.message)
        assertTrue(reloaded.state.contentHidden)

        crypto.failDecrypt = false
        reloaded.unlockNote()
        assertFalse(reloaded.state.contentHidden)
        assertEquals("Top secret body", reloaded.state.body)

        reloaded.removeLock()
        assertFalse(reloaded.state.locked)
        assertTrue(reloaded.state.unlocked)
    }
}
