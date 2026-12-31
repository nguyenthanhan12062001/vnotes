package com.an.notes.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        NoteEntity::class,
        TagEntity::class,
        NoteTagCrossRef::class,
        NoteRevisionEntity::class,
        NoteTemplateEntity::class,
        NotebookEntity::class,
        NoteSearchFtsEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class NotesDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun tagDao(): TagDao
    abstract fun revisionDao(): NoteRevisionDao
    abstract fun templateDao(): NoteTemplateDao
    abstract fun notebookDao(): NotebookDao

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
                .addMigrations(
                    NotesMigrations.MIGRATION_1_2,
                    NotesMigrations.MIGRATION_2_3,
                    NotesMigrations.MIGRATION_3_4,
                    NotesMigrations.MIGRATION_4_5,
                    NotesMigrations.MIGRATION_5_6,
                )
                .build()
    }
}
