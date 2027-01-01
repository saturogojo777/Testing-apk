# AssetGuard release R8 rules (Phase 5).
#
# The app is offline-only (no INTERNET), single-module Compose. Most
# libraries ship their own consumer rules; the keeps below cover the
# reflection/JNI entry points R8 cannot see: Room generated impls,
# ML Kit detector loading, CameraX provider wiring, and WorkManager
# workers (instantiated by class name from WorkSpec).

# --- General ---
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- Room ---
# Generated database/DAO implementations are referenced from the
# @Database class; entities are constructed directly by generated code.
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class *_Impl { *; }
-keep class *_Dao { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**
-keep class androidx.room.util.** { *; }

# --- WorkManager ---
# Workers are instantiated reflectively via their (Context, WorkerParameters)
# constructor from the class name persisted in WorkSpec.
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class androidx.work.** { *; }

# --- CameraX ---
# Camera2 interop resolves providers/capturers reflectively at runtime.
-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# --- ML Kit (on-device OCR + barcode, bundled models, no Play Services) ---
# Detectors load native libraries and model classes by name.
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.internal.mlkit_vision_** { *; }
-keep class com.google.android.gms.internal.mlkit_barcode_** { *; }
-keep class com.google.android.gms.internal.mlkit_common_** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.internal.mlkit_vision_**
-dontwarn com.google.android.gms.internal.mlkit_barcode_**
-dontwarn com.google.android.gms.internal.mlkit_common_**
-dontwarn com.google.protobuf.**
-keep class com.google.protobuf.** { *; }

# --- Kotlin / coroutines ---
-keep class kotlin.Metadata { *; }
-dontwarn kotlinx.coroutines.**

# --- App entry points (never obfuscate away reflective entry points) ---
-keep class com.assetguard.app.MainActivity { *; }
-keep class com.assetguard.app.notifications.ReminderWorker { *; }
