# ─────────────────────────────────────────────────────────────
# BCS Guru — ProGuard / R8 Keep Rules
# ─────────────────────────────────────────────────────────────
# These rules prevent R8 from stripping or obfuscating classes
# that are accessed via reflection (Gson, SavedStateHandle,
# ViewModelProvider, etc.) to avoid NoSuchMethodError crashes.
# ─────────────────────────────────────────────────────────────

# ── Gson Model Classes ──────────────────────────────────────
# Gson deserializes all model classes via reflection — fields,
# constructors and the class itself must survive R8 minification.
# One wildcard keeps ALL model classes with class & field names intact.
# Gson relies on class identity for TypeToken resolution and instantiation,
# so class and field names must survive minification even with R8 full mode.
-keep class isr.offlineproject.bcsguru.model.** { *; }

# ── Gson & TypeToken (R8 full mode) ─────────────────────────
# R8 full mode strips generic signatures and merges anonymous subclasses unless
# explicitly matched by a -keep rule, causing `object : TypeToken<...>(){}` to
# throw "TypeToken must be created with a type argument".
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keep @interface com.google.gson.annotations.** { *; }
-keepclasseswithmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# ── ViewModel with SavedStateHandle ─────────────────────────
# SavedStateHandle is resolved reflectively. Keep the constructor
# and the factory explicitly (not covered by the model wildcard).
-keep class isr.offlineproject.bcsguru.viewmodel.QuestionViewModel {
    <init>(androidx.lifecycle.SavedStateHandle, isr.offlineproject.bcsguru.repository.QuestionRepository, isr.offlineproject.bcsguru.repository.SyllabusRepository, isr.offlineproject.bcsguru.repository.DailyDoseRepository);
}
-keep class isr.offlineproject.bcsguru.viewmodel.QuestionViewModelFactory

# ── Enums used in UIState & Gson ───────────────────────────
# Enums compared by name in UI state management or serialized via Gson.
-keep enum isr.offlineproject.bcsguru.** { *; }

# ── Inner / Non-model data classes accessed via Gson ───────
-keep class isr.offlineproject.bcsguru.repository.QuestionRepository$** { *; }
-keep class isr.offlineproject.bcsguru.viewmodel.ContinueReadingSession { *; }
-keep class isr.offlineproject.bcsguru.viewmodel.SearchFilters { *; }
-keep class isr.offlineproject.bcsguru.data.MathShortcutProgress { *; }
-keep class isr.offlineproject.bcsguru.data.LeaderboardEngine$** { *; }
-keep class isr.offlineproject.bcsguru.service.AppUpdateChecker$** { *; }
-keep class isr.offlineproject.bcsguru.service.MultiplayerManager$** { *; }

# ── WebView @JavascriptInterface ───────────────────────────
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# ── ZXing, CameraX & LaTeX Renderer ────────────────────────
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**
-keep class io.github.huarangmeng.** { *; }
-dontwarn io.github.huarangmeng.**

# ── @SerializedName & Reflection Metadata ──────────────────
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature

# ── sherpa-onnx TTS (JNI bindings) ─────────────────────────
# The com.k2fsa.sherpa.onnx package is a thin JNI wrapper — its classes must
# keep their exact names and members (native method tables and the Kotlin
# default-arg machinery depend on them). R8 must never strip or rename them.
-keep class com.k2fsa.sherpa.onnx.** { *; }
-keepnames class com.k2fsa.sherpa.onnx.**
-dontwarn com.k2fsa.sherpa.onnx.**

# ── BCS Guru TTS services ──────────────────────────────────
# InAppSherpaTts and TtsManager are Kotlin objects (singletons) with
# volatile fields and JNI calls — R8 must keep them intact.
-keep class isr.offlineproject.bcsguru.service.InAppSherpaTts { *; }
-keep class isr.offlineproject.bcsguru.service.TtsManager { *; }
-dontwarn isr.offlineproject.bcsguru.service.**

# ── Kotlin coroutines ──────────────────────────────────────
-keep class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# ── AndroidX Room (annotation-generated implementations) ───
# Room generates _Impl classes via annotation processing; R8 must not
# strip or rename them — WorkManager's WorkDatabase depends on this.
-keep class * extends androidx.room.RoomDatabase
-keep class * extends androidx.room.RoomDatabase$Callback
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *
-keep @androidx.room.Embedded class *
-keep class * extends androidx.room.RoomDatabase$Builder
-keep class * extends androidx.room.RoomDatabase$Container
-dontwarn androidx.room.**

# ── AndroidX WorkManager (startup initializer) ──────────────
# WorkManager's WorkDatabase is created reflectively during
# InitializationProvider.onCreate — its generated Room impl must survive.
-keep class androidx.work.impl.WorkDatabase { *; }
-keep class androidx.work.impl.** { *; }
-keep class androidx.work.WorkManager { *; }
-dontwarn androidx.work.**

# ── AndroidX Startup (InitializationProvider) ───────────────
-keep class androidx.startup.InitializationProvider { *; }
-keep class * extends androidx.startup.Initializer
-dontwarn androidx.startup.**

# ── Stack Traces (readable release crash logs) ────────────
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
