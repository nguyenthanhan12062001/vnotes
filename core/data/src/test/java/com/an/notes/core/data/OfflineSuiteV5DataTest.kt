package com.an.notes.core.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.an.notes.core.data.db.NotesMigrations
import com.an.notes.core.data.settings.SettingsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfflineSuiteV5DataTest {

    @Test
    fun migrate_4_to_5_addsDecorationColumnsAndNotebooksTable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_4_5_${System.nanoTime()}.db"
        val callback = object : SupportSQLiteOpenHelper.Callback(4) {
            override fun onCreate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `checklist` TEXT NOT NULL,
                        `color` INTEGER NOT NULL,
                        `fontKey` TEXT NOT NULL DEFAULT '',
                        `notebook` TEXT NOT NULL DEFAULT '',
                        `attachmentsJson` TEXT NOT NULL DEFAULT '[]',
                        `tablesJson` TEXT NOT NULL DEFAULT '[]',
                        `pinned` INTEGER NOT NULL,
                        `favorite` INTEGER NOT NULL,
                        `archived` INTEGER NOT NULL,
                        `trashed` INTEGER NOT NULL,
                        `trashedAt` INTEGER,
                        `locked` INTEGER NOT NULL,
                        `reminderAt` INTEGER,
                        `reminderRepeat` TEXT NOT NULL DEFAULT 'NONE',
                        `searchKey` TEXT NOT NULL DEFAULT '',
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }

            override fun onUpgrade(database: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build(),
        )
        try {
            val db = helper.writableDatabase
            db.execSQL(
                "INSERT INTO notes (title, body, type, checklist, color, pinned, favorite, archived, trashed, locked, createdAt, updatedAt) " +
                    "VALUES ('Giữ nguyên', 'Nội dung cũ', 'text', '[]', 2, 1, 0, 0, 0, 0, 1000, 2000)",
            )

            NotesMigrations.MIGRATION_4_5.migrate(db)

            db.query("SELECT title, bookmarkColor, washiTape, sticker FROM notes").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals("Giữ nguyên", c.getString(0))
                assertEquals(0, c.getInt(1))
                assertEquals(0, c.getInt(2))
                assertEquals("", c.getString(3))
            }

            db.execSQL(
                "INSERT INTO notebooks (name, coverColor, coverStyle, spineLabel) VALUES ('Công việc', 4, 'LINEN', '2026')",
            )
            db.query("SELECT coverColor, coverStyle, spineLabel FROM notebooks WHERE name = 'Công việc'").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals(4, c.getInt(0))
                assertEquals("LINEN", c.getString(1))
                assertEquals("2026", c.getString(2))
            }
        } finally {
            helper.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun settingsStore_persistsPageFlipSound() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        assertTrue(store.pageFlipSound.value)
        store.setPageFlipSound(false)
        assertFalse(SettingsStore(context).pageFlipSound.value)
    }
}
