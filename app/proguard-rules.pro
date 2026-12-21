# Preserve generic signatures, inner class metadata, and annotations required by
# kotlinx.serialization, Room, Compose, and Coroutines.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# ---------------------------------------------------------------------------
# kotlinx.serialization (BackupPayload + Room @Serializable entities & enums)
# ---------------------------------------------------------------------------
-keep,includedescriptorclasses class com.lumina.schedule.domain.export.LuminaBackupPayload { *; }
-keep,includedescriptorclasses class com.lumina.schedule.domain.export.LuminaBackupPayload$* { *; }
-keep,includedescriptorclasses class com.lumina.schedule.domain.export.BackupCourseBundle { *; }
-keep,includedescriptorclasses class com.lumina.schedule.domain.export.BackupCourseBundle$* { *; }
-keep,includedescriptorclasses class com.lumina.schedule.data.local.entity.** { *; }

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.lumina.schedule.**$$serializer { *; }
-keepclassmembers class com.lumina.schedule.** {
    *** Companion;
}
-keepclasseswithmembers class com.lumina.schedule.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# ---------------------------------------------------------------------------
# Room Database & generated implementation
# ---------------------------------------------------------------------------
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.lumina.schedule.data.local.LuminaDatabase_Impl { *; }

# ---------------------------------------------------------------------------
# Jetpack Glance AppWidgets (instantiated by system AppWidgetManager)
# ---------------------------------------------------------------------------
-keep class com.lumina.schedule.widget.** { *; }

# ---------------------------------------------------------------------------
# JNI / native methods (libandroidx.graphics.path.so, libdatastore_shared_counter.so)
# ---------------------------------------------------------------------------
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
