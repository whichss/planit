# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-dontwarn retrofit2.**

# Gson
-keep class com.google.gson.** { *; }
-keep class com.planit.app.api.GeminiRequest { *; }
-keep class com.planit.app.api.GeminiRequest$* { *; }
-keep class com.planit.app.api.GeminiResponse { *; }
-keep class com.planit.app.api.GeminiResponse$* { *; }

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Model classes (used by Gson serialization)
-keep class com.planit.app.model.** { *; }

# Keep line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
