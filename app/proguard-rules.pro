# Keep Supabase and Kotlin serialization models.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.sikoro.messengerpro.**$$serializer { *; }
-keepclassmembers class com.sikoro.messengerpro.** {
    *** Companion;
}
-keepclasseswithmembers class com.sikoro.messengerpro.** {
    kotlinx.serialization.KSerializer serializer(...);
}
