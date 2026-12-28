# LifeOs / Reclaim release hardening (PR-6.2)
# Keep Room entities and DAOs so reflection-free Room generated code and schema validation work.
-keep class com.steffy.reclaim.database.** { *; }
-keep class com.steffy.reclaim.database.ReclaimDatabase_Impl { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep navigation route models and ViewModel factories (reflection-based ViewModelProvider).
-keep class com.steffy.reclaim.navigation.** { *; }
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class * implements androidx.lifecycle.ViewModelProvider$Factory { *; }
-keep class com.steffy.reclaim.coach.** { *; }
-keep class com.steffy.reclaim.feature.**.**Factory { *; }

# Keep org.json usage (backup serialization).
-keep class org.json.** { *; }

# Keep Kotlin metadata / coroutines internals used by Room and Compose.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions, SourceFile, LineNumberTable
-keepclassmembers class kotlinx.coroutines.** { volatile <fields>; }
-keep class kotlin.Metadata { *; }

# Compose runtime reflection safety.
-dontwarn androidx.compose.**
-dontwarn kotlinx.coroutines.**
-dontwarn org.jetbrains.annotations.**

# Keep content provider authority metadata.
-keep class androidx.core.content.FileProvider { *; }
