# Keep Room entities and generated database classes
-keep class com.fleur.store.data.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keepclassmembers class * extends androidx.room.RoomDatabase { <init>(); }
-keepattributes Signature, *Annotation*

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**

# WorkManager instantiates workers by name
-keep class com.fleur.store.work.** { *; }
-keep class com.fleur.store.install.** { *; }
-keep class com.fleur.store.widget.** { *; }
