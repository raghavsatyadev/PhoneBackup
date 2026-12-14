# Desktop release: ProGuard shrinks and optimizes (no obfuscation, see build.gradle.kts), on
# top of Compose's default rules. Unlike R8 on Android it does not read the libraries' own rules,
# so libraries that load classes by name, through ServiceLoader or from native code are kept whole.

# --- Our code: Koin and kotlinx.serialization reach parts of it by name. ---
-keep class io.github.raghavsatyadev.phonebackup.** { *; }
# AppKit (diagnostics, settings, desktop window/tray): JNA Win32 structures and callbacks by reflection.
-keep class io.github.raghavsatyadev.appkit.** { *; }

# --- Native code calls back into these. JNA maps interfaces to DLL functions by reflection. ---
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class org.jetbrains.skiko.** { *; }
-keep class org.jetbrains.skia.** { *; }

# --- Shrinking drops interfaces that default methods call through (VerifyError in JobSupport). ---
-keep class kotlinx.coroutines.** { *; }
-keep class kotlinx.datetime.** { *; }
-keep class kotlinx.collections.immutable.** { *; }

# --- Optimization must not touch what finds ViewModels and navigation entries by reflection. ---
-keep class androidx.lifecycle.** { *; }
-keep class androidx.navigation3.** { *; }
-keep class androidx.navigationevent.** { *; }

# --- Loaded by name or through ServiceLoader. ---
-keep class io.ktor.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class kotlinx.io.** { *; }
-keep class org.slf4j.** { *; }
-keep class org.koin.** { *; }
# Coil finds fetchers and decoders through ServiceLoader and its own registry; shrunk, images stay blank.
-keep class coil3.** { *; }

# --- kotlinx.serialization: serializers are found through the companion's serializer(). ---
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, RuntimeVisibleAnnotations
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    static ** Companion;
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class **$$serializer { *; }
-keep class kotlinx.serialization.** { *; }

# --- Optional parts of libraries the app never reaches (Android, GraalVM, Conscrypt). ---
-dontwarn io.ktor.**
-dontwarn okhttp3.**
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
-dontwarn org.graalvm.**
-dontwarn com.oracle.svm.**
-dontwarn com.sun.jna.**
-dontwarn java.lang.management.**
-dontwarn java.lang.invoke.**
