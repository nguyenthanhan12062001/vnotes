# Giữ serializer của kotlinx-serialization (reflection qua generated serializer).
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class com.an.notes.core.common.model.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.an.notes.core.common.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keepclassmembers class com.an.notes.core.common.rich.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.an.notes.core.common.rich.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# WorkManager, TileService & AppWidgets khởi tạo bằng reflection qua tên lớp.
-keep class com.an.notes.reminder.ReminderWorker { <init>(...); }
-keep class com.an.notes.widget.VNotesWidgetProvider { <init>(); }
-keep class com.an.notes.widget.StickyNoteWidgetProvider { <init>(); }
-keep class com.an.notes.widget.StickyWidgetConfigActivity { *; }
-keep class com.an.notes.widget.ChecklistWidgetProvider { <init>(); }
-keep class com.an.notes.quick.QuickNoteTileService { <init>(); }

# Room generated implementations.
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# Không in log mức thấp ở bản release để tránh rò rỉ dữ liệu vào logcat.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
