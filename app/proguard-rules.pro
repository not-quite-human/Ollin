# Release R8 rules. Keep entries scoped to libraries that load or reflect on classes at runtime.
# The debug build is not minified; verify changes with `./gradlew :app:assembleRelease`.

# Readable stack traces and metadata needed by serialization, Hilt and Room.
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ---- kotlinx.serialization ------------------------------------------------
# Generated serializers for @Serializable classes: typed navigation routes, limits.json and
# connector payloads. Serializers are looked up through the generated Companion.
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.ollin.**$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class **$WhenMappings {
    *;
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ---- Hilt / Dagger --------------------------------------------------------
# Hilt looks up generated components, entry points and view models by their class names.
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * implements dagger.hilt.internal.GeneratedComponent { *; }
-keep @dagger.hilt.EntryPoint interface * { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }
-keepclassmembers class * {
    @javax.inject.Inject <init>(...);
    @javax.inject.Inject <fields>;
    @javax.inject.Inject <methods>;
    @dagger.assisted.AssistedInject <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# ---- Room -----------------------------------------------------------------
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# ---- WorkManager + Hilt worker factory -----------------------------------
-keep @androidx.hilt.work.HiltWorker class * { *; }
-keep class * extends androidx.work.ListenableWorker { <init>(...); }

# ---- Glance widget --------------------------------------------------------
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }

# ---- Tink + Android Keystore ---------------------------------------------
# Tink registers key managers and primitives by type URL; keep the catalog and key classes.
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.errorprone.annotations.**

# ---- Ktor / OkHttp --------------------------------------------------------
# Optional TLS providers and logging backends referenced by OkHttp/Ktor but not bundled.
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
