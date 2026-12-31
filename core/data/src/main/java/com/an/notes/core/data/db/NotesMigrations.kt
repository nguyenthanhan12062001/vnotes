package com.an.notes.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.an.notes.core.common.text.SearchKey

/**
 * Migration schema database.
 *
 * Nguyên tắc: không dùng fallbackToDestructiveMigration; mọi thay đổi schema
 * phải có migration tường minh và giữ nguyên dữ liệu người dùng.
 */
object NotesMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE notes ADD COLUMN searchKey TEXT NOT NULL DEFAULT ''")
            backfillSearchKeys(db)
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE notes ADD COLUMN fontKey TEXT NOT NULL DEFAULT ''")
        }
    }

    /** v3 -> v4: sổ tay, đính kèm cục bộ, bảng kẻ ô, nhắc hẹn lặp, lịch sử phiên bản & mẫu ghi chú. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE notes ADD COLUMN notebook TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE notes ADD COLUMN attachmentsJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE notes ADD COLUMN tablesJson TEXT NOT NULL DEFAULT '[]'")
            db.execSQL("ALTER TABLE notes ADD COLUMN reminderRepeat TEXT NOT NULL DEFAULT 'NONE'")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `note_revisions` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`noteId` INTEGER NOT NULL, " +
                    "`title` TEXT NOT NULL DEFAULT '', " +
                    "`body` TEXT NOT NULL DEFAULT '', " +
                    "`checklist` TEXT NOT NULL DEFAULT '[]', " +
                    "`tablesJson` TEXT NOT NULL DEFAULT '[]', " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_revisions_noteId` ON `note_revisions` (`noteId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_revisions_createdAt` ON `note_revisions` (`createdAt`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `note_templates` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`title` TEXT NOT NULL DEFAULT '', " +
                    "`body` TEXT NOT NULL DEFAULT '', " +
                    "`type` TEXT NOT NULL DEFAULT 'text', " +
                    "`checklist` TEXT NOT NULL DEFAULT '[]', " +
                    "`tablesJson` TEXT NOT NULL DEFAULT '[]', " +
                    "`color` INTEGER NOT NULL DEFAULT 0, " +
                    "`fontKey` TEXT NOT NULL DEFAULT '', " +
                    "`createdAt` INTEGER NOT NULL)",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_templates_createdAt` ON `note_templates` (`createdAt`)")
        }
    }

    /** v4 -> v5: bìa sổ tay tùy chỉnh, dải bookmark, băng dính washi tape & sticker. */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE notes ADD COLUMN bookmarkColor INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE notes ADD COLUMN washiTape INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE notes ADD COLUMN sticker TEXT NOT NULL DEFAULT ''")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `notebooks` (" +
                    "`name` TEXT NOT NULL, " +
                    "`coverColor` INTEGER NOT NULL DEFAULT 0, " +
                    "`coverStyle` TEXT NOT NULL DEFAULT 'LEATHER', " +
                    "`spineLabel` TEXT NOT NULL DEFAULT '', " +
                    "PRIMARY KEY(`name`))",
            )
        }
    }

    private fun backfillSearchKeys(db: SupportSQLiteDatabase) {
        val updates = ArrayList<Pair<Long, String>>()
        db.query("SELECT id, title, body, locked FROM notes").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val title = cursor.getString(1) ?: ""
                val body = cursor.getString(2) ?: ""
                val locked = cursor.getInt(3) != 0
                updates += id to SearchKey.forNote(title, body, locked)
            }
        }
        for ((id, key) in updates) {
            db.execSQL("UPDATE notes SET searchKey = ? WHERE id = ?", arrayOf<Any?>(key, id))
        }
    }
}
