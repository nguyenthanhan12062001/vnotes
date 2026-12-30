package com.an.notes.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NoteEntity::class, TagEntity::class, NoteTagCrossRef::class],
    version = 2,
    exportSchema = true,
)
abstract class NotesDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun tagDao(): TagDao

    companion object {
        private const val DB_NAME = "vnotes.db"

        @Volatile
        private var instance: NotesDatabase? = null

        fun getInstance(context: Context): NotesDatabase {
            val appContext = context.applicationContext
            return instance ?: synchronized(this) {
                instance ?: build(appContext).also { instance = it }
            }
        }

        /** Tách riêng để test (Robolectric) dùng cùng cấu hình migration với app. */
        fun build(context: Context, name: String = DB_NAME): NotesDatabase =
            Room.databaseBuilder(context.applicationContext, NotesDatabase::class.java, name)
                // Không bật fallbackToDestructiveMigration: dữ liệu người dùng phải
                // được migrate có kiểm soát khi tăng version.
                .addMigrations(NotesMigrations.MIGRATION_1_2)
                .build()
    }
}
