# LifeLoop Release R8 / ProGuard rules

# Preserve all enum constants and fields (required by Moshi EnumJsonAdapter)
-keep enum com.example.domain.model.** { *; }
-keepclassmembers enum * {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve Moshi KSP generated adapters, @JsonClass models, and Kotlin synthetic default constructors
-keep class kotlin.jvm.internal.DefaultConstructorMarker { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class com.example.domain.model.** { *; }
-keep class *JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}
-keepclassmembers class * {
    @com.squareup.moshi.FromJson *;
    @com.squareup.moshi.ToJson *;
}

# Room Database, Entities, and DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.example.data.local.** { *; }

# Strip kotlin-reflect warnings when using Moshi KSP codegen
-dontwarn kotlin.reflect.**
-dontwarn com.squareup.moshi.kotlin.reflect.**
