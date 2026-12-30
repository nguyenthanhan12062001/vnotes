package com.an.notes.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [NoteEntity::class, TagEntity::class, NoteTagCrossRef::class],
    version = 1,
    exportSchema = false,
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
                instance ?: Room.databaseBuilder(appContext, NotesDatabase::class.java, DB_NAME)
                    // Không bật fallbackToDestructiveMigration: dữ liệu người dùng phải
                    // được migrate có kiểm soát khi tăng version.
                    .build()
                    .also { instance = it }
            }
        }
    }
}
