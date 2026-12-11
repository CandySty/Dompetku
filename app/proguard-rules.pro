# DompetKu ProGuard Rules
-keepattributes *Annotation*
-keepclassmembers class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class com.dompetku.data.entity.** { *; }
