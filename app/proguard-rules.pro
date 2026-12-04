# ---------------------------------------------------------------------------
# 2027 New Year Countdown - R8 rules
#
# Keep this file intentionally small. The Google Mobile Ads SDK, UMP SDK,
# Media3, DataStore and Compose all ship their own consumer ProGuard rules.
# Only add a rule here when a real reflection/JS bridge requirement exists.
# ---------------------------------------------------------------------------

# Readable crash reports without leaking source paths.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Our model/data classes are only used directly from Kotlin - no keep rules
# needed. Compose runtime is handled by its consumer rules.

# ExoPlayer's default renderers are created via reflection from
# androidx.media3.exoplayer.DefaultRenderersFactory. The Media3 consumer rules
# cover the public API; this keeps the concrete renderer/extractor classes that
# are referenced by name in the library's own reflective lookup.
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.extractor.** { *; }

# Google Mobile Ads creates some mediation adapters reflectively. The SDK's
# bundled rules already keep the public surface; suppress warnings for
# optional mediation adapters that are not bundled with this app.
-dontwarn com.google.android.gms.ads.**
-dontwarn com.google.android.ump.**

# ---------------------------------------------------------------------------
# AndroidX WorkManager + Room database.
# WorkManager uses a Room database. Room loads the generated implementation
# class (WorkDatabase_Impl) and its entity/type-converter classes by name via
# reflection, so R8 shrinks them away and androidx.startup.InitializationProvider
# crashes on launch in release builds. Keep them explicitly by name.
# ---------------------------------------------------------------------------
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keepnames class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class androidx.work.impl.model.** { *; }
-keepnames class androidx.work.impl.model.** { *; }
-keep class androidx.room.RoomDatabase { *; }
-keepnames class androidx.room.RoomDatabase { *; }
-dontwarn androidx.work.**
-dontwarn androidx.room.**
