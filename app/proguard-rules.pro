# LifeLoop Release R8 / ProGuard rules
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Moshi KSP generated adapters
-keepclassmembers class com.example.domain.model.* {
    public <init>(...);
}
-keep class com.example.domain.model.*JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}

# Room entities
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class com.example.data.local.** { *; }

# Keep version metadata safe & strip kotlin-reflect warnings when using Moshi codegen
-dontwarn kotlin.reflect.**
-dontwarn com.squareup.moshi.kotlin.reflect.**
