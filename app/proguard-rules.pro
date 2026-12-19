# R8 / ProGuard rules for iXZT Production Release
# Minification enabled: isMinifyEnabled = true, isShrinkResources = true

# ============================================================================
# 1. Firebase Firestore / Auth / App Check data models
#    Field names must be preserved for Firestore serialization.
#    Classes are also annotated @Keep in source; rules are belt-and-braces.
# ============================================================================
-keep class com.example.model.** { *; }
-keepclassmembers class com.example.model.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# ============================================================================
# 2. Firebase SDK entry points (reflection used internally by Firebase)
# ============================================================================
-keep class com.google.firebase.auth.** { *; }
-keepclassmembers class com.google.firebase.auth.** { *; }
-keepnames class com.google.firebase.auth.** { *; }

-keep class com.google.firebase.firestore.** { *; }
-keepclassmembers class com.google.firebase.firestore.** { *; }
-keepnames class com.google.firebase.firestore.** { *; }

-keep class com.google.firebase.appcheck.** { *; }
-keepclassmembers class com.google.firebase.appcheck.** { *; }
-keepnames class com.google.firebase.appcheck.** { *; }

-keep class com.google.firebase.FirebaseApp { *; }
-keep class com.google.firebase.FirebaseOptions { *; }

-dontwarn com.google.firebase.**
-dontwarn com.google.errorprone.annotations.**

# ============================================================================
# 3. Google Play Services / Google Identity (auth flows)
# ============================================================================
-keep class com.google.android.gms.auth.** { *; }
-keepclassmembers class com.google.android.gms.auth.** { *; }
-keepnames class com.google.android.gms.auth.** { *; }

-keep class com.google.android.libraries.identity.googleid.** { *; }
-keepclassmembers class com.google.android.libraries.identity.googleid.** { *; }
-keepnames class com.google.android.libraries.identity.googleid.** { *; }

-dontwarn com.google.android.gms.**

# ============================================================================
# 4. AndroidX — lifecycle, biometric, credentials, core, security-crypto
#    Callbacks and interfaces may be accessed via reflection.
# ============================================================================
-keep class androidx.lifecycle.** { *; }
-keepclassmembers class androidx.lifecycle.** { *; }
-keepnames class androidx.lifecycle.** { *; }

-keep class androidx.biometric.** { *; }
-keepclassmembers class androidx.biometric.** { *; }

-keep class androidx.credentials.** { *; }
-keepclassmembers class androidx.credentials.** { *; }

-keep class androidx.core.app.** { *; }
-keepclassmembers class androidx.core.app.** { *; }

-keep class androidx.security.crypto.** { *; }
-keepclassmembers class androidx.security.crypto.** { *; }

-dontwarn androidx.**

# ============================================================================
# 5. Jetpack Compose (runtime, UI, Material3)
#    Compose compiler emits metadata; keep runtime classes to avoid obfuscation
#    breaking composeable function reflection and state restoration.
# ============================================================================
-keep class androidx.compose.runtime.** { *; }
-keepclassmembers class androidx.compose.runtime.** { *; }
-keepnames class androidx.compose.runtime.** { *; }

-keep class androidx.compose.ui.** { *; }
-keepclassmembers class androidx.compose.ui.** { *; }

-keep class androidx.compose.material3.** { *; }
-keepclassmembers class androidx.compose.material3.** { *; }

-keep class androidx.activity.compose.** { *; }
-keepclassmembers class androidx.activity.compose.** { *; }

-dontwarn androidx.compose.**

# ============================================================================
# 6. kotlinx.coroutines (continuations and intrinsics use reflection)
# ============================================================================
-keep class kotlinx.coroutines.** { *; }
-keepclassmembers class kotlinx.coroutines.** { *; }
-keepnames class kotlinx.coroutines.** { *; }

-dontwarn kotlinx.coroutines.**

# ============================================================================
# 7. Coil (image loading — uses reflection for image loaders/factories)
# ============================================================================
-keep class coil.** { *; }
-keepclassmembers class coil.** { *; }
-keepnames class coil.** { *; }

-dontwarn coil.**

# ============================================================================
# 8. Enums — names used via it.name in fromRaw() lookup methods
# ============================================================================
-keep class * extends java.lang.Enum {
    *;
}

# ============================================================================
# 9. Strip verbose debug logs in release builds (keep warn/error for diagnostics)
# ============================================================================
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# ============================================================================
# 10. Preserve source file attributes for crash reporting (optional but useful)
# ============================================================================
-keepattributes SourceFile,LineNumberTable

# ============================================================================
# 11. Allow optimization but avoid over-aggressive code removal
# ============================================================================
-optimizationpasses 5
-allowaccessmodification
-mergeclassmembers aggressive
