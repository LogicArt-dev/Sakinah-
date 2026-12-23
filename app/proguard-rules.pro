# Keep Hilt-generated code
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.internal.managers.** { *; }

# Keep Room entities + DAOs (Room reflection)
-keep class com.logicart.sakinah.core.data.db.** { *; }
-keep @androidx.room.Entity class * { *; }

# Keep Kotlinx Serialization (JSON parsing)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.logicart.sakinah.**$$serializer { *; }
-keepclassmembers class com.logicart.sakinah.** {
    *** Companion;
}
-keepclasseswithmembers class com.logicart.sakinah.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Adhan library (uses reflection internally)
-keep class com.batoulapps.adhan.** { *; }

# Keep WorkManager
-keep class androidx.work.** { *; }

# Keep BroadcastReceivers referenced from Manifest
-keep class com.logicart.sakinah.core.notifications.** { *; }
-keep class com.logicart.sakinah.core.widget.** { *; }
