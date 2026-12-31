package com.an.notes.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.an.notes.core.common.model.NoteSummaryExtractor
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

    /** v5 -> v6: cột tóm tắt tính sẵn (0 JSON parse khi cuộn) + chỉ mục tìm kiếm toàn văn FTS4. */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE notes ADD COLUMN previewText TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE notes ADD COLUMN firstAttachmentPath TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE notes ADD COLUMN attachmentCount INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE notes ADD COLUMN audioCount INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE notes ADD COLUMN tableCount INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE notes ADD COLUMN checklistDone INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE notes ADD COLUMN checklistTotal INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE notes ADD COLUMN wordCount INTEGER NOT NULL DEFAULT 0")

            backfillSummaryColumns(db)

            db.execSQL(
                "CREATE VIRTUAL TABLE IF NOT EXISTS `notes_fts` USING FTS4(" +
                    "`title` TEXT NOT NULL, `searchKey` TEXT NOT NULL, `notebook` TEXT NOT NULL, content=`notes`)",
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_BEFORE_UPDATE BEFORE UPDATE ON `notes` " +
                    "BEGIN DELETE FROM `notes_fts` WHERE `docid`=OLD.`rowid`; END",
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_BEFORE_DELETE BEFORE DELETE ON `notes` " +
                    "BEGIN DELETE FROM `notes_fts` WHERE `docid`=OLD.`rowid`; END",
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_AFTER_UPDATE AFTER UPDATE ON `notes` " +
                    "BEGIN INSERT INTO `notes_fts`(`docid`, `title`, `searchKey`, `notebook`) " +
                    "VALUES (NEW.`rowid`, NEW.`title`, NEW.`searchKey`, NEW.`notebook`); END",
            )
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_AFTER_INSERT AFTER INSERT ON `notes` " +
                    "BEGIN INSERT INTO `notes_fts`(`docid`, `title`, `searchKey`, `notebook`) " +
                    "VALUES (NEW.`rowid`, NEW.`title`, NEW.`searchKey`, NEW.`notebook`); END",
            )
            db.execSQL("INSERT INTO `notes_fts`(`notes_fts`) VALUES('rebuild')")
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

    private fun backfillSummaryColumns(db: SupportSQLiteDatabase) {
        val updates = ArrayList<Pair<Long, com.an.notes.core.common.model.NoteSummary>>()
        db.query("SELECT id, title, body, type, checklist, attachmentsJson, tablesJson, locked FROM notes").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val title = cursor.getString(1) ?: ""
                val body = cursor.getString(2) ?: ""
                val type = cursor.getString(3) ?: NoteEntity.TYPE_TEXT
                val checklist = cursor.getString(4) ?: "[]"
                val attachments = cursor.getString(5) ?: "[]"
                val tables = cursor.getString(6) ?: "[]"
                val locked = cursor.getInt(7) != 0
                val summary = NoteSummaryExtractor.extract(
                    title = title,
                    body = body,
                    isChecklist = type == NoteEntity.TYPE_CHECKLIST,
                    checklistJson = checklist,
                    attachmentsJson = attachments,
                    tablesJson = tables,
                    locked = locked,
                )
                updates += id to summary
            }
        }
        for ((id, s) in updates) {
            db.execSQL(
                "UPDATE notes SET previewText = ?, firstAttachmentPath = ?, attachmentCount = ?, " +
                    "audioCount = ?, tableCount = ?, checklistDone = ?, checklistTotal = ?, wordCount = ? WHERE id = ?",
                arrayOf<Any?>(
                    s.previewText,
                    s.firstAttachmentPath,
                    s.attachmentCount,
                    s.audioCount,
                    s.tableCount,
                    s.checklistDone,
                    s.checklistTotal,
                    s.wordCount,
                    id,
                ),
            )
        }
    }
}
