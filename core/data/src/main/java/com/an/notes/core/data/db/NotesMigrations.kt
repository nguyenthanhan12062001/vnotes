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

    /**
     * v1 -> v2: thêm cột `searchKey` (khoá tìm kiếm không dấu) và dựng lại giá trị
     * cho các ghi chú đã có.
     *
     * Việc dựng lại làm trong Kotlin (không phải SQL) vì cần chuẩn hoá Unicode
     * (bỏ dấu tiếng Việt) — SQLite không làm được việc đó một cách tin cậy.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE notes ADD COLUMN searchKey TEXT NOT NULL DEFAULT ''")
            backfillSearchKeys(db)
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
