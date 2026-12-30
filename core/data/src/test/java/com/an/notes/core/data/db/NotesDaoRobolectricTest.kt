package com.an.notes.core.data.db

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

/**
 * Test DAO chạy trên JVM bằng Robolectric (không cần thiết bị/emulator).
 *
 * Mục đích: khoá hành vi của schema v2 (cột searchKey, cờ trashed/pinned/archived)
 * để lần đổi schema sau không âm thầm làm hỏng truy vấn.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotesDaoRobolectricTest {

    private lateinit var db: NotesDatabase
    private lateinit var noteDao: NoteDao
    private lateinit var tagDao: TagDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        noteDao = db.noteDao()
        tagDao = db.tagDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun insertNote(title: String, body: String, searchKey: String): Long =
        noteDao.insert(
            NoteEntity(title = title, body = body, searchKey = searchKey),
        )

    @Test
    fun insert_thenObserveAll_returnsStoredNote() = runBlocking {
        val id = insertNote("Ghi chú", "Nội dung", "ghi chu noi dung")

        val rows = noteDao.observeAll().first()

        assertEquals(1, rows.size)
        assertEquals(id, rows.first().note.id)
        assertEquals("ghi chu noi dung", rows.first().note.searchKey)
        assertTrue(rows.first().tags.isEmpty())
    }

    @Test
    fun getById_returnsNullForMissingId() = runBlocking {
        assertNull(noteDao.getById(9_999L))
    }

    @Test
    fun moveToTrash_setsFlagsAndCounts() = runBlocking {
        val id = insertNote("A", "B", "a b")
        noteDao.setPinned(id, true, 500L)

        noteDao.moveToTrash(id, 1_000L)

        val row = noteDao.getById(id)
        assertNotNull(row)
        assertTrue(row!!.note.trashed)
        assertEquals(1_000L, row.note.trashedAt)
        assertFalse(row.note.pinned)
        assertNull(row.note.reminderAt)
        assertEquals(1, noteDao.trashCount())
    }

    @Test
    fun restoreFromTrash_clearsFlags() = runBlocking {
        val id = insertNote("A", "B", "a b")
        noteDao.moveToTrash(id, 1_000L)

        noteDao.restoreFromTrash(id, 2_000L)

        val row = noteDao.getById(id)!!
        assertFalse(row.note.trashed)
        assertNull(row.note.trashedAt)
        assertEquals(0, noteDao.trashCount())
    }

    @Test
    fun deleteAllTrashed_removesOnlyTrashedNotes() = runBlocking {
        val keep = insertNote("Keep", "", "keep")
        val drop = insertNote("Drop", "", "drop")
        noteDao.moveToTrash(drop, 1_000L)

        noteDao.deleteAllTrashed()

        assertNotNull(noteDao.getById(keep))
        assertNull(noteDao.getById(drop))
    }

    @Test
    fun setPinnedAndFavorite_updateFlags() = runBlocking {
        val id = insertNote("A", "B", "a b")

        noteDao.setPinned(id, true, 100L)
        noteDao.setFavorite(id, true, 200L)
        noteDao.setArchived(id, true, 300L)

        val note = noteDao.getById(id)!!.note
        assertTrue(note.pinned)
        assertTrue(note.favorite)
        assertTrue(note.archived)
        assertEquals(300L, note.updatedAt)
    }

    @Test
    fun updateSearchKey_persistsNormalizedKey() = runBlocking {
        val id = insertNote("Tạm", "", "")

        noteDao.updateSearchKey(id, "tam")

        assertEquals("tam", noteDao.getById(id)!!.note.searchKey)
    }

    @Test
    fun rowsForSearchKey_returnsRawColumns() = runBlocking {
        val id = insertNote("Tiêu đề", "Nội dung", "")

        val rows = noteDao.rowsForSearchKey()

        assertEquals(1, rows.size)
        assertEquals(id, rows.first().id)
        assertEquals("Tiêu đề", rows.first().title)
        assertEquals("Nội dung", rows.first().body)
        assertFalse(rows.first().locked)
    }

    @Test
    fun snapshotForExport_skipsTrashedAndArchived() = runBlocking {
        insertNote("Active", "", "active")
        val archived = insertNote("Archived", "", "archived")
        val trashed = insertNote("Trashed", "", "trashed")
        noteDao.setArchived(archived, true, 100L)
        noteDao.moveToTrash(trashed, 100L)

        val snapshot = noteDao.snapshotForExport()

        assertEquals(listOf("Active"), snapshot.map { it.title })
    }

    @Test
    fun tags_areLinkedAndReturnedWithNote() = runBlocking {
        val noteId = insertNote("Có thẻ", "", "co the")
        val tagId = tagDao.insert(TagEntity(name = "công việc"))
        tagDao.link(NoteTagCrossRef(noteId = noteId, tagId = tagId))

        val row = noteDao.getById(noteId)!!

        assertEquals(listOf("công việc"), row.tags.map { it.name })
    }

    @Test
    fun deleteOrphans_removesUnusedTags() = runBlocking {
        val tagId = tagDao.insert(TagEntity(name = "mồ côi"))
        tagDao.deleteOrphans()

        assertNull(tagDao.findId("mồ côi"))
        assertNotNull(tagId)
    }
}
