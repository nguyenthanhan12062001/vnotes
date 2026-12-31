package com.an.notes.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.data.db.NotesDatabase
import com.an.notes.core.data.repository.NotesRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotesRepositoryQuickMergeRobolectricTest {

    private lateinit var db: NotesDatabase
    private lateinit var repo: NotesRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NotesDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = NotesRepository(
            database = db,
            noteDao = db.noteDao(),
            tagDao = db.tagDao(),
            revisionDao = db.revisionDao(),
            templateDao = db.templateDao(),
            notebookDao = db.notebookDao(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun toggleChecklistItem_updatesSummaryColumns() = runBlocking {
        val id = repo.quickCreateNote(
            title = "Shopping",
            isChecklist = true,
            checklistItems = listOf(
                ChecklistItem("a", "Milk", false),
                ChecklistItem("b", "Eggs", false),
            ),
        )
        val updated = repo.toggleChecklistItem(id, "a")
        assertNotNull(updated)
        assertEquals(1, updated!!.checklistDone)
        assertEquals(2, updated.checklistTotal)
    }

    @Test
    fun mergeNotes_combinesContentChecklistsAndTagsWithoutDeletingOriginals() = runBlocking {
        val id1 = repo.quickCreateNote(
            title = "Part 1",
            body = "Alpha text",
            notebook = "Work",
            tags = listOf("alpha"),
        )
        val id2 = repo.quickCreateNote(
            title = "Part 2",
            isChecklist = true,
            checklistItems = listOf(ChecklistItem("1", "Finish task", false)),
            tags = listOf("beta"),
        )
        val mergedId = repo.mergeNotes(setOf(id1, id2), "Merged Summary", "Untitled")
        assertNotNull(mergedId)
        val merged = repo.getNote(mergedId!!)!!
        assertEquals("Merged Summary", merged.note.title)
        assertEquals("Work", merged.note.notebook)
        assertTrue(merged.note.body.contains("Alpha text"))
        assertEquals(1, merged.note.checklistTotal)
        assertEquals(setOf("alpha", "beta"), merged.tags.map { it.name }.toSet())
    }
}
