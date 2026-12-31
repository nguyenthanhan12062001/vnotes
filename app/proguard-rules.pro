# Thuộc tính & stack trace sạch (ẩn đường dẫn máy build nhưng giữ số dòng để giải mã qua mapping.txt).
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# Giữ serializer của kotlinx-serialization (reflection qua Companion / generated $$serializer) trên toàn dự án.
-dontnote kotlinx.serialization.**

-if @kotlinx.serialization.Serializable class com.an.notes.**
-keepclassmembers class <1> {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class com.an.notes.**
-keep class <1>$$serializer {
    <fields>;
    <methods>;
}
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

# Application, Activity, WorkManager, BroadcastReceiver, TileService & AppWidgets khởi tạo qua tên lớp.
-keep class com.an.notes.NotesApp { <init>(); }
-keep class com.an.notes.MainActivity { <init>(); }
-keep class com.an.notes.reminder.ReminderWorker { <init>(...); }
-keep class com.an.notes.worker.MaintenanceWorker { <init>(...); }
-keep class com.an.notes.reminder.ReminderActionReceiver { <init>(); }
-keep class com.an.notes.quick.QuickNoteTileService { <init>(); }
-keep class com.an.notes.widget.VNotesWidgetProvider { <init>(); }
-keep class com.an.notes.widget.StickyNoteWidgetProvider { <init>(); }
-keep class com.an.notes.widget.StickyWidgetConfigActivity { *; }
-keep class com.an.notes.widget.ChecklistWidgetProvider { <init>(); }
-keep class com.an.notes.widget.StreakWidgetProvider { <init>(); }

# Room database & lớp sinh tự động *_Impl.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class com.an.notes.core.data.db.*_Impl { <init>(...); }

# Không in log mức thấp ở bản release để tránh rò rỉ dữ liệu vào logcat.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
