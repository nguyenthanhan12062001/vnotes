package com.an.notes.core.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Kiểm thử migration v1 -> v2 của NotesDatabase bằng Robolectric.
 * Đảm bảo cột searchKey được thêm đúng, chuẩn hoá bỏ dấu tiếng Việt,
 * và tuyệt đối không đưa ciphertext của ghi chú đang khoá vào searchKey.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotesMigrationRobolectricTest {

    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var db: SupportSQLiteDatabase
    private lateinit var dbName: String
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbName = "migration_test_${System.nanoTime()}.db"
        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(database: SupportSQLiteDatabase) {
                // Schema v1: không có cột searchKey.
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `checklist` TEXT NOT NULL,
                        `color` INTEGER NOT NULL,
                        `pinned` INTEGER NOT NULL,
                        `favorite` INTEGER NOT NULL,
                        `archived` INTEGER NOT NULL,
                        `trashed` INTEGER NOT NULL,
                        `trashedAt` INTEGER,
                        `locked` INTEGER NOT NULL,
                        `reminderAt` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }

            override fun onUpgrade(database: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build(),
        )
        db = helper.writableDatabase
    }

    @After
    fun tearDown() {
        helper.close()
        context.deleteDatabase(dbName)
    }

    private fun insertV1Note(title: String, body: String, locked: Int) {
        db.execSQL(
            """
            INSERT INTO notes (title, body, type, checklist, color, pinned, favorite, archived, trashed, trashedAt, locked, reminderAt, createdAt, updatedAt)
            VALUES (?, ?, 'text', '[]', 0, 0, 0, 0, 0, NULL, ?, NULL, 1000, 1000)
            """.trimIndent(),
            arrayOf<Any>(title, body, locked),
        )
    }

    @Test
    fun migrate_1_to_2_addsSearchKeyAndBackfillsUnlockedNotesOnly() {
        insertV1Note("Ghi chú Đi học", "Tiếng Việt có dấu", locked = 0)
        insertV1Note("Bí mật", "v1:ivdata:supersecretciphertext", locked = 1)

        NotesMigrations.MIGRATION_1_2.migrate(db)

        db.query("SELECT title, searchKey, locked FROM notes ORDER BY id ASC").use { cursor ->
            assertEquals(2, cursor.count)

            cursor.moveToFirst()
            assertEquals("Ghi chú Đi học", cursor.getString(0))
            assertEquals("ghi chu di hoc tieng viet co dau", cursor.getString(1))
            assertEquals(0, cursor.getInt(2))

            cursor.moveToNext()
            assertEquals("Bí mật", cursor.getString(0))
            assertEquals("bi mat", cursor.getString(1))
            assertFalse(cursor.getString(1).contains("ciphertext"))
            assertEquals(1, cursor.getInt(2))
        }
    }
}
